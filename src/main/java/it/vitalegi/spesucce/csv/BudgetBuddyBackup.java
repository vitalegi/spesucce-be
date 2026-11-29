package it.vitalegi.spesucce.csv;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Backup JSON di budget-buddy (`expenseStore.export()`): account e categorie con il loro id, movimenti che li
 * referenziano. Gli importi sono stringhe sempre positive; la direzione dipende da debitId/creditId.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
record BudgetBuddyBackup(List<Category> categories, List<Account> accounts, List<Expense> expenses) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Account(String id, String name, String currency) {
    }

    /** type: credit, debit o transfer. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Category(String id, String type, String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Expense(String id, String date, String creditId, String debitId, String categoryId, String amount,
                   String description) {
    }
}
