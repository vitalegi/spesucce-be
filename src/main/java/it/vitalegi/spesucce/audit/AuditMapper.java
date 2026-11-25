package it.vitalegi.spesucce.audit;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** Query in {@code src/main/resources/it/vitalegi/spesucce/audit/AuditMapper.xml}. */
@Mapper
public interface AuditMapper {

    void insert(@Param("boardId") long boardId, @Param("userId") long userId,
                @Param("entityType") AuditEntityType entityType, @Param("entityId") long entityId,
                @Param("action") AuditAction action, @Param("data") String data);

    List<AuditLog> search(@Param("boardId") long boardId, @Param("entityType") AuditEntityType entityType,
                          @Param("entityId") Long entityId, @Param("action") AuditAction action,
                          @Param("limit") int limit, @Param("offset") int offset);

    long count(@Param("boardId") long boardId, @Param("entityType") AuditEntityType entityType,
               @Param("entityId") Long entityId, @Param("action") AuditAction action);
}
