package it.vitalegi.spesucce.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.vitalegi.spesucce.board.BoardAccess;
import it.vitalegi.spesucce.user.UserService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;

@RequestScoped
public class AuditService {

    static final int DEFAULT_PAGE_SIZE = 50;
    static final int MAX_PAGE_SIZE = 200;

    @Inject
    AuditMapper mapper;

    @Inject
    BoardAccess access;

    @Inject
    UserService userService;

    @Inject
    ObjectMapper json;

    /** Registra una modifica dell'utente corrente; va chiamato dentro la transazione della modifica. */
    public void log(long boardId, AuditEntityType type, long entityId, AuditAction action, Object snapshot) {
        mapper.insert(boardId, userService.currentId(), type, entityId, action, toJson(snapshot));
    }

    public AuditPage search(long boardId, AuditEntityType type, Long entityId, AuditAction action, Integer page,
                            Integer size) {
        access.requireMember(boardId);
        int pageIndex = page == null ? 0 : page;
        int pageSize = size == null ? DEFAULT_PAGE_SIZE : size;
        if (pageIndex < 0 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new BadRequestException("Paginazione non valida");
        }
        return new AuditPage(mapper.search(boardId, type, entityId, action, pageSize, pageIndex * pageSize),
                mapper.count(boardId, type, entityId, action), pageIndex, pageSize);
    }

    private String toJson(Object snapshot) {
        try {
            return json.writeValueAsString(snapshot);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Istantanea non serializzabile per l'audit log", e);
        }
    }
}
