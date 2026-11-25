package it.vitalegi.spesucce.entry;

import jakarta.ws.rs.BadRequestException;

import java.util.Locale;

/** Ordinamenti ammessi: solo questi frammenti SQL possono finire nella clausola ORDER BY. */
public enum EntrySort {
    DATE("e.entry_date %1$s, e.id %1$s"),
    AMOUNT("e.amount %1$s, e.entry_date DESC, e.id DESC"),
    DESCRIPTION("lower(e.description) %1$s NULLS LAST, e.entry_date DESC, e.id DESC"),
    TAG("(SELECT min(lower(t.name)) FROM entry_tag et JOIN tag t ON t.id = et.tag_id WHERE et.entry_id = e.id) "
            + "%1$s NULLS LAST, e.entry_date DESC, e.id DESC");

    private final String template;

    EntrySort(String template) {
        this.template = template;
    }

    public static String orderBy(String sort, String dir) {
        EntrySort entrySort = parse(sort);
        String direction = dir == null ? (entrySort == DATE ? "DESC" : "ASC") : dir.toUpperCase(Locale.ROOT);
        if (!direction.equals("ASC") && !direction.equals("DESC")) {
            throw new BadRequestException("Direzione di ordinamento non valida: " + dir);
        }
        return entrySort.template.formatted(direction);
    }

    private static EntrySort parse(String sort) {
        if (sort == null || sort.isBlank()) {
            return DATE;
        }
        try {
            return EntrySort.valueOf(sort.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Ordinamento non valido: " + sort);
        }
    }
}
