package it.vitalegi.spesucce.goal;

import lombok.Data;

import java.math.BigDecimal;

/**
 * Situazione di un account rispetto agli obiettivi. {@code spent} = uscite coperte da un obiettivo + trasferimenti in
 * uscita - trasferimenti in entrata (modello B); {@code expected} = quota attesa delle uscite coperte;
 * {@code difference} = spent - expected: positivo, gli altri devono all'account; negativo, l'account deve agli altri.
 */
@Data
public class AccountGoalStatus {
    private Long accountId;
    private BigDecimal spent;
    private BigDecimal expected;
    private BigDecimal difference;
}
