package it.vitalegi.spesucce.account;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface AccountMapper {

    @Select("""
            INSERT INTO account (board_id, name, initial_balance)
            VALUES (#{boardId}, #{name}, #{initialBalance}) RETURNING id
            """)
    long insert(@Param("boardId") long boardId, @Param("name") String name,
                @Param("initialBalance") BigDecimal initialBalance);

    @Select("""
            SELECT * FROM account WHERE board_id = #{boardId} ORDER BY lower(name), id
            """)
    List<Account> findByBoard(@Param("boardId") long boardId);

    @Select("""
            SELECT * FROM account WHERE id = #{accountId} AND board_id = #{boardId}
            """)
    Account find(@Param("boardId") long boardId, @Param("accountId") long accountId);

    @Update("""
            UPDATE account SET name = #{name}, initial_balance = #{initialBalance}
            WHERE id = #{accountId} AND board_id = #{boardId}
            """)
    int update(@Param("boardId") long boardId, @Param("accountId") long accountId,
               @Param("name") String name, @Param("initialBalance") BigDecimal initialBalance);

    @Delete("""
            DELETE FROM account WHERE id = #{accountId} AND board_id = #{boardId}
            """)
    int delete(@Param("boardId") long boardId, @Param("accountId") long accountId);

    @Update("""
            UPDATE account SET closed_at = #{closedAt} WHERE id = #{accountId} AND board_id = #{boardId}
            """)
    int setClosedAt(@Param("boardId") long boardId, @Param("accountId") long accountId,
                    @Param("closedAt") java.time.LocalDate closedAt);

    /** Toglie l'account dai preferiti di tutti gli utenti. */
    @Delete("""
            DELETE FROM favourite_account WHERE account_id = #{accountId}
            """)
    void deleteFavouritesOf(@Param("accountId") long accountId);

    @Select("""
            SELECT account_id FROM favourite_account WHERE board_id = #{boardId} AND user_id = #{userId}
            """)
    Long findFavourite(@Param("boardId") long boardId, @Param("userId") long userId);

    @Insert("""
            INSERT INTO favourite_account (board_id, user_id, account_id) VALUES (#{boardId}, #{userId}, #{accountId})
            ON CONFLICT (board_id, user_id) DO UPDATE SET account_id = excluded.account_id
            """)
    void upsertFavourite(@Param("boardId") long boardId, @Param("userId") long userId,
                         @Param("accountId") long accountId);

    @Delete("""
            DELETE FROM favourite_account WHERE board_id = #{boardId} AND user_id = #{userId}
            """)
    void deleteFavourite(@Param("boardId") long boardId, @Param("userId") long userId);
}
