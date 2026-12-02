package it.vitalegi.spesucce.board;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.OffsetDateTime;
import java.util.List;

/** Query in {@code src/main/resources/it/vitalegi/spesucce/board/MemberMapper.xml}. */
@Mapper
public interface MemberMapper {

    List<BoardMemberView> findByBoard(@Param("boardId") long boardId);

    BoardRole findRole(@Param("boardId") long boardId, @Param("userId") long userId);

    int delete(@Param("boardId") long boardId, @Param("userId") long userId);

    void insertInvite(@Param("boardId") long boardId, @Param("token") String token,
                      @Param("createdBy") long createdBy, @Param("expiresAt") OffsetDateTime expiresAt);

    BoardInvite findActiveBoardInviteForUpdate(@Param("token") String token);

    void markAccepted(@Param("inviteId") long inviteId, @Param("userId") long userId);
}
