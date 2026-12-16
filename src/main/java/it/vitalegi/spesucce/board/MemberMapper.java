package it.vitalegi.spesucce.board;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.OffsetDateTime;
import java.util.List;

@Mapper
public interface MemberMapper {

    @Select("""
            SELECT m.user_id, u.username, COALESCE(u.display_name, u.username) AS display_name, m.role, m.joined_at
            FROM board_member m JOIN app_user u ON u.id = m.user_id
            WHERE m.board_id = #{boardId}
            ORDER BY m.joined_at, m.user_id
            """)
    List<BoardMemberView> findByBoard(@Param("boardId") long boardId);

    @Select("""
            SELECT role FROM board_member WHERE board_id = #{boardId} AND user_id = #{userId}
            """)
    BoardRole findRole(@Param("boardId") long boardId, @Param("userId") long userId);

    @Delete("""
            DELETE FROM board_member WHERE board_id = #{boardId} AND user_id = #{userId}
            """)
    int delete(@Param("boardId") long boardId, @Param("userId") long userId);

    @Insert("""
            INSERT INTO board_invite (board_id, token, created_by, expires_at)
            VALUES (#{boardId}, #{token}, #{createdBy}, #{expiresAt})
            """)
    void insertInvite(@Param("boardId") long boardId, @Param("token") String token,
                      @Param("createdBy") long createdBy, @Param("expiresAt") OffsetDateTime expiresAt);

    @Select("""
            SELECT i.id, i.board_id, i.token, i.expires_at, i.accepted_at
            FROM board_invite i JOIN board b ON b.id = i.board_id
            WHERE i.token = #{token} AND b.deleted_at IS NULL
            FOR UPDATE OF i
            """)
    BoardInvite findActiveBoardInviteForUpdate(@Param("token") String token);

    @Update("""
            UPDATE board_invite SET accepted_by = #{userId}, accepted_at = now() WHERE id = #{inviteId}
            """)
    void markAccepted(@Param("inviteId") long inviteId, @Param("userId") long userId);
}
