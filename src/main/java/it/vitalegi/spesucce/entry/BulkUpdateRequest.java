package it.vitalegi.spesucce.entry;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Collections;
import java.util.List;

/**
 * Modifica in blocco di piu' entry: account, categoria, tag da aggiungere e da togliere, descrizione. Almeno una
 * modifica va indicata. {@code description} null = invariata, stringa vuota = nessuna descrizione.
 */
public record BulkUpdateRequest(
        @NotEmpty @Size(max = 500) List<Long> entryIds,
        Long accountId,
        Long categoryId,
        List<Long> addTagIds,
        List<Long> removeTagIds,
        @Size(max = 500) String description) {

    public List<Long> addTagIdsOrEmpty() {
        return addTagIds == null ? List.of() : addTagIds.stream().distinct().toList();
    }

    public List<Long> removeTagIdsOrEmpty() {
        return removeTagIds == null ? List.of() : removeTagIds.stream().distinct().toList();
    }

    public boolean changesDescription() {
        return description != null;
    }

    /** Descrizione da salvare: null se vuota. */
    public String trimmedDescription() {
        return description == null || description.isBlank() ? null : description.trim();
    }

    @AssertTrue(message = "indicare almeno una modifica (account, categoria, tag o descrizione)")
    public boolean isSomethingToChange() {
        return accountId != null || categoryId != null || !addTagIdsOrEmpty().isEmpty()
                || !removeTagIdsOrEmpty().isEmpty() || changesDescription();
    }

    @AssertTrue(message = "lo stesso tag non puo' essere sia aggiunto sia tolto")
    public boolean isTagsDisjoint() {
        return Collections.disjoint(addTagIdsOrEmpty(), removeTagIdsOrEmpty());
    }
}
