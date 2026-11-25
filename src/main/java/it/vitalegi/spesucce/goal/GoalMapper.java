package it.vitalegi.spesucce.goal;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/** Query in {@code src/main/resources/it/vitalegi/spesucce/goal/GoalMapper.xml}. */
@Mapper
public interface GoalMapper {

    List<Goal> findByBoard(@Param("boardId") long boardId);

    Goal find(@Param("boardId") long boardId, @Param("goalId") long goalId);

    /** Obiettivo che vale alla data per la categoria (null = solo globali), secondo la precedenza documentata. */
    Goal findApplicable(@Param("boardId") long boardId, @Param("date") LocalDate date,
                        @Param("categoryId") Long categoryId);

    /** Quote per tutti gli account della board (0 per gli account senza quota). */
    List<GoalShare> findShares(@Param("boardId") long boardId, @Param("goalIds") Collection<Long> goalIds);

    List<AccountGoalStatus> statusByAccount(@Param("boardId") long boardId, @Param("from") LocalDate from,
                                            @Param("to") LocalDate to);

    BigDecimal uncoveredExpense(@Param("boardId") long boardId, @Param("from") LocalDate from,
                                @Param("to") LocalDate to);

    /** Blocca la board per serializzare i controlli di sovrapposizione. */
    void lockBoard(@Param("boardId") long boardId);

    boolean existsConflict(@Param("boardId") long boardId, @Param("categoryId") Long categoryId,
                           @Param("from") LocalDate from, @Param("to") LocalDate to,
                           @Param("excludeId") Long excludeId);

    long insert(@Param("boardId") long boardId, @Param("categoryId") Long categoryId,
                @Param("from") LocalDate from, @Param("to") LocalDate to);

    int update(@Param("boardId") long boardId, @Param("goalId") long goalId, @Param("categoryId") Long categoryId,
               @Param("from") LocalDate from, @Param("to") LocalDate to);

    int delete(@Param("boardId") long boardId, @Param("goalId") long goalId);

    void deleteShares(@Param("goalId") long goalId);

    void insertShare(@Param("goalId") long goalId, @Param("accountId") long accountId,
                     @Param("percentage") BigDecimal percentage);
}
