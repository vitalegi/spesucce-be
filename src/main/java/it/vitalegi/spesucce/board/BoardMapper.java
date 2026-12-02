package it.vitalegi.spesucce.board;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** Query in {@code src/main/resources/it/vitalegi/spesucce/board/BoardMapper.xml}. */
@Mapper
public interface BoardMapper {

    long insert(@Param("name") String name, @Param("currency") String currency,
                @Param("goalsEnabled") boolean goalsEnabled);

    void insertMember(@Param("boardId") long boardId, @Param("userId") long userId, @Param("role") BoardRole role);

    List<BoardView> findByUser(@Param("userId") long userId);

    BoardView findForUser(@Param("boardId") long boardId, @Param("userId") long userId);

    int update(@Param("boardId") long boardId, @Param("name") String name, @Param("currency") String currency);

    int setGoalsEnabled(@Param("boardId") long boardId, @Param("enabled") boolean enabled);

    int softDelete(@Param("boardId") long boardId);

    int purgeDeletedBefore(@Param("days") int days);
}
