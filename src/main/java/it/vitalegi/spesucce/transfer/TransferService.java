package it.vitalegi.spesucce.transfer;

import it.vitalegi.spesucce.audit.AuditAction;
import it.vitalegi.spesucce.audit.AuditEntityType;
import it.vitalegi.spesucce.audit.AuditService;
import it.vitalegi.spesucce.account.AccountService;
import it.vitalegi.spesucce.board.BoardAccess;
import it.vitalegi.spesucce.user.UserService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;

import java.time.LocalDate;

@RequestScoped
public class TransferService {

    static final int DEFAULT_PAGE_SIZE = 50;
    static final int MAX_PAGE_SIZE = 200;

    @Inject
    TransferMapper mapper;

    @Inject
    BoardAccess access;

    @Inject
    UserService userService;

    @Inject
    AccountService accountService;

    @Inject
    AuditService audit;

    public TransferPage search(long boardId, Long accountId, LocalDate from, LocalDate to, Integer page, Integer size) {
        access.requireMember(boardId);
        int pageIndex = page == null ? 0 : page;
        int pageSize = size == null ? DEFAULT_PAGE_SIZE : size;
        if (pageIndex < 0 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new BadRequestException("Paginazione non valida");
        }
        return new TransferPage(
                mapper.search(boardId, accountId, from, to, pageSize, pageIndex * pageSize),
                mapper.count(boardId, accountId, from, to), pageIndex, pageSize);
    }

    public Transfer get(long boardId, long transferId) {
        access.requireMember(boardId);
        return requireTransfer(boardId, transferId);
    }

    @Transactional
    public Transfer create(long boardId, TransferRequest request) {
        access.requireMember(boardId);
        validateAccounts(boardId, request, null);
        long id = mapper.insert(boardId, request.date(), request.fromAccountId(), request.toAccountId(),
                request.amount(), request.trimmedDescription(), userService.currentId());
        Transfer transfer = requireTransfer(boardId, id);
        audit.log(boardId, AuditEntityType.TRANSFER, id, AuditAction.CREATE, transfer);
        return transfer;
    }

    @Transactional
    public Transfer update(long boardId, long transferId, TransferRequest request) {
        access.requireMember(boardId);
        Transfer current = requireTransfer(boardId, transferId);
        validateAccounts(boardId, request, current);
        mapper.update(boardId, transferId, request.date(), request.fromAccountId(), request.toAccountId(),
                request.amount(), request.trimmedDescription(), userService.currentId());
        Transfer transfer = requireTransfer(boardId, transferId);
        audit.log(boardId, AuditEntityType.TRANSFER, transferId, AuditAction.UPDATE, transfer);
        return transfer;
    }

    @Transactional
    public void delete(long boardId, long transferId) {
        access.requireMember(boardId);
        Transfer transfer = requireTransfer(boardId, transferId);
        mapper.delete(boardId, transferId);
        audit.log(boardId, AuditEntityType.TRANSFER, transferId, AuditAction.DELETE, transfer);
    }

    /** Account della board e utilizzabili; in modifica restano ammessi quelli gia' del trasferimento. */
    private void validateAccounts(long boardId, TransferRequest request, Transfer current) {
        accountService.requireUsableAccount(boardId, request.fromAccountId(),
                current == null ? null : current.getFromAccountId());
        accountService.requireUsableAccount(boardId, request.toAccountId(),
                current == null ? null : current.getToAccountId());
    }

    private Transfer requireTransfer(long boardId, long transferId) {
        Transfer transfer = mapper.find(boardId, transferId);
        if (transfer == null) {
            throw new NotFoundException("Trasferimento non trovato");
        }
        return transfer;
    }
}
