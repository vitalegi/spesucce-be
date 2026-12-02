package it.vitalegi.spesucce.account;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class Account {
    private Long id;
    private Long boardId;
    private String name;
    private BigDecimal initialBalance;
    /** Data di chiusura: null = account aperto. Un account chiuso non si usa in operazioni nuove. */
    private LocalDate closedAt;
}
