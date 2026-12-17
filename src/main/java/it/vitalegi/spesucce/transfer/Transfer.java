package it.vitalegi.spesucce.transfer;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Trasferimento tra due account della stessa board: nessuna categoria (modello B: conta nelle uscite nette). Le
 * occorrenze dei trasferimenti ricorrenti hanno {@code id} null e {@code recurrenceId} valorizzato.
 */
@Data
public class Transfer {
    private Long id;
    private Long recurrenceId;
    private Long boardId;
    private LocalDate date;
    private Long fromAccountId;
    private Long toAccountId;
    private BigDecimal amount;
    private String description;
    private String createdBy;
    private OffsetDateTime createdAt;
    private String updatedBy;
    private OffsetDateTime updatedAt;
}
