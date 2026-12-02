package it.vitalegi.spesucce.goal;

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

/**
 * Query semplici in annotazione; quelle complesse (SQL dinamico, CTE, frammenti) in
 * {@code src/main/resources/it/vitalegi/spesucce/goal/GoalMapper.xml}.
 */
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
    @Select("""
            SELECT id FROM board WHERE id = #{boardId} FOR UPDATE
            """)
    Long lockBoard(@Param("boardId") long boardId);

    boolean existsConflict(@Param("boardId") long boardId, @Param("categoryId") Long categoryId,
                           @Param("from") LocalDate from, @Param("to") LocalDate to,
                           @Param("excludeId") Long excludeId);

    @Select("""
            INSERT INTO goal (board_id, category_id, valid_from, valid_to)
            VALUES (#{boardId}, #{categoryId}, #{from}, #{to})
            RETURNING id
            """)
    long insert(@Param("boardId") long boardId, @Param("categoryId") Long categoryId,
                @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Update("""
            UPDATE goal SET category_id = #{categoryId}, valid_from = #{from}, valid_to = #{to}
            WHERE board_id = #{boardId} AND id = #{goalId}
            """)
    int update(@Param("boardId") long boardId, @Param("goalId") long goalId, @Param("categoryId") Long categoryId,
               @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Delete("""
            DELETE FROM goal WHERE board_id = #{boardId} AND id = #{goalId}
            """)
    int delete(@Param("boardId") long boardId, @Param("goalId") long goalId);

    @Delete("""
            DELETE FROM goal_share WHERE goal_id = #{goalId}
            """)
    void deleteShares(@Param("goalId") long goalId);

    @Insert("""
            INSERT INTO goal_share (goal_id, account_id, percentage) VALUES (#{goalId}, #{accountId}, #{percentage})
            """)
    void insertShare(@Param("goalId") long goalId, @Param("accountId") long accountId,
                     @Param("percentage") BigDecimal percentage);
}
