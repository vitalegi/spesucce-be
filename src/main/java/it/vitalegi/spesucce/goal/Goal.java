package it.vitalegi.spesucce.goal;

import lombok.Data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Obiettivo di ripartizione delle uscite. {@code categoryId} null = globale; {@code validFrom}/{@code validTo} null =
 * default (vale sempre). Le quote coprono tutti gli account della board: quelli senza quota valgono 0%.
 */
@Data
public class Goal {
    private Long id;
    private Long boardId;
    private Long categoryId;
    private LocalDate validFrom;
    private LocalDate validTo;
    private List<GoalShare> shares = new ArrayList<>();
}
