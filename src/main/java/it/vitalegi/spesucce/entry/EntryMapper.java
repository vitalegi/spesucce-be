package it.vitalegi.spesucce.entry;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Mapper
public interface EntryMapper {

    String COLUMNS = """
            e.id, e.board_id, e.entry_date AS date, e.account_id, e.category_id, c.type AS category_type,
            e.amount, e.description, cu.username AS created_by, e.created_at, uu.username AS updated_by, e.updated_at
            FROM entry e
            JOIN category c ON c.id = e.category_id
            JOIN app_user cu ON cu.id = e.created_by
            JOIN app_user uu ON uu.id = e.updated_by
            """;

    String SEARCH_WHERE = """
            WHERE e.board_id = #{boardId}
            <if test="searchPattern != null"> AND e.description ILIKE #{searchPattern} ESCAPE '\\'</if>
            <if test="accountId != null"> AND e.account_id = #{accountId}</if>
            <if test="categoryId != null"> AND e.category_id = #{categoryId}</if>
            <if test="from != null"> AND e.entry_date &gt;= #{from}</if>
            <if test="to != null"> AND e.entry_date &lt;= #{to}</if>
            <if test="tagIds != null and !tagIds.isEmpty()">
              AND EXISTS (SELECT 1 FROM entry_tag et WHERE et.entry_id = e.id AND et.tag_id IN
              <foreach item="t" collection="tagIds" open="(" separator="," close=")">#{t}</foreach>)
            </if>
            """;

    @Select("<script>SELECT " + COLUMNS + SEARCH_WHERE + " ORDER BY ${orderBy} LIMIT #{limit} OFFSET #{offset}</script>")
    List<Entry> search(EntrySearch search);

    @Select("<script>SELECT count(*) FROM entry e " + SEARCH_WHERE + "</script>")
    long count(EntrySearch search);

    @Select("SELECT " + COLUMNS + " WHERE e.board_id = #{boardId} AND e.id = #{entryId}")
    Entry find(@Param("boardId") long boardId, @Param("entryId") long entryId);

    @Select("""
            INSERT INTO entry (board_id, entry_date, account_id, category_id, amount, description, created_by, updated_by)
            VALUES (#{boardId}, #{date}, #{accountId}, #{categoryId}, #{amount}, #{description}, #{userId}, #{userId})
            RETURNING id""")
    long insert(@Param("boardId") long boardId, @Param("date") LocalDate date, @Param("accountId") long accountId,
                @Param("categoryId") long categoryId, @Param("amount") BigDecimal amount,
                @Param("description") String description, @Param("userId") long userId);

    @Update("""
            UPDATE entry SET entry_date = #{date}, account_id = #{accountId}, category_id = #{categoryId},
              amount = #{amount}, description = #{description}, updated_by = #{userId}, updated_at = now()
            WHERE board_id = #{boardId} AND id = #{entryId}""")
    int update(@Param("boardId") long boardId, @Param("entryId") long entryId, @Param("date") LocalDate date,
               @Param("accountId") long accountId, @Param("categoryId") long categoryId,
               @Param("amount") BigDecimal amount, @Param("description") String description,
               @Param("userId") long userId);

    @Delete("DELETE FROM entry WHERE board_id = #{boardId} AND id = #{entryId}")
    int delete(@Param("boardId") long boardId, @Param("entryId") long entryId);

    @Select("""
            <script>
            SELECT entry_id, tag_id FROM entry_tag WHERE entry_id IN
            <foreach item="id" collection="entryIds" open="(" separator="," close=")">#{id}</foreach>
            ORDER BY entry_id, tag_id
            </script>""")
    List<EntryTag> findTags(@Param("entryIds") Collection<Long> entryIds);

    @Delete("DELETE FROM entry_tag WHERE entry_id = #{entryId}")
    void deleteTags(@Param("entryId") long entryId);

    @Insert("""
            <script>
            INSERT INTO entry_tag (entry_id, tag_id) VALUES
            <foreach item="t" collection="tagIds" separator=",">(#{entryId}, #{t})</foreach>
            </script>""")
    void insertTags(@Param("entryId") long entryId, @Param("tagIds") Collection<Long> tagIds);

    String IDS = "<foreach item=\"id\" collection=\"entryIds\" open=\"(\" separator=\",\" close=\")\">#{id}</foreach>";

    @Select("<script>SELECT count(*) FROM entry WHERE board_id = #{boardId} AND id IN " + IDS + "</script>")
    int countInBoard(@Param("boardId") long boardId, @Param("entryIds") Collection<Long> entryIds);

    @Delete("<script>DELETE FROM entry WHERE board_id = #{boardId} AND id IN " + IDS + "</script>")
    int deleteAll(@Param("boardId") long boardId, @Param("entryIds") Collection<Long> entryIds);

    @Update("""
            <script>
            UPDATE entry SET updated_by = #{userId}, updated_at = now()
            <if test="accountId != null">, account_id = #{accountId}</if>
            <if test="categoryId != null">, category_id = #{categoryId}</if>
            WHERE board_id = #{boardId} AND id IN""" + IDS + "</script>")
    int updateAll(@Param("boardId") long boardId, @Param("entryIds") Collection<Long> entryIds,
                  @Param("accountId") Long accountId, @Param("categoryId") Long categoryId,
                  @Param("userId") long userId);

    @Select("SELECT EXISTS (SELECT 1 FROM entry WHERE account_id = #{accountId})")
    boolean existsForAccount(@Param("accountId") long accountId);

    @Select("SELECT EXISTS (SELECT 1 FROM entry WHERE category_id = #{categoryId})")
    boolean existsForCategory(@Param("categoryId") long categoryId);
}
