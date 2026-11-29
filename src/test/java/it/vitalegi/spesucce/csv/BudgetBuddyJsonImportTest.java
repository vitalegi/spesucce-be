package it.vitalegi.spesucce.csv;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import it.vitalegi.spesucce.support.ApiTest;
import it.vitalegi.spesucce.support.SandboxProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/** Import del backup JSON di budget-buddy ({categories, accounts, expenses}) sull'endpoint /import/budget-buddy. */
@QuarkusTest
@TestProfile(SandboxProfile.class)
class BudgetBuddyJsonImportTest extends ApiTest {

    static final String ACCOUNTS = """
            "accounts": [
              {"id": "a-intesa", "name": "Intesa", "currency": "EUR", "active": true, "icon": "", "color": ""},
              {"id": "a-directa", "name": "Directa", "currency": "EUR", "active": false, "icon": "", "color": ""}
            ]""";

    static final String CATEGORIES = """
            "categories": [
              {"id": "c-bollette", "type": "debit", "name": "Bollette", "active": true, "icon": "", "color": ""},
              {"id": "c-stipendio", "type": "credit", "name": "Stipendio", "active": true, "icon": "", "color": ""},
              {"id": "c-giroconti", "type": "transfer", "name": "Giroconti", "active": true, "icon": "", "color": ""}
            ]""";

    long boardId;

    @BeforeEach
    void setUp() {
        boardId = createBoard("alice", "Casa");
    }

    static String backup(String expenses) {
        return "{" + CATEGORIES + "," + ACCOUNTS + ", \"expenses\": [" + expenses + "]}";
    }

    static String expense(String id, String date, String creditId, String debitId, String categoryId, String amount,
                          String description) {
        return """
                {"id": "%s", "date": "%s", "creditId": %s, "debitId": %s, "categoryId": %s, "amount": "%s",
                 "description": "%s", "creationDate": "2026-10-26T14:53:24.142Z", "lastUpdate": "2026-10-26T14:53:24.142Z"}
                """.formatted(id, date, quoted(creditId), quoted(debitId), quoted(categoryId), amount, description);
    }

    static String quoted(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }

    Response importBackup(String json) {
        return as("alice").contentType("text/plain; charset=UTF-8").body(json)
                .when().post("/boards/{id}/import/budget-buddy", boardId);
    }

    String export(String kind) {
        return as("alice").when().get("/boards/{id}/export/" + kind, boardId).asString();
    }

    @Test
    void given_backupWithExpenseIncomeAndTransfers_when_import_then_directionsAndCategoriesFollowBudgetBuddy() {
        // given
        String json = backup(String.join(",",
                expense("e1", "2025-10-28", null, "a-intesa", "c-bollette", "27.95", "Fastweb"),
                expense("e2", "2025-10-27", "a-intesa", null, "c-stipendio", "2000", ""),
                expense("e3", "2026-10-26", "a-intesa", "a-directa", null, "200", ""),
                expense("e4", "2026-10-27", "a-directa", "a-intesa", "c-giroconti", "50", "rientro")));

        // when
        Response response = importBackup(json);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getInt("entries")).isEqualTo(2);
        assertThat(response.jsonPath().getInt("transfers")).isEqualTo(2);
        assertThat(response.jsonPath().getInt("createdAccounts")).isEqualTo(2);
        assertThat(response.jsonPath().getInt("createdCategories")).isEqualTo(2);
        assertThat(export("entries").split("\r?\n")).contains(
                "2025-10-28;Intesa;Bollette;EXPENSE;27.95;Fastweb;;",
                "2025-10-27;Intesa;Stipendio;INCOME;2000;;;");
        assertThat(export("transfers").split("\r?\n")).contains(
                "2026-10-26;Directa;Intesa;200;",
                "2026-10-27;Intesa;Directa;50;rientro");
    }

    @Test
    void given_backup_when_imported_then_totalsAreTheSumOfThePositiveAmounts() {
        // given
        String json = backup(String.join(",",
                expense("e1", "2025-10-28", null, "a-intesa", "c-bollette", "27.95", "Fastweb"),
                expense("e2", "2025-10-29", null, "a-intesa", "c-bollette", "12.05", "Luce"),
                expense("e3", "2025-10-27", "a-intesa", null, "c-stipendio", "2000", "")));

        // when
        importBackup(json).then().statusCode(200);

        // then
        Response summary = as("alice").when().get("/boards/{id}/stats/summary", boardId);
        assertThat(new BigDecimal(summary.jsonPath().getString("expense"))).isEqualByComparingTo("40");
        assertThat(new BigDecimal(summary.jsonPath().getString("income"))).isEqualByComparingTo("2000");
    }

    @Test
    void given_movementWithUnknownAccount_when_import_then_returns400WithItsPositionAndNothingIsImported() {
        // given
        String json = backup(String.join(",",
                expense("e1", "2025-10-28", null, "a-intesa", "c-bollette", "27.95", "Fastweb"),
                expense("e2", "2025-10-29", null, "a-sconosciuto", "c-bollette", "10", "")));

        // when
        Response response = importBackup(json);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.jsonPath().getList("errors.line", Integer.class)).containsExactly(2);
        assertThat(response.jsonPath().getString("errors[0].message")).contains("a-sconosciuto");
        assertThat(export("entries").split("\r?\n")).hasSize(1);
    }

    @Test
    void given_movementWithoutAccounts_when_import_then_returns400() {
        // given
        String json = backup(expense("e1", "2025-10-28", null, null, "c-bollette", "10", ""));

        // when
        Response response = importBackup(json);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.jsonPath().getList("errors.line", Integer.class)).containsExactly(1);
    }

    @Test
    void given_expenseWithoutCategory_when_import_then_returns400() {
        // given
        String json = backup(expense("e1", "2025-10-28", null, "a-intesa", null, "10", ""));

        // when
        Response response = importBackup(json);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_accountInAnotherCurrency_when_import_then_returns400() {
        // given
        String json = backup(expense("e1", "2025-10-28", null, "a-intesa", "c-bollette", "10", ""))
                .replace("\"currency\": \"EUR\", \"active\": true", "\"currency\": \"USD\", \"active\": true");

        // when
        Response response = importBackup(json);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.jsonPath().getString("errors[0].message")).contains("USD");
    }

    @Test
    void given_nonPositiveAmount_when_import_then_returns400() {
        // given
        String json = backup(expense("e1", "2025-10-28", null, "a-intesa", "c-bollette", "0", ""));

        // when
        Response response = importBackup(json);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_malformedJson_when_import_then_returns400ForTheWholeFile() {
        // given
        String json = "{\"accounts\": [";

        // when
        Response response = importBackup(json);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.jsonPath().getList("errors.line", Integer.class)).containsExactly(0);
    }
}
