package it.vitalegi.spesucce.stats;

import it.vitalegi.spesucce.category.CategoryType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Punto dell'andamento. Con raggruppamento NONE: entrate/uscite della board; CATEGORY: categoryId e il totale in
 * income o expense secondo il tipo; ACCOUNT: accountId con entrate, uscite, trasferimenti e uscite nette.
 */
@Data
public class TrendPoint {
    private LocalDate periodStart;
    private Long categoryId;
    private CategoryType categoryType;
    private Long accountId;
    private BigDecimal income;
    private BigDecimal expense;
    private BigDecimal transfersIn;
    private BigDecimal transfersOut;
    private BigDecimal netExpense;
}
