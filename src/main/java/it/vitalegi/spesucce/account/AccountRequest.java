package it.vitalegi.spesucce.account;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AccountRequest(
        @NotBlank @Size(max = 100) String name,
        @Digits(integer = 13, fraction = 6) BigDecimal initialBalance) {

    public BigDecimal initialBalanceOrZero() {
        return initialBalance == null ? BigDecimal.ZERO : initialBalance;
    }
}
