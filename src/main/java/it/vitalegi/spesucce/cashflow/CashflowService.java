package it.vitalegi.spesucce.cashflow;

import it.vitalegi.spesucce.board.BoardAccess;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@RequestScoped
public class CashflowService {

    static final long MAX_MONTHS = 240;

    @Inject
    CashflowMapper mapper;

    @Inject
    BoardAccess access;

    public List<CashflowPoint> monthly(long boardId, LocalDate from, LocalDate to, CashflowGroupBy groupBy) {
        access.requireMember(boardId);
        if (from == null || to == null) {
            throw new BadRequestException("Intervallo obbligatorio (from, to)");
        }
        if (from.isAfter(to) || ChronoUnit.MONTHS.between(from.withDayOfMonth(1), to) >= MAX_MONTHS) {
            throw new BadRequestException("Intervallo non valido");
        }
        return groupBy == CashflowGroupBy.CATEGORY
                ? mapper.monthlyByCategory(boardId, from, to)
                : mapper.monthly(boardId, from, to);
    }
}
