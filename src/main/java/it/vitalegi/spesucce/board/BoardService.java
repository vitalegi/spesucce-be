package it.vitalegi.spesucce.board;

import it.vitalegi.spesucce.audit.AuditAction;
import it.vitalegi.spesucce.audit.AuditEntityType;
import it.vitalegi.spesucce.audit.AuditService;
import it.vitalegi.spesucce.user.UserService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;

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

    @Transactional
    public BoardView create(BoardRequest request) {
        long userId = userService.currentId();
        long boardId = mapper.insert(request.name().trim(), request.currency());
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

    @Transactional
    public void delete(long boardId) {
        access.requireOwner(boardId);
        audit.log(boardId, AuditEntityType.BOARD, boardId, AuditAction.DELETE, access.requireMember(boardId));
        mapper.softDelete(boardId);
    }
}
