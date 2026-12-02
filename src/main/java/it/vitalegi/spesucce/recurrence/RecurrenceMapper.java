package it.vitalegi.spesucce.recurrence;

import it.vitalegi.spesucce.entry.Entry;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/**
 * Query statiche in annotazione; SQL dinamico e frammenti condivisi in
 * {@code src/main/resources/it/vitalegi/spesucce/recurrence/RecurrenceMapper.xml}, che definisce anche i frammenti
 * {@code occurrences} e {@code allEntries} usati da entry, statistiche e obiettivi.
 */
@Mapper
public interface RecurrenceMapper {

    List<Recurrence> findByBoard(@Param("boardId") long boardId);

    Recurrence find(@Param("boardId") long boardId, @Param("recurrenceId") long recurrenceId);

    List<Entry> occurrences(@Param("boardId") long boardId, @Param("from") LocalDate from,
                            @Param("to") LocalDate to);

    @Select("""
            INSERT INTO recurrence (board_id, frequency, start_date, end_date, account_id, category_id, amount,
                                    description, created_by, updated_by)
            VALUES (#{boardId}, #{frequency}, #{startDate}, #{endDate}, #{accountId}, #{categoryId}, #{amount},
                    #{description}, #{userId}, #{userId})
            RETURNING id
            """)
    long insert(@Param("boardId") long boardId, @Param("frequency") Frequency frequency,
                @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate,
                @Param("accountId") long accountId, @Param("categoryId") long categoryId,
                @Param("amount") BigDecimal amount, @Param("description") String description,
                @Param("userId") long userId);

    @Update("""
            UPDATE recurrence SET frequency = #{frequency}, start_date = #{startDate}, end_date = #{endDate},
              account_id = #{accountId}, category_id = #{categoryId}, amount = #{amount}, description = #{description},
              updated_by = #{userId}, updated_at = now()
            WHERE board_id = #{boardId} AND id = #{recurrenceId}
            """)
    int update(@Param("boardId") long boardId, @Param("recurrenceId") long recurrenceId,
               @Param("frequency") Frequency frequency, @Param("startDate") LocalDate startDate,
               @Param("endDate") LocalDate endDate, @Param("accountId") long accountId,
               @Param("categoryId") long categoryId, @Param("amount") BigDecimal amount,
               @Param("description") String description, @Param("userId") long userId);

    @Update("""
            UPDATE recurrence SET end_date = #{endDate}, updated_by = #{userId}, updated_at = now()
            WHERE board_id = #{boardId} AND id = #{recurrenceId}
            """)
    int updateEndDate(@Param("boardId") long boardId, @Param("recurrenceId") long recurrenceId,
                      @Param("endDate") LocalDate endDate, @Param("userId") long userId);

    @Delete("""
            DELETE FROM recurrence WHERE board_id = #{boardId} AND id = #{recurrenceId}
            """)
    int delete(@Param("boardId") long boardId, @Param("recurrenceId") long recurrenceId);

    List<RecurrenceTag> findTags(@Param("recurrenceIds") Collection<Long> recurrenceIds);

    @Delete("""
            DELETE FROM recurrence_tag WHERE recurrence_id = #{recurrenceId}
            """)
    void deleteTags(@Param("recurrenceId") long recurrenceId);

    void insertTags(@Param("recurrenceId") long recurrenceId, @Param("tagIds") Collection<Long> tagIds);

    @Select("""
            SELECT EXISTS (SELECT 1 FROM recurrence WHERE account_id = #{accountId})
            """)
    boolean existsForAccount(@Param("accountId") long accountId);

    /** Ricorrenze dell'account che generano ancora occorrenze dopo la data (senza fine o con fine successiva). */
    @Select("""
            SELECT EXISTS (SELECT 1 FROM recurrence
            WHERE account_id = #{accountId} AND (end_date IS NULL OR end_date > #{date}))
            """)
    boolean existsActiveForAccountAfter(@Param("accountId") long accountId, @Param("date") LocalDate date);

    @Select("""
            SELECT EXISTS (SELECT 1 FROM recurrence WHERE category_id = #{categoryId})
            """)
    boolean existsForCategory(@Param("categoryId") long categoryId);
}
