package it.vitalegi.spesucce.transfer;

import it.vitalegi.spesucce.recurrence.Frequency;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Query statiche in annotazione; frammenti condivisi in
 * {@code src/main/resources/it/vitalegi/spesucce/transfer/TransferRecurrenceMapper.xml}, che definisce anche
 * {@code occurrences} e {@code allTransfers} usati da trasferimenti, saldi, statistiche per account e obiettivi.
 */
@Mapper
public interface TransferRecurrenceMapper {

    List<TransferRecurrence> findByBoard(@Param("boardId") long boardId);

    TransferRecurrence find(@Param("boardId") long boardId, @Param("recurrenceId") long recurrenceId);

    @Select("""
            INSERT INTO transfer_recurrence (board_id, frequency, start_date, end_date, from_account_id, to_account_id,
                                             amount, description, created_by, updated_by)
            VALUES (#{boardId}, #{frequency}, #{startDate}, #{endDate}, #{fromAccountId}, #{toAccountId}, #{amount},
                    #{description}, #{userId}, #{userId})
            RETURNING id
            """)
    long insert(@Param("boardId") long boardId, @Param("frequency") Frequency frequency,
                @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate,
                @Param("fromAccountId") long fromAccountId, @Param("toAccountId") long toAccountId,
                @Param("amount") BigDecimal amount, @Param("description") String description,
                @Param("userId") long userId);

    @Update("""
            UPDATE transfer_recurrence SET frequency = #{frequency}, start_date = #{startDate}, end_date = #{endDate},
              from_account_id = #{fromAccountId}, to_account_id = #{toAccountId}, amount = #{amount},
              description = #{description}, updated_by = #{userId}, updated_at = now()
            WHERE board_id = #{boardId} AND id = #{recurrenceId}
            """)
    int update(@Param("boardId") long boardId, @Param("recurrenceId") long recurrenceId,
               @Param("frequency") Frequency frequency, @Param("startDate") LocalDate startDate,
               @Param("endDate") LocalDate endDate, @Param("fromAccountId") long fromAccountId,
               @Param("toAccountId") long toAccountId, @Param("amount") BigDecimal amount,
               @Param("description") String description, @Param("userId") long userId);

    @Update("""
            UPDATE transfer_recurrence SET end_date = #{endDate}, updated_by = #{userId}, updated_at = now()
            WHERE board_id = #{boardId} AND id = #{recurrenceId}
            """)
    int updateEndDate(@Param("boardId") long boardId, @Param("recurrenceId") long recurrenceId,
                      @Param("endDate") LocalDate endDate, @Param("userId") long userId);

    @Delete("""
            DELETE FROM transfer_recurrence WHERE board_id = #{boardId} AND id = #{recurrenceId}
            """)
    int delete(@Param("boardId") long boardId, @Param("recurrenceId") long recurrenceId);

    @Select("""
            SELECT EXISTS (SELECT 1 FROM transfer_recurrence
            WHERE from_account_id = #{accountId} OR to_account_id = #{accountId})
            """)
    boolean existsForAccount(@Param("accountId") long accountId);

    /** Serie dell'account che generano ancora occorrenze dopo la data (senza fine o con fine successiva). */
    @Select("""
            SELECT EXISTS (SELECT 1 FROM transfer_recurrence
            WHERE (from_account_id = #{accountId} OR to_account_id = #{accountId})
              AND (end_date IS NULL OR end_date > #{date}))
            """)
    boolean existsActiveForAccountAfter(@Param("accountId") long accountId, @Param("date") LocalDate date);
}
