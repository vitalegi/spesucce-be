package it.vitalegi.spesucce.account;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import it.vitalegi.spesucce.support.ApiTest;
import it.vitalegi.spesucce.support.SandboxProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** BE-20: account chiusi (con data) e categorie archiviate. */
@QuarkusTest
@TestProfile(SandboxProfile.class)
class AccountClosureTest extends ApiTest {

    long boardId;
    long intesa;
    long contanti;
    long spesa;
    long bollette;

    @BeforeEach
    void setUp() {
        boardId = createBoard("alice", "Casa");
        intesa = createAccount("alice", boardId, "Intesa");
        contanti = createAccount("alice", boardId, "Contanti");
        spesa = createCategory("alice", boardId, "Spesa", "EXPENSE");
        bollette = createCategory("alice", boardId, "Bollette", "EXPENSE");
        join(boardId, "alice", "bob");
    }

    Map<String, Object> entry(String date, long accountId, long categoryId) {
        Map<String, Object> body = new HashMap<>();
        body.put("date", date);
        body.put("accountId", accountId);
        body.put("categoryId", categoryId);
        body.put("amount", "10");
        return body;
    }

    long createEntry(Map<String, Object> body) {
        return as("bob").body(body).when().post("/boards/{id}/entries", boardId)
                .then().statusCode(201).extract().jsonPath().getLong("id");
    }

    Response close(String user, long accountId, String closedAt) {
        Map<String, Object> body = new HashMap<>();
        body.put("closedAt", closedAt);
        return as(user).body(body).when().post("/boards/{id}/accounts/{a}/close", boardId, accountId);
    }

    Map<String, Object> recurrence(long accountId, String start, String end) {
        Map<String, Object> body = new HashMap<>();
        body.put("frequency", "MONTHLY");
        body.put("startDate", start);
        body.put("endDate", end);
        body.put("accountId", accountId);
        body.put("categoryId", spesa);
        body.put("amount", "10");
        return body;
    }

    @Test
    void given_owner_when_closeAccountWithDate_then_accountIsClosedFromThatDate() {
        // given no movements

        // when
        Response response = close("alice", intesa, "2026-01-31");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("closedAt")).isEqualTo("2026-01-31");
        assertThat(as("bob").when().get("/boards/{id}/accounts", boardId).jsonPath()
                .getString("find { it.id == " + intesa + " }.closedAt")).isEqualTo("2026-01-31");
    }

    @Test
    void given_noDate_when_closeAccount_then_itIsClosedToday() {
        // given no date

        // when
        Response response = as("alice").when().post("/boards/{id}/accounts/{a}/close", boardId, intesa);

        // then
        assertThat(response.jsonPath().getString("closedAt")).isEqualTo(LocalDate.now().toString());
    }

    @Test
    void given_member_when_closeAccount_then_returns403() {
        // given a member

        // when
        Response response = close("bob", intesa, "2026-01-31");

        // then
        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void given_recurrenceStillActiveAfterTheClosingDate_when_closeAccount_then_returns409() {
        // given
        as("bob").body(recurrence(intesa, "2026-01-10", null)).when().post("/boards/{id}/recurrences", boardId)
                .then().statusCode(201);

        // when
        Response response = close("alice", intesa, "2026-03-31");

        // then
        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(as("alice").when().get("/boards/{id}/accounts", boardId).jsonPath()
                .getString("find { it.id == " + intesa + " }.closedAt")).isNull();
    }

    @Test
    void given_recurrenceEndedBeforeTheClosingDate_when_closeAccount_then_accountIsClosed() {
        // given
        as("bob").body(recurrence(intesa, "2026-01-10", "2026-02-28")).when().post("/boards/{id}/recurrences", boardId)
                .then().statusCode(201);

        // when
        Response response = close("alice", intesa, "2026-03-31");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
    }

    @Test
    void given_closedAccountWasAFavourite_when_closeAccount_then_favouriteIsCleared() {
        // given
        as("bob").body(Map.of("accountId", intesa)).when().put("/boards/{id}/favourite-account", boardId)
                .then().statusCode(200);

        // when
        close("alice", intesa, "2026-01-31").then().statusCode(200);

        // then
        assertThat(as("bob").when().get("/boards/{id}/favourite-account", boardId).jsonPath().getString("accountId"))
                .isNull();
    }

    @Test
    void given_closedAccount_when_setAsFavourite_then_returns409() {
        // given
        close("alice", intesa, "2026-01-31").then().statusCode(200);

        // when
        Response response = as("bob").body(Map.of("accountId", intesa)).when()
                .put("/boards/{id}/favourite-account", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void given_closedAccount_when_newOperationsUseIt_then_theyAreRejectedWith409() {
        // given
        long other = createEntry(entry("2026-01-05", contanti, spesa));
        close("alice", intesa, "2026-01-31").then().statusCode(200);

        // when
        int newEntry = as("bob").body(entry("2026-02-05", intesa, spesa)).when()
                .post("/boards/{id}/entries", boardId).statusCode();
        int movedEntry = as("bob").body(entry("2026-01-05", intesa, spesa)).when()
                .put("/boards/{id}/entries/{e}", boardId, other).statusCode();
        int transfer = as("bob").body(Map.of("date", "2026-02-05", "fromAccountId", contanti, "toAccountId", intesa,
                "amount", "5")).when().post("/boards/{id}/transfers", boardId).statusCode();
        int recurrence = as("bob").body(recurrence(intesa, "2026-02-01", null)).when()
                .post("/boards/{id}/recurrences", boardId).statusCode();
        int bulk = as("bob").body(Map.of("entryIds", List.of(other), "accountId", intesa)).when()
                .post("/boards/{id}/entries/bulk-update", boardId).statusCode();

        // then
        assertThat(List.of(newEntry, movedEntry, transfer, recurrence, bulk)).containsOnly(409);
    }

    @Test
    void given_entryAlreadyOnTheClosedAccount_when_updatedKeepingTheAccount_then_itIsSaved() {
        // given
        long entryId = createEntry(entry("2026-01-05", intesa, spesa));
        close("alice", intesa, "2026-01-31").then().statusCode(200);
        Map<String, Object> changed = entry("2026-01-06", intesa, spesa);
        changed.put("amount", "12");

        // when
        Response response = as("bob").body(changed).when().put("/boards/{id}/entries/{e}", boardId, entryId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("date")).isEqualTo("2026-01-06");
    }

    @Test
    void given_reopenedAccount_when_newEntryUsesIt_then_itIsCreated() {
        // given
        close("alice", intesa, "2026-01-31").then().statusCode(200);
        as("alice").when().post("/boards/{id}/accounts/{a}/reopen", boardId, intesa).then().statusCode(200);

        // when
        Response response = as("bob").body(entry("2026-02-05", intesa, spesa)).when()
                .post("/boards/{id}/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
    }

    @Test
    void given_accountClosedInJanuary_when_monthlyBalanceTrend_then_itsLineStopsAtTheClosingMonth() {
        // given
        createEntry(entry("2026-01-05", intesa, spesa));
        close("alice", intesa, "2026-01-31").then().statusCode(200);

        // when
        Response response = as("bob").queryParam("from", "2026-01-01").queryParam("to", "2026-03-31")
                .queryParam("granularity", "MONTH").when().get("/boards/{id}/stats/balance-trend", boardId);

        // then
        assertThat(response.jsonPath().getList("findAll { it.accountId == " + intesa + " }.date", String.class))
                .containsExactly("2026-01-31");
        assertThat(response.jsonPath().getList("findAll { it.accountId == " + contanti + " }.date", String.class))
                .hasSize(3);
    }

    @Test
    void given_closedAccount_when_csvImportUsesIt_then_returns400WithTheLine() {
        // given
        close("alice", intesa, "2026-01-31").then().statusCode(200);
        String csv = "date;account;category;type;amount;description;tags;cashflowMonths\n"
                + "2026-02-05;Contanti;Spesa;EXPENSE;10;;;\n"
                + "2026-02-06;intesa;Spesa;EXPENSE;10;;;\n";

        // when
        Response response = as("alice").contentType("text/plain").body(csv)
                .when().post("/boards/{id}/import/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.jsonPath().getList("errors.line", Integer.class)).containsExactly(3);
    }

    @Test
    void given_owner_when_archiveCategory_then_itCannotBeUsedForNewEntriesUntilRestored() {
        // given
        long existing = createEntry(entry("2026-01-05", contanti, bollette));

        // when
        Response archived = as("alice").when().post("/boards/{id}/categories/{c}/archive", boardId, bollette);
        int newEntry = as("bob").body(entry("2026-02-05", contanti, bollette)).when()
                .post("/boards/{id}/entries", boardId).statusCode();
        int keepExisting = as("bob").body(entry("2026-01-07", contanti, bollette)).when()
                .put("/boards/{id}/entries/{e}", boardId, existing).statusCode();
        as("alice").when().post("/boards/{id}/categories/{c}/restore", boardId, bollette).then().statusCode(200);
        int afterRestore = as("bob").body(entry("2026-02-05", contanti, bollette)).when()
                .post("/boards/{id}/entries", boardId).statusCode();

        // then
        assertThat(archived.statusCode()).isEqualTo(200);
        assertThat(archived.jsonPath().getBoolean("archived")).isTrue();
        assertThat(newEntry).isEqualTo(409);
        assertThat(keepExisting).isEqualTo(200);
        assertThat(afterRestore).isEqualTo(201);
    }

    @Test
    void given_member_when_archiveCategory_then_returns403() {
        // given a member

        // when
        Response response = as("bob").when().post("/boards/{id}/categories/{c}/archive", boardId, bollette);

        // then
        assertThat(response.statusCode()).isEqualTo(403);
    }
}
