package it.vitalegi.spesucce.board;

import it.vitalegi.spesucce.audit.AuditAction;
import it.vitalegi.spesucce.audit.AuditEntityType;
import it.vitalegi.spesucce.audit.AuditService;
import it.vitalegi.spesucce.user.UserService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;

@RequestScoped
public class MemberService {

    static final Duration INVITE_VALIDITY = Duration.ofDays(7);

    private static final SecureRandom RANDOM = new SecureRandom();

    @Inject
    MemberMapper mapper;

    @Inject
    BoardMapper boardMapper;

    @Inject
    BoardAccess access;

    @Inject
    UserService userService;

    @Inject
    AuditService audit;

    @Transactional
    public InviteDto createInvite(long boardId) {
        access.requireOwner(boardId);
        String token = newToken();
        OffsetDateTime expiresAt = OffsetDateTime.now().plus(INVITE_VALIDITY);
        mapper.insertInvite(boardId, token, userService.currentId(), expiresAt);
        return new InviteDto(token, expiresAt);
    }

    /**
     * Accetta un invito monouso. Se l'utente e' gia' membro, l'invito non viene consumato.
     */
    @Transactional
    public BoardView accept(String token) {
        long userId = userService.currentId();
        BoardInvite invite = mapper.findActiveBoardInviteForUpdate(token);
        if (invite == null) {
            throw new NotFoundException("Invito non trovato");
        }
        if (mapper.findRole(invite.getBoardId(), userId) != null) {
            return boardMapper.findForUser(invite.getBoardId(), userId);
        }
        if (invite.getAcceptedAt() != null || invite.getExpiresAt().isBefore(OffsetDateTime.now())) {
            throw new ClientErrorException("Invito scaduto o gia' utilizzato", Response.Status.GONE);
        }
        boardMapper.insertMember(invite.getBoardId(), userId, BoardRole.MEMBER);
        mapper.markAccepted(invite.getId(), userId);
        audit.log(invite.getBoardId(), AuditEntityType.MEMBER, userId, AuditAction.CREATE,
                java.util.Map.of("userId", userId, "username", String.valueOf(userService.current().getUsername()),
                        "role", BoardRole.MEMBER));
        return boardMapper.findForUser(invite.getBoardId(), userId);
    }

    public List<BoardMemberView> list(long boardId) {
        access.requireMember(boardId);
        return mapper.findByBoard(boardId);
    }

    /** Rimuove un membro: account ed entry della board restano invariati. */
    @Transactional
    public void remove(long boardId, long userId) {
        access.requireOwner(boardId);
        BoardRole role = mapper.findRole(boardId, userId);
        if (role == null) {
            throw new NotFoundException("Membro non trovato");
        }
        if (role == BoardRole.OWNER) {
            throw new ClientErrorException("L'owner non puo' essere rimosso", Response.Status.CONFLICT);
        }
        mapper.delete(boardId, userId);
        audit.log(boardId, AuditEntityType.MEMBER, userId, AuditAction.DELETE,
                java.util.Map.of("userId", userId, "role", role));
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
