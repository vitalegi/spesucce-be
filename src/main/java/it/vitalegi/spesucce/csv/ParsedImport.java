package it.vitalegi.spesucce.csv;

import java.util.List;

/** Righe da importare, righe scartate (non sono errori: vengono solo segnalate) ed errori bloccanti. */
public record ParsedImport(List<ImportRow> rows, List<LineMessage> skipped, List<LineMessage> errors) {
}
