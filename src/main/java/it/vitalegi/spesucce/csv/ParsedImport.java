package it.vitalegi.spesucce.csv;

import java.util.List;

/** Righe da importare ed errori bloccanti. */
public record ParsedImport(List<ImportRow> rows, List<LineMessage> errors) {
}
