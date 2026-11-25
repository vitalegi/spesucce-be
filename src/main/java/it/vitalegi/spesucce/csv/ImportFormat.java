package it.vitalegi.spesucce.csv;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Formato di un file importabile: trasforma ogni riga in una {@link ImportRow}, raccogliendo errori e scarti. */
public abstract class ImportFormat {

    /** Riga da scartare senza bloccare l'import (es. importi negativi di cosucce). */
    static class Skip extends RuntimeException {
        Skip(String message) {
            super(message);
        }
    }

    static final int MAX_ROWS = 20_000;
    static final int MAX_ERRORS = 100;

    public ParsedImport parse(String text, String boardCurrency) {
        List<ImportRow> rows = new ArrayList<>();
        List<LineMessage> skipped = new ArrayList<>();
        List<LineMessage> errors = new ArrayList<>();
        List<CsvParser.Row> csv;
        try {
            csv = CsvParser.parse(text == null ? "" : text, separator(text == null ? "" : text));
        } catch (IllegalArgumentException e) {
            return new ParsedImport(rows, skipped, List.of(new LineMessage(0, e.getMessage())));
        }
        if (csv.size() > MAX_ROWS) {
            return new ParsedImport(rows, skipped, List.of(new LineMessage(0, "Troppe righe (max " + MAX_ROWS + ")")));
        }
        for (int i = 0; i < csv.size() && errors.size() < MAX_ERRORS; i++) {
            CsvParser.Row row = csv.get(i);
            if (i == 0 && isHeader(row)) {
                continue;
            }
            try {
                read(row, boardCurrency).ifPresent(rows::add);
            } catch (Skip e) {
                skipped.add(new LineMessage(row.line(), e.getMessage()));
            } catch (IllegalArgumentException e) {
                errors.add(new LineMessage(row.line(), e.getMessage()));
            }
        }
        if (rows.isEmpty() && errors.isEmpty() && skipped.isEmpty()) {
            errors.add(new LineMessage(0, "Nessuna riga da importare"));
        }
        return new ParsedImport(rows, skipped, errors);
    }

    abstract char separator(String text);

    boolean isHeader(CsvParser.Row row) {
        return row.get(0).equalsIgnoreCase("date");
    }

    abstract Optional<ImportRow> read(CsvParser.Row row, String boardCurrency);

    static String required(CsvParser.Row row, int index, String name) {
        String value = row.get(index);
        if (value.isEmpty()) {
            throw new IllegalArgumentException("Campo obbligatorio mancante: " + name);
        }
        return value;
    }

    static String optional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    static void requireColumns(CsvParser.Row row, int count) {
        if (row.fields().size() < count) {
            throw new IllegalArgumentException("Attese " + count + " colonne, trovate " + row.fields().size());
        }
    }

    static java.math.BigDecimal positive(java.math.BigDecimal amount) {
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("L'importo deve essere positivo");
        }
        return amount;
    }
}
