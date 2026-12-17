package it.vitalegi.spesucce.account;

import it.vitalegi.spesucce.audit.AuditAction;
import it.vitalegi.spesucce.audit.AuditEntityType;
import it.vitalegi.spesucce.audit.AuditService;
import it.vitalegi.spesucce.board.BoardAccess;
import it.vitalegi.spesucce.user.UserService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import it.vitalegi.spesucce.entry.EntryMapper;
import it.vitalegi.spesucce.recurrence.RecurrenceMapper;
import it.vitalegi.spesucce.transfer.TransferMapper;
import it.vitalegi.spesucce.transfer.TransferRecurrenceMapper;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;

import java.time.LocalDate;
import java.util.List;

@RequestScoped
public class AccountService {

    @Inject
    AccountMapper mapper;

    @Inject
    BoardAccess access;

    @Inject
    EntryMapper entryMapper;

    @Inject
    TransferMapper transferMapper;

    @Inject
    RecurrenceMapper recurrenceMapper;

    @Inject
    TransferRecurrenceMapper transferRecurrenceMapper;

    @Inject
    UserService userService;

    @Inject
    AuditService audit;

    public List<Account> list(long boardId) {
        access.requireMember(boardId);
        return mapper.findByBoard(boardId);
    }

    @Transactional
    public Account create(long boardId, AccountRequest request) {
        access.requireOwner(boardId);
        long id = mapper.insert(boardId, request.name().trim(), request.initialBalanceOrZero());
        Account account = mapper.find(boardId, id);
        audit.log(boardId, AuditEntityType.ACCOUNT, id, AuditAction.CREATE, account);
        return account;
    }

    @Transactional
    public Account update(long boardId, long accountId, AccountRequest request) {
        access.requireOwner(boardId);
        requireAccount(boardId, accountId);
        mapper.update(boardId, accountId, request.name().trim(), request.initialBalanceOrZero());
        Account account = mapper.find(boardId, accountId);
        audit.log(boardId, AuditEntityType.ACCOUNT, accountId, AuditAction.UPDATE, account);
        return account;
    }

    @Transactional
    public void delete(long boardId, long accountId) {
        access.requireOwner(boardId);
        Account account = requireAccount(boardId, accountId);
        if (entryMapper.existsForAccount(accountId) || transferMapper.existsForAccount(accountId)
                || recurrenceMapper.existsForAccount(accountId)
                || transferRecurrenceMapper.existsForAccount(accountId)) {
            throw new ClientErrorException("Account con movimenti: non cancellabile", Response.Status.CONFLICT);
        }
        mapper.delete(boardId, accountId);
        audit.log(boardId, AuditEntityType.ACCOUNT, accountId, AuditAction.DELETE, account);
    }

    /**
     * Chiude l'account dalla data indicata (default oggi): non si potra' usare in operazioni nuove e non e' piu' il
     * preferito di nessuno. Rifiutata (409) se ha ricorrenze (di entry o di trasferimenti) che generano ancora occorrenze dopo la chiusura.
     */
    @Transactional
    public Account close(long boardId, long accountId, CloseAccountRequest request) {
        access.requireOwner(boardId);
        requireAccount(boardId, accountId);
        LocalDate closedAt = request == null || request.closedAt() == null ? LocalDate.now() : request.closedAt();
        if (recurrenceMapper.existsActiveForAccountAfter(accountId, closedAt)
                || transferRecurrenceMapper.existsActiveForAccountAfter(accountId, closedAt)) {
            throw new ClientErrorException("L'account ha ricorrenze attive dopo la data di chiusura: terminarle o"
                    + " spostarle prima di chiuderlo", Response.Status.CONFLICT);
        }
        mapper.setClosedAt(boardId, accountId, closedAt);
        mapper.deleteFavouritesOf(accountId);
        Account account = mapper.find(boardId, accountId);
        audit.log(boardId, AuditEntityType.ACCOUNT, accountId, AuditAction.UPDATE, account);
        return account;
    }

    @Transactional
    public Account reopen(long boardId, long accountId) {
        access.requireOwner(boardId);
        requireAccount(boardId, accountId);
        mapper.setClosedAt(boardId, accountId, null);
        Account account = mapper.find(boardId, accountId);
        audit.log(boardId, AuditEntityType.ACCOUNT, accountId, AuditAction.UPDATE, account);
        return account;
    }

    public FavouriteAccountDto getFavourite(long boardId) {
        access.requireMember(boardId);
        return new FavouriteAccountDto(mapper.findFavourite(boardId, userService.currentId()));
    }

    @Transactional
    public FavouriteAccountDto setFavourite(long boardId, FavouriteAccountDto request) {
        access.requireMember(boardId);
        long userId = userService.currentId();
        if (request == null || request.accountId() == null) {
            mapper.deleteFavourite(boardId, userId);
        } else {
            requireUsableAccount(boardId, request.accountId());
            mapper.upsertFavourite(boardId, userId, request.accountId());
        }
        return new FavouriteAccountDto(mapper.findFavourite(boardId, userId));
    }

    /** Account utilizzabile in un'operazione nuova: della board (404) e non chiuso (409). */
    public Account requireUsableAccount(long boardId, long accountId) {
        Account account = requireAccount(boardId, accountId);
        if (account.getClosedAt() != null) {
            throw new ClientErrorException("L'account " + account.getName() + " e' chiuso", Response.Status.CONFLICT);
        }
        return account;
    }

    /** Come {@link #requireUsableAccount}, ma un account gia' usato dall'elemento modificato resta ammesso. */
    public Account requireUsableAccount(long boardId, long accountId, Long currentAccountId) {
        return Long.valueOf(accountId).equals(currentAccountId)
                ? requireAccount(boardId, accountId)
                : requireUsableAccount(boardId, accountId);
    }

    /** Account della board, o 404 se non esiste o appartiene a un'altra board. */
    public Account requireAccount(long boardId, long accountId) {
        Account account = mapper.find(boardId, accountId);
        if (account == null) {
            throw new NotFoundException("Account non trovato");
        }
        return account;
    }
}
