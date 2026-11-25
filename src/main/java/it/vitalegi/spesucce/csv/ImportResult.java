package it.vitalegi.spesucce.csv;

import java.util.List;

public record ImportResult(int entries, int transfers, int createdAccounts, int createdCategories, int createdTags,
                           List<LineMessage> skipped) {
}
