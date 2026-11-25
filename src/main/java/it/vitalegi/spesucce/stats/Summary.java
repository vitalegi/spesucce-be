package it.vitalegi.spesucce.stats;

import java.math.BigDecimal;
import java.util.List;

/** Riepilogo di un periodo: totali della board (solo entry), per categoria (solo entry), per account. */
public record Summary(BigDecimal income, BigDecimal expense, BigDecimal net,
                      List<CategoryTotal> byCategory, List<AccountTotal> byAccount) {
}
