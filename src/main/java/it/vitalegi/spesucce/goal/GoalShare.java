package it.vitalegi.spesucce.goal;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class GoalShare {
    private Long goalId;
    private Long accountId;
    private BigDecimal percentage;
}
