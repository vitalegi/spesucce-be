package it.vitalegi.spesucce.goal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Date entrambe assenti (default) o entrambe presenti con validFrom &lt;= validTo, estremi inclusi. */
public record GoalRequest(
        Long categoryId,
        LocalDate validFrom,
        LocalDate validTo,
        @NotEmpty List<@Valid @NotNull Share> shares) {

    public record Share(
            @NotNull Long accountId,
            @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 6) BigDecimal percentage) {
    }

    @AssertTrue(message = "indicare entrambe le date o nessuna")
    public boolean isRangeComplete() {
        return (validFrom == null) == (validTo == null);
    }

    @AssertTrue(message = "validFrom successiva a validTo")
    public boolean isRangeOrdered() {
        return validFrom == null || validTo == null || !validFrom.isAfter(validTo);
    }

    public boolean isDefault() {
        return validFrom == null;
    }
}
