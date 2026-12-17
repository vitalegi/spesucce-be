package it.vitalegi.spesucce.transfer;

import it.vitalegi.spesucce.recurrence.Frequency;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public record TransferRecurrenceRequest(
        @NotNull Frequency frequency,
        @NotNull LocalDate startDate,
        LocalDate endDate,
        @NotNull Long fromAccountId,
        @NotNull Long toAccountId,
        @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 13, fraction = 6) BigDecimal amount,
        @Size(max = 500) String description) {

    @AssertTrue(message = "endDate precedente a startDate")
    public boolean isRangeOrdered() {
        return startDate == null || endDate == null || !endDate.isBefore(startDate);
    }

    @AssertTrue(message = "origine e destinazione devono essere account diversi")
    public boolean isDifferentAccounts() {
        return fromAccountId == null || !Objects.equals(fromAccountId, toAccountId);
    }

    public String trimmedDescription() {
        return description == null || description.isBlank() ? null : description.trim();
    }
}
