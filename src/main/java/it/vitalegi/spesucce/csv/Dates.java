package it.vitalegi.spesucce.csv;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Date dei file importati: formato ISO ({@code aaaa-mm-gg}), come nell'export. */
final class Dates {

    private Dates() {
    }

    static LocalDate parse(String value) {
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Data non valida: " + value);
        }
    }
}
