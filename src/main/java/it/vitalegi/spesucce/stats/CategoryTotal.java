package it.vitalegi.spesucce.stats;

import it.vitalegi.spesucce.category.CategoryType;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CategoryTotal {
    private Long categoryId;
    private CategoryType categoryType;
    private BigDecimal total;
}
