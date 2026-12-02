package it.vitalegi.spesucce.csv;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** Query in {@code src/main/resources/it/vitalegi/spesucce/csv/CsvMapper.xml}. */
@Mapper
public interface CsvMapper {

    List<EntryExportRow> exportEntries(@Param("boardId") long boardId);

    List<TransferExportRow> exportTransfers(@Param("boardId") long boardId);
}
