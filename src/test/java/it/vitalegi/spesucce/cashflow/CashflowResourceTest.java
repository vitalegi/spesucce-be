package it.vitalegi.spesucce.cashflow;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import it.vitalegi.spesucce.support.ApiTest;
import it.vitalegi.spesucce.support.SandboxProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(SandboxProfile.class)
class CashflowResourceTest extends ApiTest {

    long boardId;
    long intesa;
    long assicurazione;
    long stipendio;

    @BeforeEach
    void setUp() {
        boardId = createBoard("alice", "Casa");
        intesa = createAccount("alice", boardId, "Intesa");
        assicurazione = createCategory("alice", boardId, "Assicurazione", "EXPENSE");
        stipendio = createCategory("alice", boardId, "Stipendio", "INCOME");
        join(boardId, "alice", "bob");
    }

    Map<String, Object> entry(String date, long categoryId, String amount, Integer cashflowMonths) {
        Map<String, Object> body = new HashMap<>();
        body.put("date", date);
        body.put("accountId", intesa);
        body.put("categoryId", categoryId);
        body.put("amount", amount);
        body.put("cashflowMonths", cashflowMonths);
        return body;
    }

    Response createEntry(Map<String, Object> body) {
        return as("bob").body(body).when().post("/boards/{id}/entries", boardId);
    }

    Response cashflow(String from, String to) {
        return as("bob").queryParam("from", from).queryParam("to", to)
                .when().get("/boards/{id}/cashflow", boardId);
    }

    BigDecimal expense(Response response, String month) {
        return new BigDecimal(response.jsonPath().getString("find { it.month == '" + month + "' }.expense"));
    }

    @Test
    void given_entrySpreadOver12Months_when_create_then_cashflowMonthsIsStored() {
        // given
        Map<String, Object> body = entry("2026-01-15", assicurazione, "1200", 12);

        // when
        Response response = createEntry(body);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.jsonPath().getInt("cashflowMonths")).isEqualTo(12);
    }

    @Test
    void given_entrySpreadOver12Months_when_cashflow_then_eachMonthHasOneTwelfth() {
        // given
        createEntry(entry("2026-01-15", assicurazione, "1200", 12)).then().statusCode(201);

        // when
        Response response = cashflow("2025-12-01", "2026-03-31");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getList("month", String.class))
                .containsExactly("2025-12-01", "2026-01-01", "2026-02-01", "2026-03-01");
        assertThat(expense(response, "2025-12-01")).isEqualByComparingTo("0");
        assertThat(expense(response, "2026-01-01")).isEqualByComparingTo("100");
        assertThat(expense(response, "2026-03-01")).isEqualByComparingTo("100");
    }

    @Test
    void given_amountNotDivisible_when_cashflow_then_lastQuotaTakesTheRemainder() {
        // given
        createEntry(entry("2026-01-15", assicurazione, "100", 3)).then().statusCode(201);

        // when
        Response response = cashflow("2026-01-01", "2026-03-31");

        // then
        assertThat(expense(response, "2026-01-01")).isEqualByComparingTo("33.333333");
        assertThat(expense(response, "2026-02-01")).isEqualByComparingTo("33.333333");
        assertThat(expense(response, "2026-03-01")).isEqualByComparingTo("33.333334");
    }

    @Test
    void given_entrySpreadFromBeforeTheRange_when_cashflow_then_itsQuotasInRangeAreCounted() {
        // given
        createEntry(entry("2026-01-15", assicurazione, "1200", 12)).then().statusCode(201);

        // when
        Response response = cashflow("2026-06-01", "2026-06-30");

        // then
        assertThat(expense(response, "2026-06-01")).isEqualByComparingTo("100");
    }

    @Test
    void given_entriesWithoutSpread_when_cashflow_then_theyCountFullyInTheirMonth() {
        // given
        createEntry(entry("2026-01-27", stipendio, "2000", null)).then().statusCode(201);
        createEntry(entry("2026-01-15", assicurazione, "1200", 12)).then().statusCode(201);

        // when
        Response response = cashflow("2026-01-01", "2026-01-31");

        // then
        assertThat(new BigDecimal(response.jsonPath().getString("[0].income"))).isEqualByComparingTo("2000");
        assertThat(new BigDecimal(response.jsonPath().getString("[0].expense"))).isEqualByComparingTo("100");
        assertThat(new BigDecimal(response.jsonPath().getString("[0].net"))).isEqualByComparingTo("1900");
    }

    @Test
    void given_spreadEntry_when_summary_then_statisticsStillUseTheFullAmount() {
        // given
        createEntry(entry("2026-01-15", assicurazione, "1200", 12)).then().statusCode(201);

        // when
        Response response = as("bob").queryParam("from", "2026-01-01").queryParam("to", "2026-01-31")
                .when().get("/boards/{id}/stats/summary", boardId);

        // then
        assertThat(new BigDecimal(response.jsonPath().getString("expense"))).isEqualByComparingTo("1200");
    }

    @Test
    void given_groupByCategory_when_cashflow_then_rowsArePerMonthAndCategory() {
        // given
        createEntry(entry("2026-01-27", stipendio, "2000", null)).then().statusCode(201);
        createEntry(entry("2026-01-15", assicurazione, "1200", 12)).then().statusCode(201);

        // when
        Response response = as("bob").queryParam("from", "2026-01-01").queryParam("to", "2026-02-28")
                .queryParam("groupBy", "CATEGORY").when().get("/boards/{id}/cashflow", boardId);

        // then
        assertThat(response.jsonPath().getList("categoryId", Long.class))
                .containsExactly(assicurazione, stipendio, assicurazione);
        assertThat(response.jsonPath().getList("month", String.class))
                .containsExactly("2026-01-01", "2026-01-01", "2026-02-01");
    }

    @Test
    void given_cashflowMonthsOutOfRange_when_create_then_returns400() {
        // given
        Map<String, Object> one = entry("2026-01-15", assicurazione, "1200", 1);
        Map<String, Object> tooMany = entry("2026-01-15", assicurazione, "1200", 121);

        // when
        Response first = createEntry(one);
        Response second = createEntry(tooMany);

        // then
        assertThat(first.statusCode()).isEqualTo(400);
        assertThat(second.statusCode()).isEqualTo(400);
    }

    @Test
    void given_missingRange_when_cashflow_then_returns400() {
        // given no entries

        // when
        Response response = as("bob").when().get("/boards/{id}/cashflow", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_nonMember_when_cashflow_then_returns404() {
        // given no entries

        // when
        Response response = as("mallory").queryParam("from", "2026-01-01").queryParam("to", "2026-01-31")
                .when().get("/boards/{id}/cashflow", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }
}
