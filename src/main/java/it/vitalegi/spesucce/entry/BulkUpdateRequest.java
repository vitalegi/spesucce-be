package it.vitalegi.spesucce.entry;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Cambio di account e/o categoria su piu' entry: almeno uno dei due va indicato. */
public record BulkUpdateRequest(@NotEmpty @Size(max = 500) List<Long> entryIds, Long accountId, Long categoryId) {

    @AssertTrue(message = "indicare accountId o categoryId")
    public boolean isSomethingToChange() {
        return accountId != null || categoryId != null;
    }
}
