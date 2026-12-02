package it.vitalegi.spesucce.category;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface CategoryMapper {

    @Select("""
            INSERT INTO category (board_id, name, type) VALUES (#{boardId}, #{name}, #{type}) RETURNING id
            """)
    long insert(@Param("boardId") long boardId, @Param("name") String name, @Param("type") CategoryType type);

    @Update("""
            UPDATE category SET archived = #{archived} WHERE id = #{categoryId} AND board_id = #{boardId}
            """)
    int setArchived(@Param("boardId") long boardId, @Param("categoryId") long categoryId,
                    @Param("archived") boolean archived);

    @Select("""
            SELECT * FROM category WHERE board_id = #{boardId} ORDER BY type, lower(name), id
            """)
    List<Category> findByBoard(@Param("boardId") long boardId);

    @Select("""
            SELECT * FROM category WHERE id = #{categoryId} AND board_id = #{boardId}
            """)
    Category find(@Param("boardId") long boardId, @Param("categoryId") long categoryId);

    @Update("""
            UPDATE category SET name = #{name} WHERE id = #{categoryId} AND board_id = #{boardId}
            """)
    int rename(@Param("boardId") long boardId, @Param("categoryId") long categoryId, @Param("name") String name);

    @Delete("""
            DELETE FROM category WHERE id = #{categoryId} AND board_id = #{boardId}
            """)
    int delete(@Param("boardId") long boardId, @Param("categoryId") long categoryId);
}
