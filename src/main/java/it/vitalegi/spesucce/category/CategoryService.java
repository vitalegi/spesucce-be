package it.vitalegi.spesucce.category;

import it.vitalegi.spesucce.audit.AuditAction;
import it.vitalegi.spesucce.audit.AuditEntityType;
import it.vitalegi.spesucce.audit.AuditService;
import it.vitalegi.spesucce.board.BoardAccess;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import it.vitalegi.spesucce.entry.EntryMapper;
import it.vitalegi.spesucce.recurrence.RecurrenceMapper;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;

import java.util.List;

@RequestScoped
public class CategoryService {

    @Inject
    CategoryMapper mapper;

    @Inject
    BoardAccess access;

    @Inject
    EntryMapper entryMapper;

    @Inject
    RecurrenceMapper recurrenceMapper;

    @Inject
    AuditService audit;

    public List<Category> list(long boardId) {
        access.requireMember(boardId);
        return mapper.findByBoard(boardId);
    }

    @Transactional
    public Category create(long boardId, CategoryRequest request) {
        access.requireOwner(boardId);
        long id = mapper.insert(boardId, request.name().trim(), request.type());
        Category category = mapper.find(boardId, id);
        audit.log(boardId, AuditEntityType.CATEGORY, id, AuditAction.CREATE, category);
        return category;
    }

    @Transactional
    public Category rename(long boardId, long categoryId, CategoryRenameRequest request) {
        access.requireOwner(boardId);
        requireCategory(boardId, categoryId);
        mapper.rename(boardId, categoryId, request.name().trim());
        Category category = mapper.find(boardId, categoryId);
        audit.log(boardId, AuditEntityType.CATEGORY, categoryId, AuditAction.UPDATE, category);
        return category;
    }

    @Transactional
    public void delete(long boardId, long categoryId) {
        access.requireOwner(boardId);
        Category category = requireCategory(boardId, categoryId);
        if (entryMapper.existsForCategory(categoryId) || recurrenceMapper.existsForCategory(categoryId)) {
            throw new ClientErrorException("Categoria con entry: spostare o cancellare prima le entry", Response.Status.CONFLICT);
        }
        mapper.delete(boardId, categoryId);
        audit.log(boardId, AuditEntityType.CATEGORY, categoryId, AuditAction.DELETE, category);
    }

    @Transactional
    public Category archive(long boardId, long categoryId, boolean archived) {
        access.requireOwner(boardId);
        requireCategory(boardId, categoryId);
        mapper.setArchived(boardId, categoryId, archived);
        Category category = mapper.find(boardId, categoryId);
        audit.log(boardId, AuditEntityType.CATEGORY, categoryId, AuditAction.UPDATE, category);
        return category;
    }

    /** Categoria utilizzabile in un'operazione nuova: della board (404) e non archiviata (409). */
    public Category requireUsableCategory(long boardId, long categoryId) {
        Category category = requireCategory(boardId, categoryId);
        if (category.isArchived()) {
            throw new ClientErrorException("La categoria " + category.getName() + " e' archiviata",
                    Response.Status.CONFLICT);
        }
        return category;
    }

    /** Come {@link #requireUsableCategory}, ma la categoria gia' usata dall'elemento modificato resta ammessa. */
    public Category requireUsableCategory(long boardId, long categoryId, Long currentCategoryId) {
        return Long.valueOf(categoryId).equals(currentCategoryId)
                ? requireCategory(boardId, categoryId)
                : requireUsableCategory(boardId, categoryId);
    }

    /** Categoria della board, o 404 se non esiste o appartiene a un'altra board. */
    public Category requireCategory(long boardId, long categoryId) {
        Category category = mapper.find(boardId, categoryId);
        if (category == null) {
            throw new NotFoundException("Categoria non trovata");
        }
        return category;
    }
}
