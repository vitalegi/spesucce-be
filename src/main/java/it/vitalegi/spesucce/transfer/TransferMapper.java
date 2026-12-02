package it.vitalegi.spesucce.transfer;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Query in {@code src/main/resources/it/vitalegi/spesucce/transfer/TransferMapper.xml}. */
@Mapper
public interface TransferMapper {

    List<Transfer> search(@Param("boardId") long boardId, @Param("accountId") Long accountId,
                          @Param("from") LocalDate from, @Param("to") LocalDate to,
                          @Param("limit") int limit, @Param("offset") int offset);

    long count(@Param("boardId") long boardId, @Param("accountId") Long accountId,
               @Param("from") LocalDate from, @Param("to") LocalDate to);

    Transfer find(@Param("boardId") long boardId, @Param("transferId") long transferId);

    long insert(@Param("boardId") long boardId, @Param("date") LocalDate date,
                @Param("fromAccountId") long fromAccountId, @Param("toAccountId") long toAccountId,
                @Param("amount") BigDecimal amount, @Param("description") String description,
                @Param("userId") long userId);

    int update(@Param("boardId") long boardId, @Param("transferId") long transferId, @Param("date") LocalDate date,
               @Param("fromAccountId") long fromAccountId, @Param("toAccountId") long toAccountId,
               @Param("amount") BigDecimal amount, @Param("description") String description,
               @Param("userId") long userId);

    int delete(@Param("boardId") long boardId, @Param("transferId") long transferId);

    boolean existsForAccount(@Param("accountId") long accountId);
}
