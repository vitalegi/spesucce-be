package it.vitalegi.spesucce.recurrence;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import it.vitalegi.spesucce.support.ApiTest;
import it.vitalegi.spesucce.support.SandboxProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(SandboxProfile.class)
class RecurrenceResourceTest extends ApiTest {

    long boardId;
    long intesa;
    long affitto;
    long casa;

    @BeforeEach
    void setUp() {
        boardId = createBoard("alice", "Casa");
        intesa = createAccount("alice", boardId, "Intesa");
        affitto = createCategory("alice", boardId, "Affitto", "EXPENSE");
        casa = createTag("alice", boardId, "casa");
        join(boardId, "alice", "bob");
    }

    Map<String, Object> recurrence(String frequency, String start, String end, String amount) {
        Map<String, Object> body = new HashMap<>();
        body.put("frequency", frequency);
        body.put("startDate", start);
        body.put("endDate", end);
        body.put("accountId", intesa);
        body.put("categoryId", affitto);
        body.put("amount", amount);
        body.put("description", "affitto");
        body.put("tagIds", List.of(casa));
        return body;
    }

    long createRecurrence(Map<String, Object> body) {
        return as("bob").body(body).when().post("/boards/{id}/recurrences", boardId)
                .then().statusCode(201).extract().jsonPath().getLong("id");
    }

    Response occurrences(String from, String to) {
        return as("bob").queryParam("from", from).queryParam("to", to)
                .when().get("/boards/{id}/recurrences/occurrences", boardId);
    }

    @Test
    void given_validRecurrence_when_memberCreates_then_recurrenceIsCreated() {
        // given
        Map<String, Object> body = recurrence("MONTHLY", "2026-01-31", null, "800");

        // when
        Response response = as("bob").body(body).when().post("/boards/{id}/recurrences", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.jsonPath().getString("frequency")).isEqualTo("MONTHLY");
        assertThat(response.jsonPath().getString("startDate")).isEqualTo("2026-01-31");
        assertThat(response.jsonPath().getString("endDate")).isNull();
        assertThat(response.jsonPath().getList("tagIds", Long.class)).containsExactly(casa);
        assertThat(response.jsonPath().getString("createdBy")).isEqualTo("bob");
    }

    @Test
    void given_monthlyFromEndOfMonth_when_occurrences_then_dayIsClampedToMonthLength() {
        // given
        createRecurrence(recurrence("MONTHLY", "2026-01-31", null, "800"));

        // when
        Response response = occurrences("2026-01-01", "2026-04-30");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getList("date", String.class))
                .containsExactly("2026-01-31", "2026-02-28", "2026-03-31", "2026-04-30");
        assertThat(response.jsonPath().getList("tagIds[0]", Long.class)).containsExactly(casa);
        assertThat(response.jsonPath().getString("id[0]")).isNull();
    }

    @Test
    void given_weeklyWithEndDate_when_occurrences_then_stopsAtEndDate() {
        // given
        createRecurrence(recurrence("WEEKLY", "2026-01-05", "2026-01-25", "10"));

        // when
        Response response = occurrences("2026-01-01", "2026-12-31");

        // then
        assertThat(response.jsonPath().getList("date", String.class))
                .containsExactly("2026-01-05", "2026-01-12", "2026-01-19");
    }

    @Test
    void given_range_when_occurrences_then_onlyOccurrencesInRangeAreReturned() {
        // given
        createRecurrence(recurrence("WEEKLY", "2026-01-05", null, "10"));

        // when
        Response response = occurrences("2026-01-10", "2026-01-20");

        // then
        assertThat(response.jsonPath().getList("date", String.class)).containsExactly("2026-01-12", "2026-01-19");
    }

    @Test
    void given_missingRange_when_occurrences_then_returns400() {
        // given
        createRecurrence(recurrence("WEEKLY", "2026-01-05", null, "10"));

        // when
        Response response = as("bob").when().get("/boards/{id}/recurrences/occurrences", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_endBeforeStart_when_create_then_returns400() {
        // given
        Map<String, Object> body = recurrence("WEEKLY", "2026-02-01", "2026-01-01", "10");

        // when
        Response response = as("bob").body(body).when().post("/boards/{id}/recurrences", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_unknownFrequency_when_create_then_returns400() {
        // given
        Map<String, Object> body = recurrence("DAILY", "2026-02-01", null, "10");

        // when
        Response response = as("bob").body(body).when().post("/boards/{id}/recurrences", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_accountOfAnotherBoard_when_create_then_returns404() {
        // given
        Map<String, Object> body = recurrence("WEEKLY", "2026-02-01", null, "10");
        body.put("accountId", createAccount("alice", createBoard("alice", "Altra"), "Altro"));

        // when
        Response response = as("bob").body(body).when().post("/boards/{id}/recurrences", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_nonMember_when_list_then_returns404() {
        // given
        createRecurrence(recurrence("WEEKLY", "2026-02-01", null, "10"));

        // when
        Response response = as("mallory").when().get("/boards/{id}/recurrences", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_recurrence_when_updateAll_then_everyOccurrenceChanges() {
        // given
        long id = createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "800"));

        // when
        Response response = as("bob").body(recurrence("MONTHLY", "2026-01-10", null, "850"))
                .when().put("/boards/{id}/recurrences/{rid}", boardId, id);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(occurrences("2026-01-01", "2026-03-31").jsonPath().getList("amount", BigDecimal.class))
                .allSatisfy(a -> assertThat(a).isEqualByComparingTo("850"));
    }

    @Test
    void given_recurrence_when_updateFromAnOccurrence_then_seriesIsSplit() {
        // given
        long id = createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "800"));

        // when
        Response response = as("bob").queryParam("scope", "FUTURE").queryParam("from", "2026-03-10")
                .body(recurrence("MONTHLY", "2026-01-10", null, "850"))
                .when().put("/boards/{id}/recurrences/{rid}", boardId, id);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getLong("id")).isNotEqualTo(id);
        assertThat(response.jsonPath().getString("startDate")).isEqualTo("2026-03-10");
        Response old = as("bob").when().get("/boards/{id}/recurrences/{rid}", boardId, id);
        assertThat(old.jsonPath().getString("endDate")).isEqualTo("2026-03-09");
        assertThat(occurrences("2026-01-01", "2026-04-30").jsonPath().getList("amount", BigDecimal.class))
                .extracting(BigDecimal::stripTrailingZeros).extracting(BigDecimal::toPlainString)
                .containsExactly("800", "800", "850", "850");
    }

    @Test
    void given_fromOnFirstOccurrence_when_updateFuture_then_seriesIsUpdatedInPlace() {
        // given
        long id = createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "800"));

        // when
        Response response = as("bob").queryParam("scope", "FUTURE").queryParam("from", "2026-01-10")
                .body(recurrence("MONTHLY", "2026-01-10", null, "850"))
                .when().put("/boards/{id}/recurrences/{rid}", boardId, id);

        // then
        assertThat(response.jsonPath().getLong("id")).isEqualTo(id);
        assertThat(as("bob").when().get("/boards/{id}/recurrences", boardId).jsonPath().getList("id")).hasSize(1);
    }

    @Test
    void given_futureScopeWithoutFrom_when_update_then_returns400() {
        // given
        long id = createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "800"));

        // when
        Response response = as("bob").queryParam("scope", "FUTURE")
                .body(recurrence("MONTHLY", "2026-01-10", null, "850"))
                .when().put("/boards/{id}/recurrences/{rid}", boardId, id);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_recurrence_when_deleteFuture_then_seriesEndsTheDayBefore() {
        // given
        long id = createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "800"));

        // when
        Response response = as("bob").queryParam("scope", "FUTURE").queryParam("from", "2026-03-10")
                .when().delete("/boards/{id}/recurrences/{rid}", boardId, id);

        // then
        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(occurrences("2026-01-01", "2026-12-31").jsonPath().getList("date", String.class))
                .containsExactly("2026-01-10", "2026-02-10");
    }

    @Test
    void given_recurrence_when_deleteAll_then_recurrenceIsRemoved() {
        // given
        long id = createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "800"));

        // when
        Response response = as("bob").when().delete("/boards/{id}/recurrences/{rid}", boardId, id);

        // then
        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(as("bob").when().get("/boards/{id}/recurrences/{rid}", boardId, id).statusCode()).isEqualTo(404);
    }

    @Test
    void given_recurrence_when_balances_then_occurrencesUntilTheDateAreCounted() {
        // given
        createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = as("bob").queryParam("date", "2026-03-15").when().get("/boards/{id}/balances", boardId);

        // then
        assertThat(new BigDecimal(response.jsonPath().getString("find { it.accountId == " + intesa + " }.balance")))
                .isEqualByComparingTo("-300");
    }

    @Test
    void given_recurrence_when_summary_then_occurrencesInRangeAreCounted() {
        // given
        createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = as("bob").queryParam("from", "2026-02-01").queryParam("to", "2026-04-30")
                .when().get("/boards/{id}/stats/summary", boardId);

        // then
        assertThat(new BigDecimal(response.jsonPath().getString("expense"))).isEqualByComparingTo("300");
    }

    @Test
    void given_recurrenceAndEntry_when_searchEntries_then_occurrencesAreListedWithTheirRecurrence() {
        // given
        long id = createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));
        Map<String, Object> entry = new HashMap<>();
        entry.put("date", "2026-01-20");
        entry.put("accountId", intesa);
        entry.put("categoryId", affitto);
        entry.put("amount", "5");
        as("bob").body(entry).when().post("/boards/{id}/entries", boardId).then().statusCode(201);

        // when
        Response response = as("bob").queryParam("from", "2026-01-01").queryParam("to", "2026-02-28")
                .queryParam("tagIds", casa).when().get("/boards/{id}/entries", boardId);

        // then
        assertThat(response.jsonPath().getLong("total")).isEqualTo(2);
        assertThat(response.jsonPath().getList("items.date", String.class))
                .containsExactly("2026-02-10", "2026-01-10");
        assertThat(response.jsonPath().getList("items.recurrenceId", Long.class)).containsOnly(id);
    }

    @Test
    void given_recurrence_when_searchEntriesWithoutTo_then_futureOccurrencesAreNotListed() {
        // given
        createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = as("bob").queryParam("from", "2026-01-01").when().get("/boards/{id}/entries", boardId);

        // then: dal 10/01/2026 a oggi (25/11/2026 o successivo) almeno 11 occorrenze, nessuna nel futuro
        assertThat(response.jsonPath().getList("items.date", String.class))
                .allSatisfy(d -> assertThat(java.time.LocalDate.parse(d)).isBeforeOrEqualTo(java.time.LocalDate.now()));
    }

    @Test
    void given_accountUsedByRecurrence_when_deleteAccount_then_returns409() {
        // given
        createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = as("alice").when().delete("/boards/{id}/accounts/{a}", boardId, intesa);

        // then
        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void given_categoryUsedByRecurrence_when_deleteCategory_then_returns409() {
        // given
        createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = as("alice").when().delete("/boards/{id}/categories/{c}", boardId, affitto);

        // then
        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void given_authorWithDisplayName_when_get_then_createdByIsTheDisplayName() {
        // given
        long recurrenceId = createRecurrence(recurrence("MONTHLY", "2026-01-31", null, "800"));
        rename("bob", "Roberto");

        // when
        Response response = as("bob").when().get("/boards/{id}/recurrences/{recurrenceId}", boardId, recurrenceId);

        // then
        assertThat(response.jsonPath().getString("createdBy")).isEqualTo("Roberto");
    }
}
