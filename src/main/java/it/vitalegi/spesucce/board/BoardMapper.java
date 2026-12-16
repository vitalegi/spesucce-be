package it.vitalegi.spesucce.board;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface BoardMapper {

    @Select("""
            INSERT INTO board (name, currency, goals_enabled) VALUES (#{name}, #{currency}, #{goalsEnabled})
            RETURNING id
            """)
    long insert(@Param("name") String name, @Param("currency") String currency,
                @Param("goalsEnabled") boolean goalsEnabled);

    @Insert("""
            INSERT INTO board_member (board_id, user_id, role) VALUES (#{boardId}, #{userId}, #{role})
            """)
    void insertMember(@Param("boardId") long boardId, @Param("userId") long userId, @Param("role") BoardRole role);

    @Select("""
            SELECT b.id, b.name, b.currency, b.created_at, b.goals_enabled, m.role, m.color
            FROM board b JOIN board_member m ON m.board_id = b.id
            WHERE m.user_id = #{userId} AND b.deleted_at IS NULL
            ORDER BY lower(b.name), b.id
            """)
    List<BoardView> findByUser(@Param("userId") long userId);

    @Select("""
            SELECT b.id, b.name, b.currency, b.created_at, b.goals_enabled, m.role, m.color
            FROM board b JOIN board_member m ON m.board_id = b.id
            WHERE b.id = #{boardId} AND m.user_id = #{userId} AND b.deleted_at IS NULL
            """)
    BoardView findForUser(@Param("boardId") long boardId, @Param("userId") long userId);

    @Update("""
            UPDATE board SET name = #{name}, currency = #{currency} WHERE id = #{boardId} AND deleted_at IS NULL
            """)
    int update(@Param("boardId") long boardId, @Param("name") String name, @Param("currency") String currency);

    @Update("""
            UPDATE board SET goals_enabled = #{enabled} WHERE id = #{boardId} AND deleted_at IS NULL
            """)
    int setGoalsEnabled(@Param("boardId") long boardId, @Param("enabled") boolean enabled);

    @Update("""
            UPDATE board SET deleted_at = now() WHERE id = #{boardId} AND deleted_at IS NULL
            """)
    int softDelete(@Param("boardId") long boardId);

    @Delete("""
            DELETE FROM board WHERE deleted_at < now() - make_interval(days => #{days})
            """)
    int purgeDeletedBefore(@Param("days") int days);

    @Update("""
            UPDATE board_member SET color = #{color} WHERE board_id = #{boardId} AND user_id = #{userId}
            """)
    int setColor(@Param("boardId") long boardId, @Param("userId") long userId, @Param("color") String color);
}
