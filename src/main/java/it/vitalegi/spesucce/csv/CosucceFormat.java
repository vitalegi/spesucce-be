package it.vitalegi.spesucce.csv;

import it.vitalegi.spesucce.category.CategoryType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Import da cosucce, in uno dei due formati dell'app:
 * <ul>
 *   <li>TSV incollato (formato di import di cosucce): {@code gg/mm/aaaa, importo all'italiana con €, categoria,
 *   descrizione, username};</li>
 *   <li>export di cosucce separato da ";": {@code aaaa/mm/gg;username;categoria;descrizione;importo;id} (la
 *   descrizione non e' tra virgolette: eventuali ";" in piu' le appartengono).</li>
 * </ul>
 * Lo username diventa l'account (persona), la categoria una categoria di uscita. Gli importi negativi o nulli non
 * vengono importati ma segnalati: vanno analizzati a mano (attesi come trasferimenti).
 */
public final class CosucceFormat extends ImportFormat {

    public static final CosucceFormat INSTANCE = new CosucceFormat();

    private boolean tsv;

    private CosucceFormat() {
    }

    @Override
    public ParsedImport parse(String text, String boardCurrency) {
        return new CosucceFormat().doParse(text, boardCurrency);
    }

    private ParsedImport doParse(String text, String boardCurrency) {
        String firstLine = text == null ? "" : text.strip().lines().findFirst().orElse("");
        tsv = firstLine.contains("\t");
        return super.parse(text, boardCurrency);
    }

    @Override
    char separator(String text) {
        return tsv ? '\t' : ';';
    }

    @Override
    Optional<ImportRow> read(CsvParser.Row row, String boardCurrency) {
        return Optional.of(tsv ? readTsv(row) : readExport(row));
    }

    private ImportRow readTsv(CsvParser.Row row) {
        requireColumns(row, 5);
        BigDecimal amount = expense(Amounts.parse(required(row, 1, "importo")));
        return new ImportRow.EntryRow(row.line(), Dates.parse(required(row, 0, "data"), List.of(Dates.ITALIAN)),
                required(row, 4, "username"), required(row, 2, "categoria"), CategoryType.EXPENSE, amount,
                optional(row.get(3)), List.of(), null);
    }

    private ImportRow readExport(CsvParser.Row row) {
        requireColumns(row, 6);
        List<String> fields = row.fields();
        int amountIndex = fields.size() - 2;
        String description = String.join(";", fields.subList(3, amountIndex));
        BigDecimal amount = expense(Amounts.parse(required(row, amountIndex, "importo")));
        return new ImportRow.EntryRow(row.line(), Dates.parse(required(row, 0, "data"), List.of(Dates.SLASHED)),
                required(row, 1, "username"), required(row, 2, "categoria"), CategoryType.EXPENSE, amount,
                optional(description), List.of(), null);
    }

    private static BigDecimal expense(BigDecimal amount) {
        if (amount.signum() <= 0) {
            throw new Skip("Importo negativo o nullo (" + Amounts.format(amount) + "): da gestire a mano, "
                    + "probabilmente come trasferimento");
        }
        return amount;
    }
}
