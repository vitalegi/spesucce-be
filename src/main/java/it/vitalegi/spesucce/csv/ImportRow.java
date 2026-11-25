package it.vitalegi.spesucce.csv;

import it.vitalegi.spesucce.category.CategoryType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Riga gia' interpretata di un file da importare: i riferimenti sono per nome (creati se mancano). */
public sealed interface ImportRow {

    int line();

    record EntryRow(int line, LocalDate date, String account, String category, CategoryType type, BigDecimal amount,
                    String description, List<String> tags, Integer cashflowMonths) implements ImportRow {
    }

    record TransferRow(int line, LocalDate date, String fromAccount, String toAccount, BigDecimal amount,
                       String description) implements ImportRow {
    }
}
