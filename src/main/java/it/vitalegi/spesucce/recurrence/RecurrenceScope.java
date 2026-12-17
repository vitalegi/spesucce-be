package it.vitalegi.spesucce.recurrence;

import jakarta.ws.rs.BadRequestException;

import java.time.LocalDate;

/** Ambito di una modifica o cancellazione: tutta la serie, oppure l'occorrenza indicata e le successive. */
public enum RecurrenceScope {
    ALL, FUTURE;

    /**
     * Vero se la serie che parte da {@code startDate} va divisa all'occorrenza {@code from}: solo con {@code FUTURE} e
     * un'occorrenza successiva all'inizio (dall'inizio equivale ad {@code ALL}).
     */
    public static boolean splits(RecurrenceScope scope, LocalDate startDate, LocalDate from) {
        if (scope == null || scope == ALL) {
            return false;
        }
        if (from == null) {
            throw new BadRequestException("Data dell'occorrenza obbligatoria (from)");
        }
        return from.isAfter(startDate);
    }
}
