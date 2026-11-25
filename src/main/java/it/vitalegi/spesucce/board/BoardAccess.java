package it.vitalegi.spesucce.board;

import it.vitalegi.spesucce.user.UserService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;

/**
 * Controlli di accesso alle board per l'utente corrente.
 * Chi non e' membro riceve 404 (la board "non esiste" per lui); un member su un'azione da owner riceve 403.
 */
@RequestScoped
public class BoardAccess {

    @Inject
    BoardMapper mapper;

    @Inject
    UserService userService;

    public BoardView requireMember(long boardId) {
        BoardView board = mapper.findForUser(boardId, userService.currentId());
        if (board == null) {
            throw new NotFoundException("Board non trovata");
        }
        return board;
    }

    public BoardView requireOwner(long boardId) {
        BoardView board = requireMember(boardId);
        if (board.getRole() != BoardRole.OWNER) {
            throw new ForbiddenException("Operazione riservata all'owner della board");
        }
        return board;
    }
}
