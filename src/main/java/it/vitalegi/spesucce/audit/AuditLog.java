package it.vitalegi.spesucce.audit;

import com.fasterxml.jackson.annotation.JsonRawValue;
import lombok.Data;

import java.time.OffsetDateTime;

/** Riga dell'audit log: {@code user} e' lo username di chi ha fatto la modifica, {@code data} l'istantanea JSON. */
@Data
public class AuditLog {
    private Long id;
    private OffsetDateTime createdAt;
    private String user;
    private AuditEntityType entityType;
    private Long entityId;
    private AuditAction action;
    @JsonRawValue
    private String data;
}
