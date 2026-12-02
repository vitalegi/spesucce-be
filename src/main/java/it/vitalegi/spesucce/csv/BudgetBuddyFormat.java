package it.vitalegi.spesucce.csv;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.vitalegi.spesucce.category.CategoryType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.Optional;

/**
 * Import da budget-buddy, in uno dei due formati dell'app (riconosciuto dal primo carattere: "{" = JSON):
 * <ul>
 *   <li>backup JSON {@code {categories, accounts, expenses}} (vedi {@link BudgetBuddyBackup}); negli errori la "riga" e'
 *   la posizione del movimento in {@code expenses} (1 = primo);</li>
 *   <li>CSV {@code date;debit account;credit account;category;amount;currency;description}.</li>
 * </ul>
 * Solo conto di addebito = uscita, solo conto di accredito = entrata, entrambi = trasferimento dal conto di addebito a
 * quello di accredito (senza categoria: quella eventuale del movimento si ignora). La valuta, se indicata, deve essere
 * quella della board. Date ISO, gg/mm/aaaa o aaaa/mm/gg.
 */
public final class BudgetBuddyFormat extends ImportFormat {

    public static final BudgetBuddyFormat INSTANCE = new BudgetBuddyFormat();

    private static final ObjectMapper JSON = new ObjectMapper();

    private BudgetBuddyFormat() {
    }

    @Override
    public ParsedImport parse(String text, String boardCurrency) {
        if (text != null && text.stripLeading().startsWith("{")) {
            return parseBackup(text, boardCurrency);
        }
        return super.parse(text, boardCurrency);
    }

    private ParsedImport parseBackup(String text, String boardCurrency) {
        BudgetBuddyBackup backup;
        try {
            backup = JSON.readValue(text, BudgetBuddyBackup.class);
        } catch (JsonProcessingException e) {
            return new ParsedImport(List.of(), List.of(),
                    List.of(new LineMessage(0, "JSON non valido: " + e.getOriginalMessage())));
        }
        Map<String, BudgetBuddyBackup.Account> accounts = byId(backup.accounts(), BudgetBuddyBackup.Account::id);
        Map<String, BudgetBuddyBackup.Category> categories = byId(backup.categories(), BudgetBuddyBackup.Category::id);
        List<BudgetBuddyBackup.Expense> expenses = backup.expenses() == null ? List.of() : backup.expenses();
        List<ImportRow> rows = new ArrayList<>();
        List<LineMessage> errors = new ArrayList<>();
        for (int i = 0; i < expenses.size() && errors.size() < MAX_ERRORS; i++) {
            try {
                rows.add(readExpense(i + 1, expenses.get(i), accounts, categories, boardCurrency));
            } catch (IllegalArgumentException e) {
                errors.add(new LineMessage(i + 1, e.getMessage()));
            }
        }
        if (rows.isEmpty() && errors.isEmpty()) {
            errors.add(new LineMessage(0, "Nessun movimento da importare"));
        }
        return new ParsedImport(rows, List.of(), errors);
    }

    private static ImportRow readExpense(int line, BudgetBuddyBackup.Expense e,
                                         Map<String, BudgetBuddyBackup.Account> accounts,
                                         Map<String, BudgetBuddyBackup.Category> categories, String boardCurrency) {
        String label = e.id() == null ? "" : " (movimento " + e.id() + ")";
        try {
            LocalDate date = Dates.parse(e.date() == null ? "" : e.date(), List.of(Dates.ISO));
            BigDecimal amount = positive(Amounts.parse(e.amount()));
            String debit = accountName(e.debitId(), accounts, boardCurrency);
            String credit = accountName(e.creditId(), accounts, boardCurrency);
            String description = optional(e.description());
            if (debit != null && credit != null) {
                if (debit.equalsIgnoreCase(credit)) {
                    throw new IllegalArgumentException("Conto di addebito e di accredito coincidono");
                }
                return new ImportRow.TransferRow(line, date, debit, credit, amount, description);
            }
            if (debit == null && credit == null) {
                throw new IllegalArgumentException("Manca sia il conto di addebito sia quello di accredito");
            }
            BudgetBuddyBackup.Category category = e.categoryId() == null ? null : categories.get(e.categoryId());
            if (category == null || optional(category.name()) == null) {
                throw new IllegalArgumentException("Categoria mancante o sconosciuta: " + e.categoryId());
            }
            return new ImportRow.EntryRow(line, date, debit != null ? debit : credit, category.name().trim(),
                    debit != null ? CategoryType.EXPENSE : CategoryType.INCOME, amount, description, List.of(), null);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(ex.getMessage() + label);
        }
    }

    /** Nome dell'account referenziato (null se l'id e' null); account sconosciuto o in un'altra valuta = errore. */
    private static String accountName(String id, Map<String, BudgetBuddyBackup.Account> accounts,
                                      String boardCurrency) {
        if (id == null) {
            return null;
        }
        BudgetBuddyBackup.Account account = accounts.get(id);
        if (account == null || optional(account.name()) == null) {
            throw new IllegalArgumentException("Account sconosciuto: " + id);
        }
        String currency = optional(account.currency());
        if (currency != null && !currency.equalsIgnoreCase(boardCurrency)) {
            throw new IllegalArgumentException("Account " + account.name() + " in valuta " + currency
                    + ", diversa da quella della board (" + boardCurrency + ")");
        }
        return account.name().trim();
    }

    private static <T> Map<String, T> byId(List<T> items, Function<T, String> id) {
        Map<String, T> map = new HashMap<>();
        if (items != null) {
            items.stream().filter(item -> id.apply(item) != null).forEach(item -> map.put(id.apply(item), item));
        }
        return map;
    }

    @Override
    char separator(String text) {
        return ';';
    }

    @Override
    Optional<ImportRow> read(CsvParser.Row row, String boardCurrency) {
        requireColumns(row, 5);
        LocalDate date = Dates.parse(required(row, 0, "date"), List.of(Dates.ISO, Dates.ITALIAN, Dates.SLASHED));
        String debit = optional(row.get(1));
        String credit = optional(row.get(2));
        BigDecimal amount = positive(Amounts.parse(required(row, 4, "amount")));
        String currency = optional(row.get(5));
        if (currency != null && !currency.equalsIgnoreCase(boardCurrency)) {
            throw new IllegalArgumentException("Valuta " + currency + " diversa da quella della board ("
                    + boardCurrency + ")");
        }
        String description = optional(row.get(6));
        if (debit != null && credit != null) {
            if (debit.equalsIgnoreCase(credit)) {
                throw new IllegalArgumentException("Conto di addebito e di accredito coincidono");
            }
            return Optional.of(new ImportRow.TransferRow(row.line(), date, debit, credit, amount, description));
        }
        if (debit == null && credit == null) {
            throw new IllegalArgumentException("Manca sia il conto di addebito sia quello di accredito");
        }
        String category = required(row, 3, "category");
        return Optional.of(new ImportRow.EntryRow(row.line(), date, debit != null ? debit : credit, category,
                debit != null ? CategoryType.EXPENSE : CategoryType.INCOME, amount, description, List.of(), null));
    }
}
