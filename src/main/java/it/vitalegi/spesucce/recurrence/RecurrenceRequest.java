package it.vitalegi.spesucce.recurrence;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RecurrenceRequest(
        @NotNull Frequency frequency,
        @NotNull LocalDate startDate,
        LocalDate endDate,
        @NotNull Long accountId,
        @NotNull Long categoryId,
        @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 13, fraction = 6) BigDecimal amount,
        @Size(max = 500) String description,
        List<Long> tagIds) {

    @AssertTrue(message = "endDate precedente a startDate")
    public boolean isRangeOrdered() {
        return startDate == null || endDate == null || !endDate.isBefore(startDate);
    }

    public List<Long> tagIdsOrEmpty() {
        return tagIds == null ? List.of() : tagIds.stream().distinct().toList();
    }

    public String trimmedDescription() {
        return description == null || description.isBlank() ? null : description.trim();
    }
}
