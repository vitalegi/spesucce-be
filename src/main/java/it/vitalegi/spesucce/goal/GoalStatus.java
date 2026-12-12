package it.vitalegi.spesucce.goal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Stato degli obiettivi nel periodo ({@code accounts}) e cumulato su tutta la storia della board, indipendente dal
 * periodo ({@code cumulative}: entry e trasferimenti anche futuri, occorrenze delle ricorrenze fino a oggi). {@code uncoveredExpense}: uscite del periodo senza alcun obiettivo applicabile.
 */
public record GoalStatus(LocalDate from, LocalDate to, BigDecimal uncoveredExpense,
                         List<AccountGoalStatus> accounts, List<AccountGoalStatus> cumulative) {
}
