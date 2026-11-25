package it.vitalegi.spesucce.stats;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.path.json.JsonPath;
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

/**
 * Dati di prova (board "Casa"):
 * <pre>
 * Account: Intesa (saldo iniziale 1000), Contanti (50)
 * Entry:   10/01 Intesa   Stipendio (entrata) 2000
 *          15/01 Intesa   Bollette            100
 *          20/01 Contanti Spesa                30
 *          05/02 Intesa   Spesa               200
 *          10/02 Contanti Spesa                20
 * Trasf.:  25/01 Intesa -> Contanti 100
 *          15/02 Contanti -> Intesa  10
 * </pre>
 */
@QuarkusTest
@TestProfile(SandboxProfile.class)
class StatsResourceTest extends ApiTest {

    long boardId;
    long intesa;
    long contanti;
    long spesa;
    long bollette;
    long stipendio;

    @BeforeEach
    void setUp() {
        boardId = createBoard("alice", "Casa");
        intesa = account("Intesa", "1000");
        contanti = account("Contanti", "50");
        spesa = createCategory("alice", boardId, "Spesa", "EXPENSE");
        bollette = createCategory("alice", boardId, "Bollette", "EXPENSE");
        stipendio = createCategory("alice", boardId, "Stipendio", "INCOME");
        entry("2026-01-10", intesa, stipendio, "2000");
        entry("2026-01-15", intesa, bollette, "100");
        entry("2026-01-20", contanti, spesa, "30");
        entry("2026-02-05", intesa, spesa, "200");
        entry("2026-02-10", contanti, spesa, "20");
        transfer("2026-01-25", intesa, contanti, "100");
        transfer("2026-02-15", contanti, intesa, "10");
    }

    long account(String name, String initialBalance) {
        return as("alice").body(Map.of("name", name, "initialBalance", initialBalance))
                .when().post("/boards/{id}/accounts", boardId).then().statusCode(201)
                .extract().jsonPath().getLong("id");
    }

    void entry(String date, long accountId, long categoryId, String amount) {
        Map<String, Object> body = new HashMap<>();
        body.put("date", date);
        body.put("accountId", accountId);
        body.put("categoryId", categoryId);
        body.put("amount", amount);
        body.put("tagIds", List.of());
        as("alice").body(body).when().post("/boards/{id}/entries", boardId).then().statusCode(201);
    }

    void transfer(String date, long from, long to, String amount) {
        as("alice").body(Map.of("date", date, "fromAccountId", from, "toAccountId", to, "amount", amount))
                .when().post("/boards/{id}/transfers", boardId).then().statusCode(201);
    }

    static BigDecimal dec(JsonPath json, String path) {
        return new BigDecimal(json.getString(path));
    }

    @Test
    void given_movements_when_balancesAtEndOfJanuary_then_includeInitialBalanceEntriesAndTransfers() {
        // given
        String date = "2026-01-31";

        // when
        Response response = as("alice").queryParam("date", date).when().get("/boards/{id}/balances", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        JsonPath json = response.jsonPath();
        assertThat(dec(json, "find { it.accountId == " + intesa + " }.balance")).isEqualByComparingTo("2800");
        assertThat(dec(json, "find { it.accountId == " + contanti + " }.balance")).isEqualByComparingTo("120");
    }

    @Test
    void given_movements_when_balancesWithoutDate_then_useAllMovementsUpToToday() {
        // given
        // no date: today, after all fixture movements

        // when
        Response response = as("alice").when().get("/boards/{id}/balances", boardId);

        // then
        JsonPath json = response.jsonPath();
        assertThat(dec(json, "find { it.accountId == " + intesa + " }.balance")).isEqualByComparingTo("2610");
        assertThat(dec(json, "find { it.accountId == " + contanti + " }.balance")).isEqualByComparingTo("90");
    }

    @Test
    void given_movements_when_summaryOfJanuary_then_totalsByCategoryAndNetExpensesByAccount() {
        // given
        String from = "2026-01-01";
        String to = "2026-01-31";

        // when
        Response response = as("alice").queryParam("from", from).queryParam("to", to)
                .when().get("/boards/{id}/stats/summary", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        JsonPath json = response.jsonPath();
        assertThat(dec(json, "income")).isEqualByComparingTo("2000");
        assertThat(dec(json, "expense")).isEqualByComparingTo("130");
        assertThat(dec(json, "net")).isEqualByComparingTo("1870");
        assertThat(dec(json, "byCategory.find { it.categoryId == " + stipendio + " }.total")).isEqualByComparingTo("2000");
        assertThat(dec(json, "byCategory.find { it.categoryId == " + bollette + " }.total")).isEqualByComparingTo("100");
        assertThat(dec(json, "byCategory.find { it.categoryId == " + spesa + " }.total")).isEqualByComparingTo("30");
        String intesaRow = "byAccount.find { it.accountId == " + intesa + " }";
        assertThat(dec(json, intesaRow + ".income")).isEqualByComparingTo("2000");
        assertThat(dec(json, intesaRow + ".expense")).isEqualByComparingTo("100");
        assertThat(dec(json, intesaRow + ".transfersOut")).isEqualByComparingTo("100");
        assertThat(dec(json, intesaRow + ".netExpense")).isEqualByComparingTo("200");
        String contantiRow = "byAccount.find { it.accountId == " + contanti + " }";
        assertThat(dec(json, contantiRow + ".transfersIn")).isEqualByComparingTo("100");
        assertThat(dec(json, contantiRow + ".netExpense")).isEqualByComparingTo("-70");
    }

    @Test
    void given_movements_when_monthlyTrendWithoutGrouping_then_everyMonthHasIncomeAndExpense() {
        // given
        String from = "2026-01-01";
        String to = "2026-03-31";

        // when
        Response response = as("alice").queryParam("from", from).queryParam("to", to)
                .queryParam("granularity", "MONTH").when().get("/boards/{id}/stats/trend", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        JsonPath json = response.jsonPath();
        assertThat(json.getList("periodStart", String.class)).containsExactly("2026-01-01", "2026-02-01", "2026-03-01");
        assertThat(dec(json, "[0].income")).isEqualByComparingTo("2000");
        assertThat(dec(json, "[0].expense")).isEqualByComparingTo("130");
        assertThat(dec(json, "[1].expense")).isEqualByComparingTo("220");
        assertThat(dec(json, "[2].expense")).isEqualByComparingTo("0");
    }

    @Test
    void given_movements_when_monthlyTrendByCategory_then_onlyCategoriesWithMovements() {
        // given
        String from = "2026-01-01";
        String to = "2026-02-28";

        // when
        Response response = as("alice").queryParam("from", from).queryParam("to", to)
                .queryParam("granularity", "MONTH").queryParam("groupBy", "CATEGORY")
                .when().get("/boards/{id}/stats/trend", boardId);

        // then
        JsonPath json = response.jsonPath();
        assertThat(json.getList("findAll { it.periodStart == '2026-01-01' }.categoryId", Long.class))
                .containsExactlyInAnyOrder(stipendio, bollette, spesa);
        assertThat(dec(json, "find { it.periodStart == '2026-02-01' && it.categoryId == " + spesa + " }.expense"))
                .isEqualByComparingTo("220");
        assertThat(json.getList("findAll { it.periodStart == '2026-02-01' }")).hasSize(1);
    }

    @Test
    void given_movements_when_monthlyTrendByAccount_then_netExpensesIncludeTransfers() {
        // given
        String from = "2026-01-01";
        String to = "2026-02-28";

        // when
        Response response = as("alice").queryParam("from", from).queryParam("to", to)
                .queryParam("granularity", "MONTH").queryParam("groupBy", "ACCOUNT")
                .when().get("/boards/{id}/stats/trend", boardId);

        // then
        JsonPath json = response.jsonPath();
        String febContanti = "find { it.periodStart == '2026-02-01' && it.accountId == " + contanti + " }";
        assertThat(dec(json, febContanti + ".expense")).isEqualByComparingTo("20");
        assertThat(dec(json, febContanti + ".transfersOut")).isEqualByComparingTo("10");
        assertThat(dec(json, febContanti + ".netExpense")).isEqualByComparingTo("30");
        String febIntesa = "find { it.periodStart == '2026-02-01' && it.accountId == " + intesa + " }";
        assertThat(dec(json, febIntesa + ".netExpense")).isEqualByComparingTo("190");
    }

    @Test
    void given_movements_when_monthlyBalanceTrend_then_balanceAtEachMonthEnd() {
        // given
        String from = "2026-01-01";
        String to = "2026-02-28";

        // when
        Response response = as("alice").queryParam("from", from).queryParam("to", to)
                .queryParam("granularity", "MONTH").when().get("/boards/{id}/stats/balance-trend", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        JsonPath json = response.jsonPath();
        assertThat(dec(json, "find { it.date == '2026-01-31' && it.accountId == " + intesa + " }.balance"))
                .isEqualByComparingTo("2800");
        assertThat(dec(json, "find { it.date == '2026-02-28' && it.accountId == " + intesa + " }.balance"))
                .isEqualByComparingTo("2610");
        assertThat(dec(json, "find { it.date == '2026-02-28' && it.accountId == " + contanti + " }.balance"))
                .isEqualByComparingTo("90");
    }

    @Test
    void given_missingRange_when_trend_then_returns400() {
        // given
        // no from / to

        // when
        Response response = as("alice").queryParam("granularity", "MONTH").when().get("/boards/{id}/stats/trend", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_tooManyPeriods_when_dailyTrendOverYears_then_returns400() {
        // given
        String from = "2020-01-01";
        String to = "2026-12-31";

        // when
        Response response = as("alice").queryParam("from", from).queryParam("to", to)
                .queryParam("granularity", "DAY").when().get("/boards/{id}/stats/trend", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_nonMember_when_summary_then_returns404() {
        // given
        String user = "mallory";

        // when
        Response response = as(user).queryParam("from", "2026-01-01").queryParam("to", "2026-01-31")
                .when().get("/boards/{id}/stats/summary", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }
}
