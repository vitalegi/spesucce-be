package it.vitalegi.spesucce.tag;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Collection;
import java.util.List;

/**
 * Query semplici in annotazione; quelle complesse (SQL dinamico, CTE, frammenti) in
 * {@code src/main/resources/it/vitalegi/spesucce/tag/TagMapper.xml}.
 */
@Mapper
public interface TagMapper {

    @Select("""
            INSERT INTO tag (board_id, name) VALUES (#{boardId}, #{name}) RETURNING id
            """)
    long insert(@Param("boardId") long boardId, @Param("name") String name);

    @Select("""
            SELECT * FROM tag WHERE board_id = #{boardId} ORDER BY lower(name), id
            """)
    List<Tag> findByBoard(@Param("boardId") long boardId);

    @Select("""
            SELECT * FROM tag WHERE id = #{tagId} AND board_id = #{boardId}
            """)
    Tag find(@Param("boardId") long boardId, @Param("tagId") long tagId);

    int countInBoard(@Param("boardId") long boardId, @Param("tagIds") Collection<Long> tagIds);

    @Update("""
            UPDATE tag SET name = #{name} WHERE id = #{tagId} AND board_id = #{boardId}
            """)
    int rename(@Param("boardId") long boardId, @Param("tagId") long tagId, @Param("name") String name);

    @Delete("""
            DELETE FROM tag WHERE id = #{tagId} AND board_id = #{boardId}
            """)
    int delete(@Param("boardId") long boardId, @Param("tagId") long tagId);
}
