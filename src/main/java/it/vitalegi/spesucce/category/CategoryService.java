package it.vitalegi.spesucce.category;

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

    public List<Category> list(long boardId) {
        access.requireMember(boardId);
        return mapper.findByBoard(boardId);
    }

    @Transactional
    public Category create(long boardId, CategoryRequest request) {
        access.requireOwner(boardId);
        long id = mapper.insert(boardId, request.name().trim(), request.type());
        return mapper.find(boardId, id);
    }

    @Transactional
    public Category rename(long boardId, long categoryId, CategoryRenameRequest request) {
        access.requireOwner(boardId);
        requireCategory(boardId, categoryId);
        mapper.rename(boardId, categoryId, request.name().trim());
        return mapper.find(boardId, categoryId);
    }

    @Transactional
    public void delete(long boardId, long categoryId) {
        access.requireOwner(boardId);
        requireCategory(boardId, categoryId);
        if (entryMapper.existsForCategory(categoryId) || recurrenceMapper.existsForCategory(categoryId)) {
            throw new ClientErrorException("Categoria con entry: spostare o cancellare prima le entry", Response.Status.CONFLICT);
        }
        mapper.delete(boardId, categoryId);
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
