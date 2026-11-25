package it.vitalegi.spesucce.cashflow;

import it.vitalegi.spesucce.category.CategoryType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Entrate e uscite di un mese nella vista cashflow (categoria valorizzata solo con groupBy=CATEGORY). */
@Data
public class CashflowPoint {
    private LocalDate month;
    private Long categoryId;
    private CategoryType categoryType;
    private BigDecimal income;
    private BigDecimal expense;
    private BigDecimal net;
}
