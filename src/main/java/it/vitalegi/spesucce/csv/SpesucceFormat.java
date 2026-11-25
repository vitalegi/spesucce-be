package it.vitalegi.spesucce.csv;

import it.vitalegi.spesucce.category.CategoryType;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Formati di export/import di Spesucce, separati da ";" con intestazione:
 * entry {@code date;account;category;type;amount;description;tags;cashflowMonths} (tag separati da "|"),
 * trasferimenti {@code date;fromAccount;toAccount;amount;description}. Date ISO, importi con il punto.
 */
public final class SpesucceFormat {

    public static final char SEPARATOR = ';';
    public static final String TAG_SEPARATOR = "|";
    public static final List<String> ENTRY_HEADER =
            List.of("date", "account", "category", "type", "amount", "description", "tags", "cashflowMonths");
    public static final List<String> TRANSFER_HEADER =
            List.of("date", "fromAccount", "toAccount", "amount", "description");

    private SpesucceFormat() {
    }

    public static final ImportFormat ENTRIES = new ImportFormat() {
        @Override
        char separator(String text) {
            return SEPARATOR;
        }

        @Override
        Optional<ImportRow> read(CsvParser.Row row, String boardCurrency) {
            requireColumns(row, 5);
            CategoryType type;
            try {
                type = CategoryType.valueOf(required(row, 3, "type").toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Tipo non valido (INCOME o EXPENSE): " + row.get(3));
            }
            List<String> tags = Arrays.stream(row.get(6).split("\\|")).map(String::trim).filter(t -> !t.isEmpty())
                    .distinct().toList();
            Integer months = null;
            if (!row.get(7).isEmpty()) {
                try {
                    months = Integer.valueOf(row.get(7));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("cashflowMonths non valido: " + row.get(7));
                }
                if (months < 2 || months > 120) {
                    throw new IllegalArgumentException("cashflowMonths deve essere tra 2 e 120");
                }
            }
            return Optional.of(new ImportRow.EntryRow(row.line(),
                    Dates.parse(required(row, 0, "date"), List.of(Dates.ISO)),
                    required(row, 1, "account"), required(row, 2, "category"), type,
                    positive(Amounts.parse(required(row, 4, "amount"))), optional(row.get(5)), tags, months));
        }
    };

    public static final ImportFormat TRANSFERS = new ImportFormat() {
        @Override
        char separator(String text) {
            return SEPARATOR;
        }

        @Override
        Optional<ImportRow> read(CsvParser.Row row, String boardCurrency) {
            requireColumns(row, 4);
            String from = required(row, 1, "fromAccount");
            String to = required(row, 2, "toAccount");
            if (from.equalsIgnoreCase(to)) {
                throw new IllegalArgumentException("Origine e destinazione coincidono");
            }
            return Optional.of(new ImportRow.TransferRow(row.line(),
                    Dates.parse(required(row, 0, "date"), List.of(Dates.ISO)), from, to,
                    positive(Amounts.parse(required(row, 3, "amount"))), optional(row.get(4))));
        }
    };
}
