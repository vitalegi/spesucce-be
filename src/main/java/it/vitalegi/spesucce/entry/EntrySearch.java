package it.vitalegi.spesucce.entry;

import java.time.LocalDate;
import java.util.List;

/**
 * Criteri di ricerca gia' validati. {@code searchPattern} e' il pattern ILIKE con i caratteri speciali escapati;
 * {@code orderBy} proviene solo da {@link EntrySort}.
 */
public record EntrySearch(
        long boardId,
        String searchPattern,
        Long accountId,
        Long categoryId,
        LocalDate from,
        LocalDate to,
        List<Long> tagIds,
        String orderBy,
        int limit,
        int offset) {
}
