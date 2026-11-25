package it.vitalegi.spesucce.stats;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.SelectProvider;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface StatsMapper {

    @SelectProvider(type = StatsSql.class, method = "balances")
    List<AccountBalance> balances(@Param("boardId") long boardId, @Param("date") LocalDate date);

    @SelectProvider(type = StatsSql.class, method = "totalsByCategory")
    List<CategoryTotal> totalsByCategory(@Param("boardId") long boardId, @Param("from") LocalDate from,
                                         @Param("to") LocalDate to);

    @SelectProvider(type = StatsSql.class, method = "totalsByAccount")
    List<AccountTotal> totalsByAccount(@Param("boardId") long boardId, @Param("from") LocalDate from,
                                       @Param("to") LocalDate to);

    @SelectProvider(type = StatsSql.class, method = "trend")
    List<TrendPoint> trend(@Param("boardId") long boardId, @Param("from") LocalDate from, @Param("to") LocalDate to,
                           @Param("unit") String unit);

    @SelectProvider(type = StatsSql.class, method = "trendByCategory")
    List<TrendPoint> trendByCategory(@Param("boardId") long boardId, @Param("from") LocalDate from,
                                     @Param("to") LocalDate to, @Param("unit") String unit);

    @SelectProvider(type = StatsSql.class, method = "trendByAccount")
    List<TrendPoint> trendByAccount(@Param("boardId") long boardId, @Param("from") LocalDate from,
                                    @Param("to") LocalDate to, @Param("unit") String unit);

    @SelectProvider(type = StatsSql.class, method = "balanceTrend")
    List<AccountBalance> balanceTrend(@Param("boardId") long boardId, @Param("from") LocalDate from,
                                      @Param("to") LocalDate to, @Param("unit") String unit);
}
