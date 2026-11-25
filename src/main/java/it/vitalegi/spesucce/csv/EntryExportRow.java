package it.vitalegi.spesucce.csv;

import it.vitalegi.spesucce.category.CategoryType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class EntryExportRow {
    private LocalDate date;
    private String account;
    private String category;
    private CategoryType type;
    private BigDecimal amount;
    private String description;
    private String tags;
    private Integer cashflowMonths;
}
