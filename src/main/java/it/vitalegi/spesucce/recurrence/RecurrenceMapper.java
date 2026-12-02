package it.vitalegi.spesucce.recurrence;

import it.vitalegi.spesucce.entry.Entry;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/**
 * Query in {@code src/main/resources/it/vitalegi/spesucce/recurrence/RecurrenceMapper.xml}, che definisce anche i
 * frammenti {@code occurrences} e {@code allEntries} usati da entry, statistiche e obiettivi.
 */
@Mapper
public interface RecurrenceMapper {

    List<Recurrence> findByBoard(@Param("boardId") long boardId);

    Recurrence find(@Param("boardId") long boardId, @Param("recurrenceId") long recurrenceId);

    List<Entry> occurrences(@Param("boardId") long boardId, @Param("from") LocalDate from,
                            @Param("to") LocalDate to);

    long insert(@Param("boardId") long boardId, @Param("frequency") Frequency frequency,
                @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate,
                @Param("accountId") long accountId, @Param("categoryId") long categoryId,
                @Param("amount") BigDecimal amount, @Param("description") String description,
                @Param("userId") long userId);

    int update(@Param("boardId") long boardId, @Param("recurrenceId") long recurrenceId,
               @Param("frequency") Frequency frequency, @Param("startDate") LocalDate startDate,
               @Param("endDate") LocalDate endDate, @Param("accountId") long accountId,
               @Param("categoryId") long categoryId, @Param("amount") BigDecimal amount,
               @Param("description") String description, @Param("userId") long userId);

    int updateEndDate(@Param("boardId") long boardId, @Param("recurrenceId") long recurrenceId,
                      @Param("endDate") LocalDate endDate, @Param("userId") long userId);

    int delete(@Param("boardId") long boardId, @Param("recurrenceId") long recurrenceId);

    List<RecurrenceTag> findTags(@Param("recurrenceIds") Collection<Long> recurrenceIds);

    void deleteTags(@Param("recurrenceId") long recurrenceId);

    void insertTags(@Param("recurrenceId") long recurrenceId, @Param("tagIds") Collection<Long> tagIds);

    boolean existsForAccount(@Param("accountId") long accountId);

    /** Ricorrenze dell'account che generano ancora occorrenze dopo la data (senza fine o con fine successiva). */
    boolean existsActiveForAccountAfter(@Param("accountId") long accountId, @Param("date") LocalDate date);

    boolean existsForCategory(@Param("categoryId") long categoryId);
}
