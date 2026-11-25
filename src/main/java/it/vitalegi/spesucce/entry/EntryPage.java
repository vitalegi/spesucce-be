package it.vitalegi.spesucce.entry;

import java.util.List;

public record EntryPage(List<Entry> items, long total, int page, int size) {
}
