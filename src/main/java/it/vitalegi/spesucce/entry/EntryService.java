package it.vitalegi.spesucce.entry;

import it.vitalegi.spesucce.audit.AuditAction;
import it.vitalegi.spesucce.audit.AuditEntityType;
import it.vitalegi.spesucce.audit.AuditService;
import it.vitalegi.spesucce.account.AccountService;
import it.vitalegi.spesucce.board.BoardAccess;
import it.vitalegi.spesucce.category.CategoryService;
import it.vitalegi.spesucce.recurrence.RecurrenceTags;
import it.vitalegi.spesucce.tag.TagService;
import it.vitalegi.spesucce.user.UserService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RequestScoped
public class EntryService {

    static final int DEFAULT_PAGE_SIZE = 50;
    static final int MAX_PAGE_SIZE = 200;

    @Inject
    EntryMapper mapper;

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
    RecurrenceTags recurrenceTags;

    @Inject
    AuditService audit;

    public EntryPage search(long boardId, String search, Long accountId, Long categoryId, LocalDate from, LocalDate to,
                            List<Long> tagIds, String sort, String dir, Integer page, Integer size) {
        access.requireMember(boardId);
        int pageIndex = page == null ? 0 : page;
        int pageSize = size == null ? DEFAULT_PAGE_SIZE : size;
        if (pageIndex < 0 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new BadRequestException("Paginazione non valida");
        }
        EntrySearch criteria = new EntrySearch(boardId, likePattern(search), accountId, categoryId, from, to,
                tagIds == null ? List.of() : tagIds, EntrySort.orderBy(sort, dir), pageSize, pageIndex * pageSize);
        List<Entry> items = withTags(mapper.search(criteria));
        return new EntryPage(items, mapper.count(criteria), pageIndex, pageSize);
    }

    public Entry get(long boardId, long entryId) {
        access.requireMember(boardId);
        return requireEntry(boardId, entryId);
    }

    @Transactional
    public Entry create(long boardId, EntryRequest request) {
        access.requireMember(boardId);
        validateReferences(boardId, request, null);
        long entryId = mapper.insert(boardId, request.date(), request.accountId(), request.categoryId(),
                request.amount(), request.trimmedDescription(), request.cashflowMonths(), userService.currentId());
        replaceTags(entryId, request.tagIdsOrEmpty());
        Entry entry = requireEntry(boardId, entryId);
        audit.log(boardId, AuditEntityType.ENTRY, entryId, AuditAction.CREATE, entry);
        return entry;
    }

    @Transactional
    public Entry update(long boardId, long entryId, EntryRequest request) {
        access.requireMember(boardId);
        Entry current = requireEntry(boardId, entryId);
        validateReferences(boardId, request, current);
        mapper.update(boardId, entryId, request.date(), request.accountId(), request.categoryId(),
                request.amount(), request.trimmedDescription(), request.cashflowMonths(), userService.currentId());
        replaceTags(entryId, request.tagIdsOrEmpty());
        Entry entry = requireEntry(boardId, entryId);
        audit.log(boardId, AuditEntityType.ENTRY, entryId, AuditAction.UPDATE, entry);
        return entry;
    }

    @Transactional
    public void delete(long boardId, long entryId) {
        access.requireMember(boardId);
        Entry entry = requireEntry(boardId, entryId);
        mapper.delete(boardId, entryId);
        audit.log(boardId, AuditEntityType.ENTRY, entryId, AuditAction.DELETE, entry);
    }

    /** Elimina tutte le entry indicate, oppure nessuna se anche una sola non appartiene alla board. */
    @Transactional
    public BulkResult bulkDelete(long boardId, BulkDeleteRequest request) {
        access.requireMember(boardId);
        List<Long> ids = request.entryIds().stream().distinct().toList();
        requireAllInBoard(boardId, ids);
        List<Entry> deleted = ids.stream().map(id -> requireEntry(boardId, id)).toList();
        BulkResult result = new BulkResult(mapper.deleteAll(boardId, ids));
        deleted.forEach(e -> audit.log(boardId, AuditEntityType.ENTRY, e.getId(), AuditAction.DELETE, e));
        return result;
    }

    /**
     * Modifica tutte le entry indicate, oppure nessuna: account, categoria, descrizione, tag aggiunti e tolti (gli altri
     * tag di ciascuna entry restano).
     */
    @Transactional
    public BulkResult bulkUpdate(long boardId, BulkUpdateRequest request) {
        access.requireMember(boardId);
        List<Long> ids = request.entryIds().stream().distinct().toList();
        requireAllInBoard(boardId, ids);
        if (request.accountId() != null) {
            accountService.requireUsableAccount(boardId, request.accountId());
        }
        if (request.categoryId() != null) {
            categoryService.requireUsableCategory(boardId, request.categoryId());
        }
        tagService.requireTags(boardId, request.addTagIdsOrEmpty());
        tagService.requireTags(boardId, request.removeTagIdsOrEmpty());
        BulkResult result = new BulkResult(mapper.updateAll(boardId, ids, request.accountId(),
                request.categoryId(), request.changesDescription(), request.trimmedDescription(),
                userService.currentId()));
        if (!request.addTagIdsOrEmpty().isEmpty()) {
            mapper.addTagsToAll(ids, request.addTagIdsOrEmpty());
        }
        if (!request.removeTagIdsOrEmpty().isEmpty()) {
            mapper.removeTagsFromAll(ids, request.removeTagIdsOrEmpty());
        }
        ids.forEach(id -> audit.log(boardId, AuditEntityType.ENTRY, id, AuditAction.UPDATE,
                requireEntry(boardId, id)));
        return result;
    }

    private void requireAllInBoard(long boardId, List<Long> ids) {
        if (mapper.countInBoard(boardId, ids) != ids.size()) {
            throw new NotFoundException("Entry non trovata");
        }
    }

    /** Account e categoria della board e utilizzabili; in modifica restano ammessi quelli gia' della entry. */
    private void validateReferences(long boardId, EntryRequest request, Entry current) {
        accountService.requireUsableAccount(boardId, request.accountId(),
                current == null ? null : current.getAccountId());
        categoryService.requireUsableCategory(boardId, request.categoryId(),
                current == null ? null : current.getCategoryId());
        tagService.requireTags(boardId, request.tagIdsOrEmpty());
    }

    private void replaceTags(long entryId, List<Long> tagIds) {
        mapper.deleteTags(entryId);
        if (!tagIds.isEmpty()) {
            mapper.insertTags(entryId, tagIds);
        }
    }

    Entry requireEntry(long boardId, long entryId) {
        Entry entry = mapper.find(boardId, entryId);
        if (entry == null) {
            throw new NotFoundException("Entry non trovata");
        }
        return withTags(List.of(entry)).getFirst();
    }

    private List<Entry> withTags(List<Entry> entries) {
        List<Long> entryIds = entries.stream().map(Entry::getId).filter(Objects::nonNull).toList();
        Map<Long, List<Long>> tagsByEntry = entryIds.isEmpty() ? Map.of() : mapper.findTags(entryIds).stream()
                .collect(Collectors.groupingBy(EntryTag::getEntryId,
                        Collectors.mapping(EntryTag::getTagId, Collectors.toList())));
        entries.stream().filter(e -> e.getId() != null)
                .forEach(e -> e.setTagIds(tagsByEntry.getOrDefault(e.getId(), List.of())));
        recurrenceTags.fill(entries.stream().filter(e -> e.getId() == null).toList());
        return entries;
    }

    static String likePattern(String search) {
        if (search == null || search.isBlank()) {
            return null;
        }
        String escaped = search.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
