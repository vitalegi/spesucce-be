package it.vitalegi.spesucce.csv;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class TransferExportRow {
    private LocalDate date;
    private String fromAccount;
    private String toAccount;
    private BigDecimal amount;
    private String description;
}
