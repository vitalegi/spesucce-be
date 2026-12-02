package it.vitalegi.spesucce.account;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/** Query in {@code src/main/resources/it/vitalegi/spesucce/account/AccountMapper.xml}. */
@Mapper
public interface AccountMapper {

    long insert(@Param("boardId") long boardId, @Param("name") String name,
                @Param("initialBalance") BigDecimal initialBalance);

    List<Account> findByBoard(@Param("boardId") long boardId);

    Account find(@Param("boardId") long boardId, @Param("accountId") long accountId);

    int update(@Param("boardId") long boardId, @Param("accountId") long accountId,
               @Param("name") String name, @Param("initialBalance") BigDecimal initialBalance);

    int delete(@Param("boardId") long boardId, @Param("accountId") long accountId);

    int setClosedAt(@Param("boardId") long boardId, @Param("accountId") long accountId,
                    @Param("closedAt") java.time.LocalDate closedAt);

    /** Toglie l'account dai preferiti di tutti gli utenti. */
    void deleteFavouritesOf(@Param("accountId") long accountId);

    Long findFavourite(@Param("boardId") long boardId, @Param("userId") long userId);

    void upsertFavourite(@Param("boardId") long boardId, @Param("userId") long userId,
                         @Param("accountId") long accountId);

    void deleteFavourite(@Param("boardId") long boardId, @Param("userId") long userId);
}
