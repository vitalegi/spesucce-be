package it.vitalegi.spesucce.transfer;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Query semplici in annotazione; quelle complesse (SQL dinamico, CTE, frammenti) in
 * {@code src/main/resources/it/vitalegi/spesucce/transfer/TransferMapper.xml}.
 */
@Mapper
public interface TransferMapper {

    List<Transfer> search(@Param("boardId") long boardId, @Param("accountId") Long accountId,
                          @Param("from") LocalDate from, @Param("to") LocalDate to,
                          @Param("limit") int limit, @Param("offset") int offset);

    long count(@Param("boardId") long boardId, @Param("accountId") Long accountId,
               @Param("from") LocalDate from, @Param("to") LocalDate to);

    Transfer find(@Param("boardId") long boardId, @Param("transferId") long transferId);

    @Select("""
            INSERT INTO transfer (board_id, transfer_date, from_account_id, to_account_id, amount, description,
                                  created_by, updated_by)
            VALUES (#{boardId}, #{date}, #{fromAccountId}, #{toAccountId}, #{amount}, #{description},
                    #{userId}, #{userId})
            RETURNING id
            """)
    long insert(@Param("boardId") long boardId, @Param("date") LocalDate date,
                @Param("fromAccountId") long fromAccountId, @Param("toAccountId") long toAccountId,
                @Param("amount") BigDecimal amount, @Param("description") String description,
                @Param("userId") long userId);

    @Update("""
            UPDATE transfer SET transfer_date = #{date}, from_account_id = #{fromAccountId},
              to_account_id = #{toAccountId}, amount = #{amount}, description = #{description},
              updated_by = #{userId}, updated_at = now()
            WHERE board_id = #{boardId} AND id = #{transferId}
            """)
    int update(@Param("boardId") long boardId, @Param("transferId") long transferId, @Param("date") LocalDate date,
               @Param("fromAccountId") long fromAccountId, @Param("toAccountId") long toAccountId,
               @Param("amount") BigDecimal amount, @Param("description") String description,
               @Param("userId") long userId);

    @Delete("""
            DELETE FROM transfer WHERE board_id = #{boardId} AND id = #{transferId}
            """)
    int delete(@Param("boardId") long boardId, @Param("transferId") long transferId);

    @Select("""
            SELECT EXISTS (SELECT 1 FROM transfer WHERE from_account_id = #{accountId} OR to_account_id = #{accountId})
            """)
    boolean existsForAccount(@Param("accountId") long accountId);
}
