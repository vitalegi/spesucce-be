package it.vitalegi.spesucce.board;

import it.vitalegi.spesucce.audit.AuditAction;
import it.vitalegi.spesucce.audit.AuditEntityType;
import it.vitalegi.spesucce.audit.AuditService;
import it.vitalegi.spesucce.goal.GoalService;
import it.vitalegi.spesucce.user.UserService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Map;

@RequestScoped
public class BoardService {

    @Inject
    BoardMapper mapper;

    @Inject
    BoardAccess access;

    @Inject
    UserService userService;

    @Inject
    AuditService audit;

    @Inject
    GoalService goalService;

    @Transactional
    public BoardView create(BoardRequest request) {
        long userId = userService.currentId();
        long boardId = mapper.insert(request.name().trim(), request.currency(), request.featuresOrDefault().goalsEnabled());
        mapper.insertMember(boardId, userId, BoardRole.OWNER);
        return mapper.findForUser(boardId, userId);
    }

    public List<BoardView> list() {
        return mapper.findByUser(userService.currentId());
    }

    public BoardView get(long boardId) {
        return access.requireMember(boardId);
    }

    @Transactional
    public BoardView update(long boardId, BoardRequest request) {
        access.requireOwner(boardId);
        mapper.update(boardId, request.name().trim(), request.currency());
        BoardView board = access.requireMember(boardId);
        audit.log(boardId, AuditEntityType.BOARD, boardId, AuditAction.UPDATE, snapshot(board));
        return board;
    }

    /**
     * Abilita/disabilita le funzionalita' opzionali. Disabilitarne una che ha dati richiede {@code confirmDataLoss}:
     * senza, 409 con il numero di elementi che verrebbero cancellati; con la conferma vengono cancellati.
     */
    @Transactional
    public BoardView updateFeatures(long boardId, BoardFeaturesRequest request) {
        BoardView board = access.requireOwner(boardId);
        if (board.isGoalsEnabled() && !request.goals()) {
            int goals = goalService.count(boardId);
            if (goals > 0 && !request.confirmed()) {
                throw new ClientErrorException(Response.status(Response.Status.CONFLICT)
                        .type(MediaType.APPLICATION_JSON)
                        .entity(Map.of("message", "Disabilitando gli obiettivi verranno cancellati", "goals", goals))
                        .build());
            }
            goalService.deleteAll(boardId);
        }
        mapper.setGoalsEnabled(boardId, request.goals());
        BoardView updated = access.requireMember(boardId);
        audit.log(boardId, AuditEntityType.BOARD, boardId, AuditAction.UPDATE, snapshot(updated));
        return updated;
    }

    /** Colore della board per l'utente corrente: preferenza personale, gli altri membri non la vedono (niente audit). */
    public BoardView updateColor(long boardId, String color) {
        access.requireMember(boardId);
        mapper.setColor(boardId, userService.currentId(), color);
        return access.requireMember(boardId);
    }

    @Transactional
    public void delete(long boardId) {
        access.requireOwner(boardId);
        audit.log(boardId, AuditEntityType.BOARD, boardId, AuditAction.DELETE, snapshot(access.requireMember(boardId)));
        mapper.softDelete(boardId);
    }

    /** Istantanea per l'audit log, visibile a tutti i membri: senza il colore, che e' una preferenza personale. */
    private static Map<String, Object> snapshot(BoardView board) {
        Map<String, Object> data = new java.util.LinkedHashMap<>();
        data.put("id", board.getId());
        data.put("name", board.getName());
        data.put("currency", board.getCurrency());
        data.put("role", board.getRole());
        data.put("createdAt", board.getCreatedAt());
        data.put("features", board.getFeatures());
        return data;
    }
}
