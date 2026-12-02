package it.vitalegi.spesucce.stats;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * Query semplici in annotazione; quelle complesse (SQL dinamico, CTE, frammenti) in
 * {@code src/main/resources/it/vitalegi/spesucce/stats/StatsMapper.xml}.
 */
@Mapper
public interface StatsMapper {

    List<AccountBalance> balances(@Param("boardId") long boardId, @Param("date") LocalDate date);

    List<CategoryTotal> totalsByCategory(@Param("boardId") long boardId, @Param("from") LocalDate from,
                                         @Param("to") LocalDate to);

    List<AccountTotal> totalsByAccount(@Param("boardId") long boardId, @Param("from") LocalDate from,
                                       @Param("to") LocalDate to);

    List<TrendPoint> trend(@Param("boardId") long boardId, @Param("from") LocalDate from, @Param("to") LocalDate to,
                           @Param("unit") String unit);

    List<TrendPoint> trendByCategory(@Param("boardId") long boardId, @Param("from") LocalDate from,
                                     @Param("to") LocalDate to, @Param("unit") String unit);

    List<TrendPoint> trendByAccount(@Param("boardId") long boardId, @Param("from") LocalDate from,
                                    @Param("to") LocalDate to, @Param("unit") String unit);

    List<AccountBalance> balanceTrend(@Param("boardId") long boardId, @Param("from") LocalDate from,
                                      @Param("to") LocalDate to, @Param("unit") String unit);
}
