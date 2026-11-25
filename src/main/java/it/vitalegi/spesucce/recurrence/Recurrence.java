package it.vitalegi.spesucce.recurrence;

import it.vitalegi.spesucce.category.CategoryType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/** Serie ricorrente di entry: le occorrenze cadono ogni settimana o ogni mese a partire da {@code startDate}. */
@Data
public class Recurrence {
    private Long id;
    private Long boardId;
    private Frequency frequency;
    private LocalDate startDate;
    private LocalDate endDate;
    private Long accountId;
    private Long categoryId;
    private CategoryType categoryType;
    private BigDecimal amount;
    private String description;
    private List<Long> tagIds = new ArrayList<>();
    private String createdBy;
    private OffsetDateTime createdAt;
    private String updatedBy;
    private OffsetDateTime updatedAt;
}
