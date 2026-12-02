package it.vitalegi.spesucce.recurrence;

import it.vitalegi.spesucce.audit.AuditAction;
import it.vitalegi.spesucce.audit.AuditEntityType;
import it.vitalegi.spesucce.audit.AuditService;
import it.vitalegi.spesucce.account.AccountService;
import it.vitalegi.spesucce.board.BoardAccess;
import it.vitalegi.spesucce.category.CategoryService;
import it.vitalegi.spesucce.entry.Entry;
import it.vitalegi.spesucce.tag.TagService;
import it.vitalegi.spesucce.user.UserService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@RequestScoped
public class RecurrenceService {

    /** Ampiezza massima dell'intervallo per l'elenco delle occorrenze. */
    static final long MAX_RANGE_DAYS = 3660;

    @Inject
    RecurrenceMapper mapper;

    @Inject
    RecurrenceTags tags;

    @Inject
    BoardAccess access;

    @Inject
    UserService userService;

    @Inject
    AccountService accountService;

    @Inject
    CategoryService categoryService;

    @Inject
    TagService tagService;

    @Inject
    AuditService audit;

    public List<Recurrence> list(long boardId) {
        access.requireMember(boardId);
        return withTags(mapper.findByBoard(boardId));
    }

    public Recurrence get(long boardId, long recurrenceId) {
        access.requireMember(boardId);
        return requireRecurrence(boardId, recurrenceId);
    }

    /** Occorrenze di tutte le ricorrenze della board tra {@code from} e {@code to} inclusi. */
    public List<Entry> occurrences(long boardId, LocalDate from, LocalDate to) {
        access.requireMember(boardId);
        if (from == null || to == null) {
            throw new BadRequestException("Intervallo obbligatorio (from, to)");
        }
        if (from.isAfter(to) || ChronoUnit.DAYS.between(from, to) > MAX_RANGE_DAYS) {
            throw new BadRequestException("Intervallo non valido");
        }
        List<Entry> occurrences = mapper.occurrences(boardId, from, to);
        tags.fill(occurrences);
        return occurrences;
    }

    @Transactional
    public Recurrence create(long boardId, RecurrenceRequest request) {
        access.requireMember(boardId);
        validateReferences(boardId, request, null);
        long id = insert(boardId, request, request.startDate());
        return logged(boardId, id, AuditAction.CREATE);
    }

    /**
     * {@code ALL}: modifica tutta la serie. {@code FUTURE}: dall'occorrenza {@code from} in poi; la serie attuale si
     * chiude il giorno prima e ne nasce una nuova che parte da {@code from} (se {@code from} e' l'inizio della serie,
     * equivale ad {@code ALL}).
     */
    @Transactional
    public Recurrence update(long boardId, long recurrenceId, RecurrenceScope scope, LocalDate from,
                             RecurrenceRequest request) {
        access.requireMember(boardId);
        Recurrence current = requireRecurrence(boardId, recurrenceId);
        validateReferences(boardId, request, current);
        if (splits(current, scope, from)) {
            if (request.endDate() != null && request.endDate().isBefore(from)) {
                throw new BadRequestException("endDate precedente all'occorrenza modificata");
            }
            mapper.updateEndDate(boardId, recurrenceId, from.minusDays(1), userService.currentId());
            logged(boardId, recurrenceId, AuditAction.UPDATE);
            return logged(boardId, insert(boardId, request, from), AuditAction.CREATE);
        }
        mapper.update(boardId, recurrenceId, request.frequency(), request.startDate(), request.endDate(),
                request.accountId(), request.categoryId(), request.amount(), request.trimmedDescription(),
                userService.currentId());
        replaceTags(recurrenceId, request.tagIdsOrEmpty());
        return logged(boardId, recurrenceId, AuditAction.UPDATE);
    }

    /** {@code ALL}: elimina la serie. {@code FUTURE}: la serie finisce il giorno prima di {@code from}. */
    @Transactional
    public void delete(long boardId, long recurrenceId, RecurrenceScope scope, LocalDate from) {
        access.requireMember(boardId);
        Recurrence current = requireRecurrence(boardId, recurrenceId);
        if (splits(current, scope, from)) {
            if (current.getEndDate() == null || !current.getEndDate().isBefore(from)) {
                mapper.updateEndDate(boardId, recurrenceId, from.minusDays(1), userService.currentId());
                logged(boardId, recurrenceId, AuditAction.UPDATE);
            }
            return;
        }
        mapper.delete(boardId, recurrenceId);
        audit.log(boardId, AuditEntityType.RECURRENCE, recurrenceId, AuditAction.DELETE, current);
    }

    private Recurrence logged(long boardId, long recurrenceId, AuditAction action) {
        Recurrence recurrence = requireRecurrence(boardId, recurrenceId);
        audit.log(boardId, AuditEntityType.RECURRENCE, recurrenceId, action, recurrence);
        return recurrence;
    }

    private static boolean splits(Recurrence current, RecurrenceScope scope, LocalDate from) {
        if (scope == null || scope == RecurrenceScope.ALL) {
            return false;
        }
        if (from == null) {
            throw new BadRequestException("Data dell'occorrenza obbligatoria (from)");
        }
        return from.isAfter(current.getStartDate());
    }

    private long insert(long boardId, RecurrenceRequest request, LocalDate startDate) {
        long id = mapper.insert(boardId, request.frequency(), startDate, request.endDate(), request.accountId(),
                request.categoryId(), request.amount(), request.trimmedDescription(), userService.currentId());
        replaceTags(id, request.tagIdsOrEmpty());
        return id;
    }

    /** Account e categoria della board e utilizzabili; in modifica restano ammessi quelli gia' della serie. */
    private void validateReferences(long boardId, RecurrenceRequest request, Recurrence current) {
        accountService.requireUsableAccount(boardId, request.accountId(),
                current == null ? null : current.getAccountId());
        categoryService.requireUsableCategory(boardId, request.categoryId(),
                current == null ? null : current.getCategoryId());
        tagService.requireTags(boardId, request.tagIdsOrEmpty());
    }

    private void replaceTags(long recurrenceId, List<Long> tagIds) {
        mapper.deleteTags(recurrenceId);
        if (!tagIds.isEmpty()) {
            mapper.insertTags(recurrenceId, tagIds);
        }
    }

    private Recurrence requireRecurrence(long boardId, long recurrenceId) {
        Recurrence recurrence = mapper.find(boardId, recurrenceId);
        if (recurrence == null) {
            throw new NotFoundException("Ricorrenza non trovata");
        }
        return withTags(List.of(recurrence)).getFirst();
    }

    private List<Recurrence> withTags(List<Recurrence> recurrences) {
        Map<Long, List<Long>> byRecurrence = tags.byRecurrence(recurrences.stream().map(Recurrence::getId).toList());
        recurrences.forEach(r -> r.setTagIds(byRecurrence.getOrDefault(r.getId(), List.of())));
        return recurrences;
    }
}
