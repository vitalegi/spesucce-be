package it.vitalegi.spesucce.csv;

import it.vitalegi.spesucce.category.CategoryType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Import dal CSV di budget-buddy: {@code date;debit account;credit account;category;amount;currency;description}.
 * Solo conto di addebito = uscita, solo conto di accredito = entrata, entrambi = trasferimento (senza categoria).
 * La valuta, se indicata, deve essere quella della board. Date ISO, gg/mm/aaaa o aaaa/mm/gg.
 */
public final class BudgetBuddyFormat extends ImportFormat {

    public static final BudgetBuddyFormat INSTANCE = new BudgetBuddyFormat();

    private BudgetBuddyFormat() {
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
