package it.vitalegi.spesucce.entry;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/** Query in {@code src/main/resources/it/vitalegi/spesucce/entry/EntryMapper.xml}. */
@Mapper
public interface EntryMapper {

    List<Entry> search(EntrySearch search);

    long count(EntrySearch search);

    Entry find(@Param("boardId") long boardId, @Param("entryId") long entryId);

    long insert(@Param("boardId") long boardId, @Param("date") LocalDate date, @Param("accountId") long accountId,
                @Param("categoryId") long categoryId, @Param("amount") BigDecimal amount,
                @Param("description") String description, @Param("cashflowMonths") Integer cashflowMonths,
                @Param("userId") long userId);

    int update(@Param("boardId") long boardId, @Param("entryId") long entryId, @Param("date") LocalDate date,
               @Param("accountId") long accountId, @Param("categoryId") long categoryId,
               @Param("amount") BigDecimal amount, @Param("description") String description,
               @Param("cashflowMonths") Integer cashflowMonths, @Param("userId") long userId);

    int delete(@Param("boardId") long boardId, @Param("entryId") long entryId);

    List<EntryTag> findTags(@Param("entryIds") Collection<Long> entryIds);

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

    boolean existsForAccount(@Param("accountId") long accountId);

    boolean existsForCategory(@Param("categoryId") long categoryId);
}
