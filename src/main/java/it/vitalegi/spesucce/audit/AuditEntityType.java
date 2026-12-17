package it.vitalegi.spesucce.audit;

/** Elementi tracciati dall'audit log; per MEMBER l'entityId e' l'id dell'utente. */
public enum AuditEntityType {
    BOARD, MEMBER, ACCOUNT, CATEGORY, TAG, ENTRY, TRANSFER, RECURRENCE, TRANSFER_RECURRENCE, GOAL
}
