package it.vitalegi.spesucce.audit;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * Query semplici in annotazione; quelle complesse (SQL dinamico, CTE, frammenti) in
 * {@code src/main/resources/it/vitalegi/spesucce/audit/AuditMapper.xml}.
 */
@Mapper
public interface AuditMapper {

    @Insert("""
            INSERT INTO audit_log (board_id, user_id, entity_type, entity_id, action, data)
            VALUES (#{boardId}, #{userId}, #{entityType}, #{entityId}, #{action}, #{data}::jsonb)
            """)
    void insert(@Param("boardId") long boardId, @Param("userId") long userId,
                @Param("entityType") AuditEntityType entityType, @Param("entityId") long entityId,
                @Param("action") AuditAction action, @Param("data") String data);

    List<AuditLog> search(@Param("boardId") long boardId, @Param("entityType") AuditEntityType entityType,
                          @Param("entityId") Long entityId, @Param("action") AuditAction action,
                          @Param("limit") int limit, @Param("offset") int offset);

    long count(@Param("boardId") long boardId, @Param("entityType") AuditEntityType entityType,
               @Param("entityId") Long entityId, @Param("action") AuditAction action);
}
