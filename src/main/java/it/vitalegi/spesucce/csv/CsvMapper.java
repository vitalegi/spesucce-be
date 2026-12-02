package it.vitalegi.spesucce.csv;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * Query semplici in annotazione; quelle complesse (SQL dinamico, CTE, frammenti) in
 * {@code src/main/resources/it/vitalegi/spesucce/csv/CsvMapper.xml}.
 */
@Mapper
public interface CsvMapper {

    List<EntryExportRow> exportEntries(@Param("boardId") long boardId);

    @Select("""
            SELECT t.transfer_date AS date, fa.name AS from_account, ta.name AS to_account, t.amount, t.description
            FROM transfer t
            JOIN account fa ON fa.id = t.from_account_id
            JOIN account ta ON ta.id = t.to_account_id
            WHERE t.board_id = #{boardId}
            ORDER BY t.transfer_date, t.id
            """)
    List<TransferExportRow> exportTransfers(@Param("boardId") long boardId);
}
