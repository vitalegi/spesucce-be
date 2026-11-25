package it.vitalegi.spesucce.csv;

import java.util.ArrayList;
import java.util.List;

/**
 * Lettura e scrittura di testo delimitato (RFC 4180 con separatore a scelta): campi tra virgolette con separatori,
 * virgolette raddoppiate e a capo. Le righe vuote vengono saltate; {@code line} e' il numero della riga di inizio.
 */
public final class CsvParser {

    public record Row(int line, List<String> fields) {
        public String get(int index) {
            return index < fields.size() ? fields.get(index).trim() : "";
        }
    }

    private CsvParser() {
    }

    public static List<Row> parse(String text, char separator) {
        List<Row> rows = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        int line = 1;
        int rowStart = 1;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    if (c == '\n') {
                        line++;
                    }
                    field.append(c);
                }
            } else if (c == '"' && field.isEmpty()) {
                quoted = true;
            } else if (c == separator) {
                fields.add(field.toString());
                field.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                fields.add(field.toString());
                field.setLength(0);
                addRow(rows, rowStart, fields);
                fields = new ArrayList<>();
                line++;
                rowStart = line;
            } else {
                field.append(c);
            }
        }
        if (quoted) {
            throw new IllegalArgumentException("Virgolette non chiuse alla riga " + rowStart);
        }
        fields.add(field.toString());
        addRow(rows, rowStart, fields);
        return rows;
    }

    private static void addRow(List<Row> rows, int line, List<String> fields) {
        if (fields.stream().anyMatch(f -> !f.isBlank())) {
            rows.add(new Row(line, List.copyOf(fields)));
        }
    }

    public static String format(List<String> fields, char separator) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                sb.append(separator);
            }
            String value = fields.get(i) == null ? "" : fields.get(i);
            if (value.indexOf(separator) >= 0 || value.contains("\"") || value.contains("\n")
                    || value.contains("\r")) {
                sb.append('"').append(value.replace("\"", "\"\"")).append('"');
            } else {
                sb.append(value);
            }
        }
        return sb.toString();
    }
}
