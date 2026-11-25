package it.vitalegi.spesucce.stats;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.time.DayOfWeek;

/** Granularita' dei periodi: il valore {@code unit} e' l'unita' di date_trunc di PostgreSQL. */
public enum Granularity {
    DAY("day", ChronoUnit.DAYS),
    WEEK("week", ChronoUnit.WEEKS),
    MONTH("month", ChronoUnit.MONTHS),
    YEAR("year", ChronoUnit.YEARS);

    private final String unit;
    private final ChronoUnit chronoUnit;

    Granularity(String unit, ChronoUnit chronoUnit) {
        this.unit = unit;
        this.chronoUnit = chronoUnit;
    }

    public String unit() {
        return unit;
    }

    /** Numero di periodi tra due date, estremi inclusi. */
    public long periods(LocalDate from, LocalDate to) {
        return chronoUnit.between(truncate(from), truncate(to)) + 1;
    }

    LocalDate truncate(LocalDate date) {
        return switch (this) {
            case DAY -> date;
            case WEEK -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MONTH -> date.withDayOfMonth(1);
            case YEAR -> date.withDayOfYear(1);
        };
    }
}
