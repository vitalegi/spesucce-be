package it.vitalegi.spesucce.entry;

import it.vitalegi.spesucce.category.CategoryType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class Entry {
    private Long id;
    private Long boardId;
    private LocalDate date;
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
