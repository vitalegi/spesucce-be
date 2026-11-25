package it.vitalegi.spesucce.stats;

import it.vitalegi.spesucce.board.BoardAccess;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RequestScoped
public class StatsService {

    static final int MAX_PERIODS = 1000;

    @Inject
    StatsMapper mapper;

    @Inject
    BoardAccess access;

    public List<AccountBalance> balances(long boardId, LocalDate date) {
        access.requireMember(boardId);
        return mapper.balances(boardId, date == null ? LocalDate.now() : date);
    }

    /** Riepilogo del periodo (date opzionali: senza limiti = tutta la storia). */
    public Summary summary(long boardId, LocalDate from, LocalDate to) {
        access.requireMember(boardId);
        requireOrdered(from, to);
        List<CategoryTotal> byCategory = mapper.totalsByCategory(boardId, from, to);
        BigDecimal income = sum(byCategory, "INCOME");
        BigDecimal expense = sum(byCategory, "EXPENSE");
        return new Summary(income, expense, income.subtract(expense), byCategory,
                mapper.totalsByAccount(boardId, from, to));
    }

    public List<TrendPoint> trend(long boardId, LocalDate from, LocalDate to, Granularity granularity, GroupBy groupBy) {
        access.requireMember(boardId);
        Granularity g = validRange(from, to, granularity);
        return switch (groupBy == null ? GroupBy.NONE : groupBy) {
            case NONE -> mapper.trend(boardId, from, to, g.unit());
            case CATEGORY -> mapper.trendByCategory(boardId, from, to, g.unit());
            case ACCOUNT -> mapper.trendByAccount(boardId, from, to, g.unit());
        };
    }

    public List<AccountBalance> balanceTrend(long boardId, LocalDate from, LocalDate to, Granularity granularity) {
        access.requireMember(boardId);
        Granularity g = validRange(from, to, granularity);
        return mapper.balanceTrend(boardId, from, to, g.unit());
    }

    private static Granularity validRange(LocalDate from, LocalDate to, Granularity granularity) {
        if (from == null || to == null) {
            throw new BadRequestException("Intervallo obbligatorio (from, to)");
        }
        requireOrdered(from, to);
        Granularity g = granularity == null ? Granularity.MONTH : granularity;
        if (g.periods(from, to) > MAX_PERIODS) {
            throw new BadRequestException("Troppi periodi: usare una granularita' maggiore");
        }
        return g;
    }

    private static void requireOrdered(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("from successiva a to");
        }
    }

    private static BigDecimal sum(List<CategoryTotal> totals, String type) {
        return totals.stream().filter(t -> t.getCategoryType().name().equals(type))
                .map(CategoryTotal::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
