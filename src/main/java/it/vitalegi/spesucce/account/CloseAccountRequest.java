package it.vitalegi.spesucce.account;

import java.time.LocalDate;

/** Chiusura di un account: senza data si chiude oggi. */
public record CloseAccountRequest(LocalDate closedAt) {
}
