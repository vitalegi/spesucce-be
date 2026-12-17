package it.vitalegi.spesucce.transfer;

import it.vitalegi.spesucce.account.AccountService;
import it.vitalegi.spesucce.audit.AuditAction;
import it.vitalegi.spesucce.audit.AuditEntityType;
import it.vitalegi.spesucce.audit.AuditService;
import it.vitalegi.spesucce.board.BoardAccess;
import it.vitalegi.spesucce.recurrence.RecurrenceScope;
import it.vitalegi.spesucce.user.UserService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;

import java.time.LocalDate;
import java.util.List;

/** Trasferimenti ricorrenti: stesse regole delle ricorrenze delle entry (modifica e cancellazione ALL o FUTURE). */
@RequestScoped
public class TransferRecurrenceService {

    @Inject
    TransferRecurrenceMapper mapper;

    @Inject
    BoardAccess access;

    @Inject
    UserService userService;

    @Inject
    AccountService accountService;

    @Inject
    AuditService audit;

    public List<TransferRecurrence> list(long boardId) {
        access.requireMember(boardId);
        return mapper.findByBoard(boardId);
    }

    public TransferRecurrence get(long boardId, long recurrenceId) {
        access.requireMember(boardId);
        return requireRecurrence(boardId, recurrenceId);
    }

    @Transactional
    public TransferRecurrence create(long boardId, TransferRecurrenceRequest request) {
        access.requireMember(boardId);
        validateAccounts(boardId, request, null);
        long id = insert(boardId, request, request.startDate());
        return logged(boardId, id, AuditAction.CREATE);
    }

    /**
     * {@code ALL}: modifica tutta la serie. {@code FUTURE}: dall'occorrenza {@code from} in poi; la serie attuale si
     * chiude il giorno prima e ne nasce una nuova che parte da {@code from}.
     */
    @Transactional
    public TransferRecurrence update(long boardId, long recurrenceId, RecurrenceScope scope, LocalDate from,
                                     TransferRecurrenceRequest request) {
        access.requireMember(boardId);
        TransferRecurrence current = requireRecurrence(boardId, recurrenceId);
        validateAccounts(boardId, request, current);
        if (RecurrenceScope.splits(scope, current.getStartDate(), from)) {
            if (request.endDate() != null && request.endDate().isBefore(from)) {
                throw new BadRequestException("endDate precedente all'occorrenza modificata");
            }
            mapper.updateEndDate(boardId, recurrenceId, from.minusDays(1), userService.currentId());
            logged(boardId, recurrenceId, AuditAction.UPDATE);
            return logged(boardId, insert(boardId, request, from), AuditAction.CREATE);
        }
        mapper.update(boardId, recurrenceId, request.frequency(), request.startDate(), request.endDate(),
                request.fromAccountId(), request.toAccountId(), request.amount(), request.trimmedDescription(),
                userService.currentId());
        return logged(boardId, recurrenceId, AuditAction.UPDATE);
    }

    /** {@code ALL}: elimina la serie. {@code FUTURE}: la serie finisce il giorno prima di {@code from}. */
    @Transactional
    public void delete(long boardId, long recurrenceId, RecurrenceScope scope, LocalDate from) {
        access.requireMember(boardId);
        TransferRecurrence current = requireRecurrence(boardId, recurrenceId);
        if (RecurrenceScope.splits(scope, current.getStartDate(), from)) {
            if (current.getEndDate() == null || !current.getEndDate().isBefore(from)) {
                mapper.updateEndDate(boardId, recurrenceId, from.minusDays(1), userService.currentId());
                logged(boardId, recurrenceId, AuditAction.UPDATE);
            }
            return;
        }
        mapper.delete(boardId, recurrenceId);
        audit.log(boardId, AuditEntityType.TRANSFER_RECURRENCE, recurrenceId, AuditAction.DELETE, current);
    }

    private TransferRecurrence logged(long boardId, long recurrenceId, AuditAction action) {
        TransferRecurrence recurrence = requireRecurrence(boardId, recurrenceId);
        audit.log(boardId, AuditEntityType.TRANSFER_RECURRENCE, recurrenceId, action, recurrence);
        return recurrence;
    }

    private long insert(long boardId, TransferRecurrenceRequest request, LocalDate startDate) {
        return mapper.insert(boardId, request.frequency(), startDate, request.endDate(), request.fromAccountId(),
                request.toAccountId(), request.amount(), request.trimmedDescription(), userService.currentId());
    }

    /** Account della board e utilizzabili; in modifica restano ammessi quelli gia' della serie. */
    private void validateAccounts(long boardId, TransferRecurrenceRequest request, TransferRecurrence current) {
        accountService.requireUsableAccount(boardId, request.fromAccountId(),
                current == null ? null : current.getFromAccountId());
        accountService.requireUsableAccount(boardId, request.toAccountId(),
                current == null ? null : current.getToAccountId());
    }

    private TransferRecurrence requireRecurrence(long boardId, long recurrenceId) {
        TransferRecurrence recurrence = mapper.find(boardId, recurrenceId);
        if (recurrence == null) {
            throw new NotFoundException("Trasferimento ricorrente non trovato");
        }
        return recurrence;
    }
}
