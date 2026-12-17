package it.vitalegi.spesucce.transfer;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import it.vitalegi.spesucce.support.ApiTest;
import it.vitalegi.spesucce.support.SandboxProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(SandboxProfile.class)
class TransferRecurrenceResourceTest extends ApiTest {

    long boardId;
    long giorgio;
    long federica;
    long spesa;

    @BeforeEach
    void setUp() {
        boardId = createBoard("alice", "Casa");
        giorgio = createAccount("alice", boardId, "Giorgio");
        federica = createAccount("alice", boardId, "Federica");
        spesa = createCategory("alice", boardId, "Spesa", "EXPENSE");
        join(boardId, "alice", "bob");
    }

    Map<String, Object> recurrence(String frequency, String start, String end, String amount) {
        Map<String, Object> body = new HashMap<>();
        body.put("frequency", frequency);
        body.put("startDate", start);
        body.put("endDate", end);
        body.put("fromAccountId", giorgio);
        body.put("toAccountId", federica);
        body.put("amount", amount);
        body.put("description", "quota mensile");
        return body;
    }

    long createRecurrence(Map<String, Object> body) {
        return as("bob").body(body).when().post("/boards/{id}/transfer-recurrences", boardId)
                .then().statusCode(201).extract().jsonPath().getLong("id");
    }

    Response transfers(String from, String to) {
        var request = as("bob").queryParam("from", from);
        if (to != null) {
            request = request.queryParam("to", to);
        }
        return request.when().get("/boards/{id}/transfers", boardId);
    }

    BigDecimal balance(String date, long accountId) {
        Response response = as("bob").queryParam("date", date).when().get("/boards/{id}/balances", boardId);
        return new BigDecimal(response.jsonPath().getString("find { it.accountId == " + accountId + " }.balance"));
    }

    @Test
    void given_validRecurrence_when_memberCreates_then_recurrenceIsCreated() {
        // given
        Map<String, Object> body = recurrence("MONTHLY", "2026-01-31", null, "150");

        // when
        Response response = as("bob").body(body).when().post("/boards/{id}/transfer-recurrences", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.jsonPath().getString("frequency")).isEqualTo("MONTHLY");
        assertThat(response.jsonPath().getLong("fromAccountId")).isEqualTo(giorgio);
        assertThat(response.jsonPath().getLong("toAccountId")).isEqualTo(federica);
        assertThat(response.jsonPath().getString("description")).isEqualTo("quota mensile");
        assertThat(response.jsonPath().getString("createdBy")).isEqualTo("bob");
        assertThat(as("bob").when().get("/boards/{id}/transfer-recurrences", boardId).jsonPath().getList("id"))
                .hasSize(1);
    }

    @Test
    void given_sameAccountOnBothSides_when_create_then_returns400() {
        // given
        Map<String, Object> body = recurrence("MONTHLY", "2026-01-31", null, "150");
        body.put("toAccountId", giorgio);

        // when
        Response response = as("bob").body(body).when().post("/boards/{id}/transfer-recurrences", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_endBeforeStart_when_create_then_returns400() {
        // given
        Map<String, Object> body = recurrence("WEEKLY", "2026-02-01", "2026-01-01", "10");

        // when
        Response response = as("bob").body(body).when().post("/boards/{id}/transfer-recurrences", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_accountOfAnotherBoard_when_create_then_returns404() {
        // given
        Map<String, Object> body = recurrence("WEEKLY", "2026-02-01", null, "10");
        body.put("toAccountId", createAccount("alice", createBoard("alice", "Altra"), "Altro"));

        // when
        Response response = as("bob").body(body).when().post("/boards/{id}/transfer-recurrences", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_nonMember_when_list_then_returns404() {
        // given
        createRecurrence(recurrence("WEEKLY", "2026-02-01", null, "10"));

        // when
        Response response = as("mallory").when().get("/boards/{id}/transfer-recurrences", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_monthlyFromEndOfMonth_when_listTransfers_then_occurrencesAreListedWithTheirRecurrence() {
        // given
        long id = createRecurrence(recurrence("MONTHLY", "2026-01-31", null, "150"));
        as("bob").body(Map.of("date", "2026-02-10", "fromAccountId", federica, "toAccountId", giorgio,
                "amount", "5")).when().post("/boards/{id}/transfers", boardId).then().statusCode(201);

        // when
        Response response = transfers("2026-01-01", "2026-03-31");

        // then
        assertThat(response.jsonPath().getLong("total")).isEqualTo(4);
        assertThat(response.jsonPath().getList("items.date", String.class))
                .containsExactly("2026-03-31", "2026-02-28", "2026-02-10", "2026-01-31");
        assertThat(response.jsonPath().getList("items.recurrenceId", Long.class))
                .containsExactly(id, id, null, id);
        assertThat(response.jsonPath().getString("items[0].id")).isNull();
    }

    @Test
    void given_weeklyWithEndDate_when_listTransfers_then_occurrencesStopAtEndDate() {
        // given
        createRecurrence(recurrence("WEEKLY", "2026-01-05", "2026-01-25", "10"));

        // when
        Response response = transfers("2026-01-01", "2026-12-31");

        // then
        assertThat(response.jsonPath().getList("items.date", String.class))
                .containsExactly("2026-01-19", "2026-01-12", "2026-01-05");
    }

    @Test
    void given_recurrence_when_listTransfersWithoutTo_then_futureOccurrencesAreNotListed() {
        // given
        createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = transfers("2026-01-01", null);

        // then
        assertThat(response.jsonPath().getList("items.date", String.class))
                .isNotEmpty()
                .allSatisfy(d -> assertThat(LocalDate.parse(d)).isBeforeOrEqualTo(LocalDate.now()));
    }

    @Test
    void given_recurrence_when_listTransfersFilteredByAccount_then_occurrencesOfThatAccountAreListed() {
        // given
        long contanti = createAccount("alice", boardId, "Contanti");
        createRecurrence(recurrence("MONTHLY", "2026-01-10", "2026-02-10", "100"));

        // when
        Response mine = as("bob").queryParam("accountId", federica).queryParam("from", "2026-01-01")
                .queryParam("to", "2026-12-31").when().get("/boards/{id}/transfers", boardId);
        Response other = as("bob").queryParam("accountId", contanti).queryParam("from", "2026-01-01")
                .queryParam("to", "2026-12-31").when().get("/boards/{id}/transfers", boardId);

        // then
        assertThat(mine.jsonPath().getLong("total")).isEqualTo(2);
        assertThat(other.jsonPath().getLong("total")).isZero();
    }

    @Test
    void given_recurrence_when_balances_then_occurrencesUntilTheDateMoveMoneyBetweenAccounts() {
        // given
        createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        BigDecimal giorgioBalance = balance("2026-03-15", giorgio);
        BigDecimal federicaBalance = balance("2026-03-15", federica);

        // then
        assertThat(giorgioBalance).isEqualByComparingTo("-300");
        assertThat(federicaBalance).isEqualByComparingTo("300");
    }

    @Test
    void given_recurrence_when_summary_then_occurrencesCountAsTransfersButNotAsExpenses() {
        // given
        createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = as("bob").queryParam("from", "2026-02-01").queryParam("to", "2026-04-30")
                .when().get("/boards/{id}/stats/summary", boardId);

        // then
        assertThat(new BigDecimal(response.jsonPath().getString("expense"))).isEqualByComparingTo("0");
        assertThat(new BigDecimal(response.jsonPath()
                .getString("byAccount.find { it.accountId == " + giorgio + " }.transfersOut")))
                .isEqualByComparingTo("300");
        assertThat(new BigDecimal(response.jsonPath()
                .getString("byAccount.find { it.accountId == " + federica + " }.transfersIn")))
                .isEqualByComparingTo("300");
    }

    @Test
    void given_recurrence_when_monthlyBalanceTrend_then_eachMonthEndIncludesTheOccurrences() {
        // given
        createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = as("bob").queryParam("from", "2026-01-01").queryParam("to", "2026-03-31")
                .queryParam("granularity", "MONTH").when().get("/boards/{id}/stats/balance-trend", boardId);

        // then
        assertThat(response.jsonPath().getList("findAll { it.accountId == " + federica + " }.balance",
                BigDecimal.class)).extracting(BigDecimal::stripTrailingZeros).extracting(BigDecimal::toPlainString)
                .containsExactly("100", "200", "300");
    }

    @Test
    void given_goalsAndRecurrence_when_status_then_occurrencesCountLikeTransfers() {
        // given
        as("alice").body(Map.of("date", "2026-03-05", "accountId", federica, "categoryId", spesa, "amount", "100"))
                .when().post("/boards/{id}/entries", boardId).then().statusCode(201);
        as("alice").body(Map.of("shares", List.of(Map.of("accountId", giorgio, "percentage", "50"),
                        Map.of("accountId", federica, "percentage", "50"))))
                .when().post("/boards/{id}/goals", boardId).then().statusCode(201);
        createRecurrence(recurrence("MONTHLY", "2026-03-10", "2026-03-10", "50"));

        // when
        Response response = as("bob").queryParam("from", "2026-03-01").queryParam("to", "2026-03-31")
                .when().get("/boards/{id}/goals/status", boardId);

        // then: Giorgio rimborsa a Federica la sua meta' della spesa, quindi sono in pari
        assertThat(new BigDecimal(response.jsonPath()
                .getString("accounts.find { it.accountId == " + giorgio + " }.difference")))
                .isEqualByComparingTo("0");
        assertThat(new BigDecimal(response.jsonPath()
                .getString("accounts.find { it.accountId == " + federica + " }.difference")))
                .isEqualByComparingTo("0");
    }

    @Test
    void given_recurrence_when_cashflow_then_occurrencesAreNotCounted() {
        // given
        createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = as("bob").queryParam("from", "2026-01-01").queryParam("to", "2026-03-31")
                .when().get("/boards/{id}/cashflow", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getList("expense", BigDecimal.class))
                .allSatisfy(v -> assertThat(v).isEqualByComparingTo("0"));
    }

    @Test
    void given_recurrence_when_updateAll_then_everyOccurrenceChanges() {
        // given
        long id = createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = as("bob").body(recurrence("MONTHLY", "2026-01-10", null, "120"))
                .when().put("/boards/{id}/transfer-recurrences/{rid}", boardId, id);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(transfers("2026-01-01", "2026-03-31").jsonPath().getList("items.amount", BigDecimal.class))
                .hasSize(3).allSatisfy(a -> assertThat(a).isEqualByComparingTo("120"));
    }

    @Test
    void given_recurrence_when_updateFromAnOccurrence_then_seriesIsSplit() {
        // given
        long id = createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = as("bob").queryParam("scope", "FUTURE").queryParam("from", "2026-03-10")
                .body(recurrence("MONTHLY", "2026-01-10", null, "120"))
                .when().put("/boards/{id}/transfer-recurrences/{rid}", boardId, id);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getLong("id")).isNotEqualTo(id);
        assertThat(response.jsonPath().getString("startDate")).isEqualTo("2026-03-10");
        assertThat(as("bob").when().get("/boards/{id}/transfer-recurrences/{rid}", boardId, id)
                .jsonPath().getString("endDate")).isEqualTo("2026-03-09");
        assertThat(transfers("2026-01-01", "2026-04-30").jsonPath().getList("items.amount", BigDecimal.class))
                .extracting(BigDecimal::stripTrailingZeros).extracting(BigDecimal::toPlainString)
                .containsExactly("120", "120", "100", "100");
    }

    @Test
    void given_futureScopeWithoutFrom_when_update_then_returns400() {
        // given
        long id = createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = as("bob").queryParam("scope", "FUTURE")
                .body(recurrence("MONTHLY", "2026-01-10", null, "120"))
                .when().put("/boards/{id}/transfer-recurrences/{rid}", boardId, id);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_recurrence_when_deleteFuture_then_seriesEndsTheDayBefore() {
        // given
        long id = createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = as("bob").queryParam("scope", "FUTURE").queryParam("from", "2026-03-10")
                .when().delete("/boards/{id}/transfer-recurrences/{rid}", boardId, id);

        // then
        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(transfers("2026-01-01", "2026-12-31").jsonPath().getList("items.date", String.class))
                .containsExactly("2026-02-10", "2026-01-10");
    }

    @Test
    void given_recurrence_when_deleteAll_then_recurrenceAndOccurrencesAreRemoved() {
        // given
        long id = createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = as("bob").when().delete("/boards/{id}/transfer-recurrences/{rid}", boardId, id);

        // then
        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(as("bob").when().get("/boards/{id}/transfer-recurrences/{rid}", boardId, id).statusCode())
                .isEqualTo(404);
        assertThat(transfers("2026-01-01", "2026-12-31").jsonPath().getLong("total")).isZero();
    }

    @Test
    void given_recurrence_when_created_then_auditLogRecordsIt() {
        // given
        long id = createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = as("bob").queryParam("entityType", "TRANSFER_RECURRENCE")
                .when().get("/boards/{id}/audit", boardId);

        // then
        assertThat(response.jsonPath().getList("items.entityId", Long.class)).containsExactly(id);
        assertThat(response.jsonPath().getList("items.action", String.class)).containsExactly("CREATE");
    }

    @Test
    void given_accountUsedByRecurrence_when_deleteAccount_then_returns409() {
        // given
        createRecurrence(recurrence("MONTHLY", "2026-01-10", "2026-01-10", "100"));

        // when
        Response response = as("alice").when().delete("/boards/{id}/accounts/{a}", boardId, federica);

        // then
        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void given_recurrenceStillActiveAfterTheClosingDate_when_closeAccount_then_returns409() {
        // given
        createRecurrence(recurrence("MONTHLY", "2026-01-10", null, "100"));

        // when
        Response response = as("alice").body(Map.of("closedAt", "2026-03-31"))
                .when().post("/boards/{id}/accounts/{a}/close", boardId, federica);

        // then
        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void given_recurrenceEndedBeforeTheClosingDate_when_closeAccount_then_accountIsClosed() {
        // given
        createRecurrence(recurrence("MONTHLY", "2026-01-10", "2026-02-28", "100"));

        // when
        Response response = as("alice").body(Map.of("closedAt", "2026-03-31"))
                .when().post("/boards/{id}/accounts/{a}/close", boardId, giorgio);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
    }

    @Test
    void given_authorWithDisplayName_when_get_then_createdByIsTheDisplayName() {
        // given
        long id = createRecurrence(recurrence("MONTHLY", "2026-01-31", null, "150"));
        rename("bob", "Roberto");

        // when
        Response response = as("bob").when().get("/boards/{id}/transfer-recurrences/{rid}", boardId, id);

        // then
        assertThat(response.jsonPath().getString("createdBy")).isEqualTo("Roberto");
    }
}
