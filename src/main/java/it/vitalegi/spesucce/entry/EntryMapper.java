package it.vitalegi.spesucce.entry;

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
 * Query semplici in annotazione; quelle complesse (SQL dinamico, CTE, frammenti) in
 * {@code src/main/resources/it/vitalegi/spesucce/entry/EntryMapper.xml}.
 */
@Mapper
public interface EntryMapper {

    List<Entry> search(EntrySearch search);

    long count(EntrySearch search);

    Entry find(@Param("boardId") long boardId, @Param("entryId") long entryId);

    @Select("""
            INSERT INTO entry (board_id, entry_date, account_id, category_id, amount, description, cashflow_months,
                               created_by, updated_by)
            VALUES (#{boardId}, #{date}, #{accountId}, #{categoryId}, #{amount}, #{description}, #{cashflowMonths},
                    #{userId}, #{userId})
            RETURNING id
            """)
    long insert(@Param("boardId") long boardId, @Param("date") LocalDate date, @Param("accountId") long accountId,
                @Param("categoryId") long categoryId, @Param("amount") BigDecimal amount,
                @Param("description") String description, @Param("cashflowMonths") Integer cashflowMonths,
                @Param("userId") long userId);

    @Update("""
            UPDATE entry SET entry_date = #{date}, account_id = #{accountId}, category_id = #{categoryId},
              amount = #{amount}, description = #{description}, cashflow_months = #{cashflowMonths},
              updated_by = #{userId}, updated_at = now()
            WHERE board_id = #{boardId} AND id = #{entryId}
            """)
    int update(@Param("boardId") long boardId, @Param("entryId") long entryId, @Param("date") LocalDate date,
               @Param("accountId") long accountId, @Param("categoryId") long categoryId,
               @Param("amount") BigDecimal amount, @Param("description") String description,
               @Param("cashflowMonths") Integer cashflowMonths, @Param("userId") long userId);

    @Delete("""
            DELETE FROM entry WHERE board_id = #{boardId} AND id = #{entryId}
            """)
    int delete(@Param("boardId") long boardId, @Param("entryId") long entryId);

    List<EntryTag> findTags(@Param("entryIds") Collection<Long> entryIds);

    @Delete("""
            DELETE FROM entry_tag WHERE entry_id = #{entryId}
            """)
    void deleteTags(@Param("entryId") long entryId);

    void insertTags(@Param("entryId") long entryId, @Param("tagIds") Collection<Long> tagIds);


    int countInBoard(@Param("boardId") long boardId, @Param("entryIds") Collection<Long> entryIds);

    int deleteAll(@Param("boardId") long boardId, @Param("entryIds") Collection<Long> entryIds);

    int updateAll(@Param("boardId") long boardId, @Param("entryIds") Collection<Long> entryIds,
                  @Param("accountId") Long accountId, @Param("categoryId") Long categoryId,
                  @Param("changeDescription") boolean changeDescription, @Param("description") String description,
                  @Param("userId") long userId);

    /** Aggiunge i tag alle entry (quelli gia' presenti restano una volta sola). */
    void addTagsToAll(@Param("entryIds") Collection<Long> entryIds, @Param("tagIds") Collection<Long> tagIds);

    void removeTagsFromAll(@Param("entryIds") Collection<Long> entryIds, @Param("tagIds") Collection<Long> tagIds);

    @Select("""
            SELECT EXISTS (SELECT 1 FROM entry WHERE account_id = #{accountId})
            """)
    boolean existsForAccount(@Param("accountId") long accountId);

    @Select("""
            SELECT EXISTS (SELECT 1 FROM entry WHERE category_id = #{categoryId})
            """)
    boolean existsForCategory(@Param("categoryId") long categoryId);
}
