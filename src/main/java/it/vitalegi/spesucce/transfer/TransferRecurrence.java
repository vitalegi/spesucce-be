package it.vitalegi.spesucce.transfer;

import it.vitalegi.spesucce.recurrence.Frequency;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/** Serie ricorrente di trasferimenti: le occorrenze cadono ogni settimana o ogni mese a partire da {@code startDate}. */
@Data
public class TransferRecurrence {
    private Long id;
    private Long boardId;
    private Frequency frequency;
    private LocalDate startDate;
    private LocalDate endDate;
    private Long fromAccountId;
    private Long toAccountId;
    private BigDecimal amount;
    private String description;
    private String createdBy;
    private OffsetDateTime createdAt;
    private String updatedBy;
    private OffsetDateTime updatedAt;
}
