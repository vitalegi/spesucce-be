package it.vitalegi.spesucce.account;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class Account {
    private Long id;
    private Long boardId;
    private String name;
    private BigDecimal initialBalance;
}
