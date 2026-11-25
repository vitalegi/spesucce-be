package it.vitalegi.spesucce.transfer;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Mapper
public interface TransferMapper {

    String COLUMNS = """
            t.id, t.board_id, t.transfer_date AS date, t.from_account_id, t.to_account_id, t.amount, t.description,
            cu.username AS created_by, t.created_at, uu.username AS updated_by, t.updated_at
            FROM transfer t
            JOIN app_user cu ON cu.id = t.created_by
            JOIN app_user uu ON uu.id = t.updated_by
            """;

    String WHERE = """
            WHERE t.board_id = #{boardId}
            <if test="accountId != null"> AND (t.from_account_id = #{accountId} OR t.to_account_id = #{accountId})</if>
            <if test="from != null"> AND t.transfer_date &gt;= #{from}</if>
            <if test="to != null"> AND t.transfer_date &lt;= #{to}</if>
            """;

    @Select("<script>SELECT " + COLUMNS + WHERE
            + " ORDER BY t.transfer_date DESC, t.id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<Transfer> search(@Param("boardId") long boardId, @Param("accountId") Long accountId,
                          @Param("from") LocalDate from, @Param("to") LocalDate to,
                          @Param("limit") int limit, @Param("offset") int offset);

    @Select("<script>SELECT count(*) FROM transfer t " + WHERE + "</script>")
    long count(@Param("boardId") long boardId, @Param("accountId") Long accountId,
               @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Select("SELECT " + COLUMNS + " WHERE t.board_id = #{boardId} AND t.id = #{transferId}")
    Transfer find(@Param("boardId") long boardId, @Param("transferId") long transferId);

    @Select("""
            INSERT INTO transfer (board_id, transfer_date, from_account_id, to_account_id, amount, description,
                                  created_by, updated_by)
            VALUES (#{boardId}, #{date}, #{fromAccountId}, #{toAccountId}, #{amount}, #{description}, #{userId}, #{userId})
            RETURNING id""")
    long insert(@Param("boardId") long boardId, @Param("date") LocalDate date,
                @Param("fromAccountId") long fromAccountId, @Param("toAccountId") long toAccountId,
                @Param("amount") BigDecimal amount, @Param("description") String description,
                @Param("userId") long userId);

    @Update("""
            UPDATE transfer SET transfer_date = #{date}, from_account_id = #{fromAccountId},
              to_account_id = #{toAccountId}, amount = #{amount}, description = #{description},
              updated_by = #{userId}, updated_at = now()
            WHERE board_id = #{boardId} AND id = #{transferId}""")
    int update(@Param("boardId") long boardId, @Param("transferId") long transferId, @Param("date") LocalDate date,
               @Param("fromAccountId") long fromAccountId, @Param("toAccountId") long toAccountId,
               @Param("amount") BigDecimal amount, @Param("description") String description,
               @Param("userId") long userId);

    @Delete("DELETE FROM transfer WHERE board_id = #{boardId} AND id = #{transferId}")
    int delete(@Param("boardId") long boardId, @Param("transferId") long transferId);

    @Select("SELECT EXISTS (SELECT 1 FROM transfer WHERE from_account_id = #{accountId} OR to_account_id = #{accountId})")
    boolean existsForAccount(@Param("accountId") long accountId);
}
