package it.vitalegi.spesucce.cashflow;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * Query semplici in annotazione; quelle complesse (SQL dinamico, CTE, frammenti) in
 * {@code src/main/resources/it/vitalegi/spesucce/cashflow/CashflowMapper.xml}.
 */
@Mapper
public interface CashflowMapper {

    List<CashflowPoint> monthly(@Param("boardId") long boardId, @Param("from") LocalDate from,
                                @Param("to") LocalDate to);

    List<CashflowPoint> monthlyByCategory(@Param("boardId") long boardId, @Param("from") LocalDate from,
                                          @Param("to") LocalDate to);
}
