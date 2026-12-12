package it.vitalegi.spesucce.goal;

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

/**
 * Dati di prova (board "Casa", account Giorgio e Federica):
 * <pre>
 * Obiettivi: default globale 50/50; default Bollette 100/0; globale 01/02-28/02 70/30
 * Entry:     10/01 Giorgio  Spesa     100  (default globale:  atteso G 50, F 50)
 *            15/01 Federica Bollette   60  (default Bollette: atteso G 60)
 *            05/02 Federica Spesa     100  (intervallo globale: atteso G 70, F 30)
 * Trasf.:    25/01 Giorgio -> Federica 20
 * </pre>
 */
@QuarkusTest
@TestProfile(SandboxProfile.class)
class GoalStatusTest extends ApiTest {

    long boardId;
    long giorgio;
    long federica;
    long spesa;
    long bollette;
    long stipendio;

    @BeforeEach
    void setUp() {
        boardId = createBoard("alice", "Casa");
        giorgio = createAccount("alice", boardId, "Giorgio");
        federica = createAccount("alice", boardId, "Federica");
        spesa = createCategory("alice", boardId, "Spesa", "EXPENSE");
        bollette = createCategory("alice", boardId, "Bollette", "EXPENSE");
        stipendio = createCategory("alice", boardId, "Stipendio", "INCOME");
        join(boardId, "alice", "bob");
        entry("2026-01-10", giorgio, spesa, "100");
        entry("2026-01-15", federica, bollette, "60");
        entry("2026-02-05", federica, spesa, "100");
        as("alice").body(Map.of("date", "2026-01-25", "fromAccountId", giorgio, "toAccountId", federica,
                "amount", "20")).when().post("/boards/{id}/transfers", boardId).then().statusCode(201);
    }

    void givenGoals() {
        goal(null, null, null, "50", "50");
        goal(bollette, null, null, "100", "0");
        goal(null, "2026-02-01", "2026-02-28", "70", "30");
    }

    void entry(String date, long accountId, long categoryId, String amount) {
        Map<String, Object> body = new HashMap<>();
        body.put("date", date);
        body.put("accountId", accountId);
        body.put("categoryId", categoryId);
        body.put("amount", amount);
        as("alice").body(body).when().post("/boards/{id}/entries", boardId).then().statusCode(201);
    }

    void goal(Long categoryId, String from, String to, String giorgioPct, String federicaPct) {
        Map<String, Object> body = new HashMap<>();
        body.put("categoryId", categoryId);
        body.put("validFrom", from);
        body.put("validTo", to);
        body.put("shares", List.of(
                Map.of("accountId", giorgio, "percentage", giorgioPct),
                Map.of("accountId", federica, "percentage", federicaPct)));
        as("alice").body(body).when().post("/boards/{id}/goals", boardId).then().statusCode(201);
    }

    BigDecimal value(Response response, String list, long accountId, String field) {
        return new BigDecimal(response.jsonPath()
                .getString(list + ".find { it.accountId == " + accountId + " }." + field));
    }

    @Test
    void given_goals_when_statusForJanuary_then_spentExpectedAndDifferenceFollowGoals() {
        // given
        givenGoals();

        // when
        Response response = as("bob").queryParam("from", "2026-01-01").queryParam("to", "2026-01-31")
                .when().get("/boards/{id}/goals/status", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(value(response, "accounts", giorgio, "spent")).isEqualByComparingTo("120");
        assertThat(value(response, "accounts", giorgio, "expected")).isEqualByComparingTo("110");
        assertThat(value(response, "accounts", giorgio, "difference")).isEqualByComparingTo("10");
        assertThat(value(response, "accounts", federica, "spent")).isEqualByComparingTo("40");
        assertThat(value(response, "accounts", federica, "expected")).isEqualByComparingTo("50");
        assertThat(value(response, "accounts", federica, "difference")).isEqualByComparingTo("-10");
        assertThat(new BigDecimal(response.jsonPath().getString("uncoveredExpense"))).isEqualByComparingTo("0");
    }

    @Test
    void given_goals_when_statusForFebruary_then_cumulativeStartsFromTheBeginningOfTheBoard() {
        // given
        givenGoals();

        // when
        Response response = as("bob").queryParam("from", "2026-02-01").queryParam("to", "2026-02-28")
                .when().get("/boards/{id}/goals/status", boardId);

        // then
        assertThat(value(response, "accounts", federica, "spent")).isEqualByComparingTo("100");
        assertThat(value(response, "accounts", federica, "expected")).isEqualByComparingTo("30");
        assertThat(value(response, "cumulative", giorgio, "spent")).isEqualByComparingTo("120");
        assertThat(value(response, "cumulative", giorgio, "expected")).isEqualByComparingTo("180");
        assertThat(value(response, "cumulative", giorgio, "difference")).isEqualByComparingTo("-60");
        assertThat(value(response, "cumulative", federica, "difference")).isEqualByComparingTo("60");
    }

    @Test
    void given_goals_when_statusWithoutDates_then_wholeHistoryIsUsed() {
        // given
        givenGoals();

        // when
        Response response = as("bob").when().get("/boards/{id}/goals/status", boardId);

        // then
        assertThat(value(response, "accounts", federica, "difference")).isEqualByComparingTo("60");
        assertThat(value(response, "cumulative", federica, "difference")).isEqualByComparingTo("60");
    }

    @Test
    void given_goals_when_statusForJanuary_then_cumulativeIsTheWholeHistoryNotOnlyUntilTheEndOfThePeriod() {
        // given
        givenGoals();

        // when
        Response response = as("bob").queryParam("from", "2026-01-01").queryParam("to", "2026-01-31")
                .when().get("/boards/{id}/goals/status", boardId);

        // then: il periodo e' gennaio, il saldo cumulato comprende anche febbraio
        assertThat(value(response, "accounts", giorgio, "difference")).isEqualByComparingTo("10");
        assertThat(value(response, "cumulative", giorgio, "difference")).isEqualByComparingTo("-60");
        assertThat(value(response, "cumulative", federica, "difference")).isEqualByComparingTo("60");
    }

    @Test
    void given_futureEntryAndRecurrence_when_status_then_cumulativeHasFutureEntriesButOccurrencesOnlyUntilToday() {
        // given
        givenGoals();
        LocalDate today = LocalDate.now();
        entry(today.plusDays(40).toString(), federica, spesa, "100");
        Map<String, Object> body = new HashMap<>();
        body.put("frequency", "MONTHLY");
        body.put("startDate", today.minusDays(40).toString());
        body.put("endDate", today.plusMonths(6).toString());
        body.put("accountId", giorgio);
        body.put("categoryId", spesa);
        body.put("amount", "100");
        as("alice").body(body).when().post("/boards/{id}/recurrences", boardId).then().statusCode(201);

        // when
        Response response = as("bob").queryParam("from", "2026-01-01").queryParam("to", "2026-01-31")
                .when().get("/boards/{id}/goals/status", boardId);

        // then: -60 dello storico, -50 per l'entry futura di Federica (50/50), +100 per le due occorrenze gia'
        // avvenute (200 pagati da Giorgio, 100 attesi); le quattro occorrenze future non contano
        assertThat(value(response, "cumulative", giorgio, "difference")).isEqualByComparingTo("-10");
        assertThat(value(response, "cumulative", federica, "difference")).isEqualByComparingTo("10");
    }

    @Test
    void given_income_when_statusForJanuary_then_incomeCountsAsNegativeExpense() {
        // given: rimborso di 40 a Giorgio, coperto dal default globale 50/50
        givenGoals();
        entry("2026-01-20", giorgio, stipendio, "40");

        // when
        Response response = as("bob").queryParam("from", "2026-01-01").queryParam("to", "2026-01-31")
                .when().get("/boards/{id}/goals/status", boardId);

        // then
        assertThat(value(response, "accounts", giorgio, "spent")).isEqualByComparingTo("80");
        assertThat(value(response, "accounts", giorgio, "expected")).isEqualByComparingTo("90");
        assertThat(value(response, "accounts", giorgio, "difference")).isEqualByComparingTo("-10");
        assertThat(value(response, "accounts", federica, "expected")).isEqualByComparingTo("30");
        assertThat(value(response, "accounts", federica, "difference")).isEqualByComparingTo("10");
    }

    @Test
    void given_incomeWithoutGoals_when_status_then_incomeIsNotUncoveredExpense() {
        // given no goals
        entry("2026-01-20", giorgio, stipendio, "40");

        // when
        Response response = as("bob").when().get("/boards/{id}/goals/status", boardId);

        // then
        assertThat(new BigDecimal(response.jsonPath().getString("uncoveredExpense"))).isEqualByComparingTo("260");
        assertThat(value(response, "accounts", giorgio, "spent")).isEqualByComparingTo("20");
    }

    @Test
    void given_noGoals_when_status_then_expensesAreUncovered() {
        // given no goals

        // when
        Response response = as("bob").when().get("/boards/{id}/goals/status", boardId);

        // then
        assertThat(new BigDecimal(response.jsonPath().getString("uncoveredExpense"))).isEqualByComparingTo("260");
        assertThat(value(response, "accounts", giorgio, "expected")).isEqualByComparingTo("0");
        assertThat(value(response, "accounts", giorgio, "spent")).isEqualByComparingTo("20");
    }

    @Test
    void given_fromAfterTo_when_status_then_returns400() {
        // given
        givenGoals();

        // when
        Response response = as("bob").queryParam("from", "2026-02-01").queryParam("to", "2026-01-01")
                .when().get("/boards/{id}/goals/status", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_nonMember_when_status_then_returns404() {
        // given
        givenGoals();

        // when
        Response response = as("mallory").when().get("/boards/{id}/goals/status", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_monthlyRecurrence_when_status_then_occurrencesCountLikeEntries() {
        // given
        givenGoals();
        Map<String, Object> body = new HashMap<>();
        body.put("frequency", "MONTHLY");
        body.put("startDate", "2026-03-01");
        body.put("endDate", "2026-04-30");
        body.put("accountId", giorgio);
        body.put("categoryId", spesa);
        body.put("amount", "100");
        as("alice").body(body).when().post("/boards/{id}/recurrences", boardId).then().statusCode(201);

        // when
        Response response = as("bob").queryParam("from", "2026-03-01").queryParam("to", "2026-04-30")
                .when().get("/boards/{id}/goals/status", boardId);

        // then: due occorrenze da 100 con il default globale 50/50
        assertThat(value(response, "accounts", giorgio, "spent")).isEqualByComparingTo("200");
        assertThat(value(response, "accounts", giorgio, "expected")).isEqualByComparingTo("100");
    }
}
