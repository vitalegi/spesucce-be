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
        audit.log(boardId, AuditEntityType.BOARD, boardId, AuditAction.UPDATE, board);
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
        audit.log(boardId, AuditEntityType.BOARD, boardId, AuditAction.UPDATE, updated);
        return updated;
    }

    @Transactional
    public void delete(long boardId) {
        access.requireOwner(boardId);
        audit.log(boardId, AuditEntityType.BOARD, boardId, AuditAction.DELETE, access.requireMember(boardId));
        mapper.softDelete(boardId);
    }
}
