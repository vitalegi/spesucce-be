package it.vitalegi.spesucce.csv;

/** Riga del file (1 = prima riga) con il motivo dell'errore o dello scarto. */
public record LineMessage(int line, String message) {
}
