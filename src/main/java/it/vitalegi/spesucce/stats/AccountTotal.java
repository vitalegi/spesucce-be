package it.vitalegi.spesucce.stats;

import lombok.Data;

import java.math.BigDecimal;

/**
 * Movimenti di un account in un periodo. {@code netExpense} = uscite + trasferimenti in uscita - trasferimenti in
 * entrata (modello B: chi trasferisce ad altri si avvicina al proprio obiettivo di spesa).
 */
@Data
public class AccountTotal {
    private Long accountId;
    private BigDecimal income;
    private BigDecimal expense;
    private BigDecimal transfersIn;
    private BigDecimal transfersOut;
    private BigDecimal netExpense;
}
