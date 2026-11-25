package it.vitalegi.spesucce.audit;

import java.util.List;

public record AuditPage(List<AuditLog> items, long total, int page, int size) {
}
