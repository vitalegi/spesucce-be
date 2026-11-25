package it.vitalegi.spesucce.entry;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Importo sempre positivo: entrata o uscita dipende dal tipo della categoria. {@code cashflowMonths} (opzionale, 2-120)
 * spalma l'importo su altrettanti mesi nella sola vista cashflow.
 */
public record EntryRequest(
        @NotNull LocalDate date,
        @NotNull Long accountId,
        @NotNull Long categoryId,
        @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 13, fraction = 6) BigDecimal amount,
        @Size(max = 500) String description,
        List<Long> tagIds,
        @Min(2) @Max(120) Integer cashflowMonths) {

    public List<Long> tagIdsOrEmpty() {
        return tagIds == null ? List.of() : tagIds.stream().distinct().toList();
    }

    public String trimmedDescription() {
        if (description == null || description.isBlank()) {
            return null;
        }
        return description.trim();
    }
}
