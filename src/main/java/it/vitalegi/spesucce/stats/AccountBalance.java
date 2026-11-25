package it.vitalegi.spesucce.stats;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Saldo di un account a una data. */
@Data
public class AccountBalance {
    private LocalDate date;
    private Long accountId;
    private BigDecimal balance;
}
