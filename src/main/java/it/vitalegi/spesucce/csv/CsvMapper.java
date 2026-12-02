package it.vitalegi.spesucce.csv;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CsvMapper {

    /** Solo entry reali: le occorrenze delle ricorrenze non si esportano. */
    @Select("""
            SELECT e.entry_date AS date, a.name AS account, c.name AS category, c.type, e.amount, e.description,
                   (SELECT string_agg(t.name, '|' ORDER BY lower(t.name))
                    FROM entry_tag et JOIN tag t ON t.id = et.tag_id WHERE et.entry_id = e.id) AS tags,
                   e.cashflow_months
            FROM entry e
            JOIN account a ON a.id = e.account_id
            JOIN category c ON c.id = e.category_id
            WHERE e.board_id = #{boardId}
            ORDER BY e.entry_date, e.id
            """)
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
