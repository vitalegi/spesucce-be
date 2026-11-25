package it.vitalegi.spesucce.csv;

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
class CsvResourceTest extends ApiTest {

    long boardId;
    long intesa;
    long contanti;
    long spesa;
    long stipendio;
    long vacanza;

    @BeforeEach
    void setUp() {
        boardId = createBoard("alice", "Casa");
        intesa = createAccount("alice", boardId, "Intesa");
        contanti = createAccount("alice", boardId, "Contanti");
        spesa = createCategory("alice", boardId, "Spesa", "EXPENSE");
        stipendio = createCategory("alice", boardId, "Stipendio", "INCOME");
        vacanza = createTag("alice", boardId, "vacanza");
        join(boardId, "alice", "bob");
    }

    void entry(String date, long accountId, long categoryId, String amount, String description, List<Long> tags) {
        Map<String, Object> body = new HashMap<>();
        body.put("date", date);
        body.put("accountId", accountId);
        body.put("categoryId", categoryId);
        body.put("amount", amount);
        body.put("description", description);
        body.put("tagIds", tags);
        as("alice").body(body).when().post("/boards/{id}/entries", boardId).then().statusCode(201);
    }

    Response importText(String user, long board, String kind, String text) {
        return as(user).contentType("text/plain; charset=UTF-8").body(text)
                .when().post("/boards/{id}/import/" + kind, board);
    }

    long newBoard() {
        return createBoard("alice", "Nuova");
    }

    BigDecimal summary(long board, String field) {
        return new BigDecimal(as("alice").when().get("/boards/{id}/stats/summary", board)
                .jsonPath().getString(field));
    }

    @Test
    void given_entries_when_exportEntries_then_csvHasHeaderAndOneRowPerEntry() {
        // given
        entry("2026-11-20", intesa, spesa, "12.5", "pane; latte", List.of(vacanza));
        entry("2026-11-01", intesa, stipendio, "2000", null, List.of());

        // when
        Response response = as("bob").when().get("/boards/{id}/export/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.contentType()).startsWith("text/csv");
        assertThat(response.asString().split("\r?\n")).containsExactly(
                "date;account;category;type;amount;description;tags;cashflowMonths",
                "2026-11-01;Intesa;Stipendio;INCOME;2000;;;",
                "2026-11-20;Intesa;Spesa;EXPENSE;12.5;\"pane; latte\";vacanza;");
    }

    @Test
    void given_transfers_when_exportTransfers_then_csvHasAccountNames() {
        // given
        as("alice").body(Map.of("date", "2026-11-20", "fromAccountId", intesa, "toAccountId", contanti,
                "amount", "50")).when().post("/boards/{id}/transfers", boardId).then().statusCode(201);

        // when
        Response response = as("bob").when().get("/boards/{id}/export/transfers", boardId);

        // then
        assertThat(response.asString().split("\r?\n")).containsExactly(
                "date;fromAccount;toAccount;amount;description",
                "2026-11-20;Intesa;Contanti;50;");
    }

    @Test
    void given_exportedEntries_when_importedIntoEmptyBoard_then_referencesAreCreatedAndTotalsMatch() {
        // given
        entry("2026-11-20", intesa, spesa, "12.5", "pane", List.of(vacanza));
        entry("2026-11-01", contanti, stipendio, "2000", null, List.of());
        String csv = as("alice").when().get("/boards/{id}/export/entries", boardId).asString();
        long target = newBoard();

        // when
        Response response = importText("alice", target, "entries", csv);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getInt("entries")).isEqualTo(2);
        assertThat(response.jsonPath().getInt("createdAccounts")).isEqualTo(2);
        assertThat(response.jsonPath().getInt("createdCategories")).isEqualTo(2);
        assertThat(response.jsonPath().getInt("createdTags")).isEqualTo(1);
        assertThat(summary(target, "expense")).isEqualByComparingTo("12.5");
        assertThat(summary(target, "income")).isEqualByComparingTo("2000");
    }

    @Test
    void given_existingNamesWithDifferentCase_when_importEntries_then_theyAreReused() {
        // given
        String csv = "date;account;category;type;amount;description;tags;cashflowMonths\n"
                + "2026-11-20;INTESA;spesa;EXPENSE;10;;VACANZA;\n";

        // when
        Response response = importText("alice", boardId, "entries", csv);

        // then
        assertThat(response.jsonPath().getInt("createdAccounts")).isZero();
        assertThat(response.jsonPath().getInt("createdCategories")).isZero();
        assertThat(response.jsonPath().getInt("createdTags")).isZero();
    }

    @Test
    void given_invalidRow_when_importEntries_then_returns400WithLineAndNothingIsImported() {
        // given
        String csv = "date;account;category;type;amount;description;tags;cashflowMonths\n"
                + "2026-11-20;Intesa;Spesa;EXPENSE;10;;;\n"
                + "20/11/2026;Intesa;Spesa;EXPENSE;10;;;\n";

        // when
        Response response = importText("alice", boardId, "entries", csv);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.jsonPath().getList("errors.line", Integer.class)).containsExactly(3);
        assertThat(summary(boardId, "expense")).isEqualByComparingTo("0");
    }

    @Test
    void given_exportedTransfers_when_imported_then_transfersAreCreated() {
        // given
        String csv = "date;fromAccount;toAccount;amount;description\n2026-11-20;Intesa;Nuovo conto;50;giroconto\n";

        // when
        Response response = importText("alice", boardId, "transfers", csv);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getInt("transfers")).isEqualTo(1);
        assertThat(response.jsonPath().getInt("createdAccounts")).isEqualTo(1);
    }

    @Test
    void given_member_when_import_then_returns403() {
        // given
        String csv = "date;fromAccount;toAccount;amount;description\n2026-11-20;Intesa;Contanti;50;\n";

        // when
        Response response = importText("bob", boardId, "transfers", csv);

        // then
        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void given_nonMember_when_export_then_returns404() {
        // given no entries

        // when
        Response response = as("mallory").when().get("/boards/{id}/export/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_cosucceTsv_when_import_then_usernamesBecomeAccountsAndCategoriesAreExpenses() {
        // given
        String tsv = "06/01/2023\t50,15 € \tBollette\tGas 2023-01\tgiorgio\n"
                + "07/01/2023\t1.200,00 €\tAffitto\tGennaio\tfederica\n";

        // when
        Response response = importText("alice", boardId, "cosucce", tsv);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getInt("entries")).isEqualTo(2);
        assertThat(response.jsonPath().getInt("createdAccounts")).isEqualTo(2);
        assertThat(response.jsonPath().getInt("createdCategories")).isEqualTo(2);
        assertThat(summary(boardId, "expense")).isEqualByComparingTo("1250.15");
    }

    @Test
    void given_cosucceExport_when_import_then_rowsAreRead() {
        // given
        String csv = "2023/01/06;giorgio;Bollette;Gas;50.15;12\n2023/01/07;Intesa;Spesa;Pane;3;13\n";

        // when
        Response response = importText("alice", boardId, "cosucce", csv);

        // then
        assertThat(response.jsonPath().getInt("entries")).isEqualTo(2);
        assertThat(response.jsonPath().getInt("createdAccounts")).isEqualTo(1);
        assertThat(summary(boardId, "expense")).isEqualByComparingTo("53.15");
    }

    @Test
    void given_cosucceNegativeAmount_when_import_then_rowIsSkippedAndReported() {
        // given
        String tsv = "06/01/2023\t50,15 €\tBollette\tGas\tgiorgio\n06/01/2023\t-20,00 €\tPareggio\t\tfederica\n";

        // when
        Response response = importText("alice", boardId, "cosucce", tsv);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getInt("entries")).isEqualTo(1);
        assertThat(response.jsonPath().getList("skipped.line", Integer.class)).containsExactly(2);
    }

    @Test
    void given_budgetBuddyCsv_when_import_then_debitIsExpenseCreditIsIncomeAndBothIsTransfer() {
        // given
        String csv = "date;debit account;credit account;category;amount;currency;description\n"
                + "2026-01-10;Intesa;;Spesa;30.5;EUR;supermercato\n"
                + "2026-01-27;;Intesa;Stipendio;2000;EUR;\n"
                + "2026-01-28;Intesa;Directa;Investimenti;500;EUR;PAC\n";

        // when
        Response response = importText("alice", boardId, "budget-buddy", csv);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getInt("entries")).isEqualTo(2);
        assertThat(response.jsonPath().getInt("transfers")).isEqualTo(1);
        assertThat(response.jsonPath().getInt("createdAccounts")).isEqualTo(1);
        assertThat(summary(boardId, "expense")).isEqualByComparingTo("30.5");
        assertThat(summary(boardId, "income")).isEqualByComparingTo("2000");
    }

    @Test
    void given_budgetBuddyRowWithoutAccounts_when_import_then_returns400() {
        // given
        String csv = "date;debit account;credit account;category;amount;currency;description\n"
                + "2026-01-10;;;Spesa;30.5;EUR;\n";

        // when
        Response response = importText("alice", boardId, "budget-buddy", csv);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.jsonPath().getList("errors.line", Integer.class)).containsExactly(2);
    }

    @Test
    void given_budgetBuddyOtherCurrency_when_import_then_returns400() {
        // given
        String csv = "date;debit account;credit account;category;amount;currency;description\n"
                + "2026-01-10;Intesa;;Spesa;30.5;USD;\n";

        // when
        Response response = importText("alice", boardId, "budget-buddy", csv);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }
}
