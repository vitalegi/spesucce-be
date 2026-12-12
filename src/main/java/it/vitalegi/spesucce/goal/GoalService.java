package it.vitalegi.spesucce.goal;

import it.vitalegi.spesucce.audit.AuditAction;
import it.vitalegi.spesucce.audit.AuditEntityType;
import it.vitalegi.spesucce.audit.AuditService;
import it.vitalegi.spesucce.account.Account;
import it.vitalegi.spesucce.account.AccountMapper;
import it.vitalegi.spesucce.board.BoardAccess;
import it.vitalegi.spesucce.board.BoardView;
import it.vitalegi.spesucce.category.Category;
import it.vitalegi.spesucce.category.CategoryService;
import it.vitalegi.spesucce.category.CategoryType;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ClientErrorException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RequestScoped
public class GoalService {

    static final BigDecimal HUNDRED = new BigDecimal("100");
    static final BigDecimal TOLERANCE = new BigDecimal("0.01");

    @Inject
    GoalMapper mapper;

    @Inject
    BoardAccess access;

    @Inject
    AccountMapper accountMapper;

    @Inject
    CategoryService categoryService;

    @Inject
    AuditService audit;

    public List<Goal> list(long boardId) {
        requireMember(boardId);
        return withShares(boardId, mapper.findByBoard(boardId));
    }

    public Goal get(long boardId, long goalId) {
        requireMember(boardId);
        return requireGoal(boardId, goalId);
    }

    /** Obiettivo che vale alla data per la categoria indicata (o solo globale), null se nessuno. */
    public Goal applicable(long boardId, LocalDate date, Long categoryId) {
        requireMember(boardId);
        if (date == null) {
            throw new BadRequestException("Data obbligatoria");
        }
        Goal goal = mapper.findApplicable(boardId, date, categoryId);
        return goal == null ? null : withShares(boardId, List.of(goal)).getFirst();
    }

    /**
     * Stato del periodo (date opzionali) e saldo cumulato su tutta la storia della board, indipendente dal periodo:
     * tutte le entry e i trasferimenti, anche con data futura, e le occorrenze delle ricorrenze fino a oggi.
     */
    public GoalStatus status(long boardId, LocalDate from, LocalDate to) {
        requireMember(boardId);
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("from successiva a to");
        }
        return new GoalStatus(from, to, mapper.uncoveredExpense(boardId, from, to),
                mapper.statusByAccount(boardId, from, to), mapper.statusByAccount(boardId, null, null));
    }

    @Transactional
    public Goal create(long boardId, GoalRequest request) {
        requireOwner(boardId);
        validate(boardId, request, null);
        long id = mapper.insert(boardId, request.categoryId(), request.validFrom(), request.validTo());
        saveShares(id, request);
        Goal goal = requireGoal(boardId, id);
        audit.log(boardId, AuditEntityType.GOAL, id, AuditAction.CREATE, goal);
        return goal;
    }

    @Transactional
    public Goal update(long boardId, long goalId, GoalRequest request) {
        requireOwner(boardId);
        requireGoal(boardId, goalId);
        validate(boardId, request, goalId);
        mapper.update(boardId, goalId, request.categoryId(), request.validFrom(), request.validTo());
        mapper.deleteShares(goalId);
        saveShares(goalId, request);
        Goal goal = requireGoal(boardId, goalId);
        audit.log(boardId, AuditEntityType.GOAL, goalId, AuditAction.UPDATE, goal);
        return goal;
    }

    @Transactional
    public void delete(long boardId, long goalId) {
        requireOwner(boardId);
        Goal goal = requireGoal(boardId, goalId);
        mapper.delete(boardId, goalId);
        audit.log(boardId, AuditEntityType.GOAL, goalId, AuditAction.DELETE, goal);
    }

    /** Cancella tutti gli obiettivi della board (disattivazione della funzionalita', BE-24), con audit. */
    @Transactional
    public int deleteAll(long boardId) {
        List<Goal> goals = withShares(boardId, mapper.findByBoard(boardId));
        for (Goal goal : goals) {
            mapper.delete(boardId, goal.getId());
            audit.log(boardId, AuditEntityType.GOAL, goal.getId(), AuditAction.DELETE, goal);
        }
        return goals.size();
    }

    public int count(long boardId) {
        return mapper.findByBoard(boardId).size();
    }

    /** Con gli obiettivi disabilitati sulla board, i loro endpoint rispondono 404. */
    private BoardView requireMember(long boardId) {
        return requireGoalsEnabled(access.requireMember(boardId));
    }

    private BoardView requireOwner(long boardId) {
        return requireGoalsEnabled(access.requireOwner(boardId));
    }

    private static BoardView requireGoalsEnabled(BoardView board) {
        if (!board.isGoalsEnabled()) {
            throw new NotFoundException("Obiettivi non abilitati su questa board");
        }
        return board;
    }

    private void validate(long boardId, GoalRequest request, Long goalId) {
        if (request.categoryId() != null) {
            Category category = categoryService.requireCategory(boardId, request.categoryId());
            if (category.getType() != CategoryType.EXPENSE) {
                throw new BadRequestException("Gli obiettivi valgono solo per categorie di uscita");
            }
        }
        validateShares(boardId, request.shares());
        mapper.lockBoard(boardId);
        if (mapper.existsConflict(boardId, request.categoryId(), request.validFrom(), request.validTo(), goalId)) {
            throw new ClientErrorException(request.isDefault()
                    ? "Esiste gia' un obiettivo di default per questo ambito"
                    : "L'intervallo si sovrappone a un altro obiettivo dello stesso ambito",
                    Response.Status.CONFLICT);
        }
    }

    /** Una quota per ogni account della board (nessun duplicato, nessun account estraneo), somma 100%. */
    private void validateShares(long boardId, List<GoalRequest.Share> shares) {
        Set<Long> boardAccounts = accountMapper.findByBoard(boardId).stream().map(Account::getId)
                .collect(Collectors.toSet());
        Set<Long> seen = new HashSet<>();
        for (GoalRequest.Share share : shares) {
            if (!boardAccounts.contains(share.accountId())) {
                throw new NotFoundException("Account non trovato");
            }
            if (!seen.add(share.accountId())) {
                throw new BadRequestException("Quota duplicata per lo stesso account");
            }
        }
        if (!seen.equals(boardAccounts)) {
            throw new BadRequestException("Serve una quota per ogni account della board");
        }
        BigDecimal total = shares.stream().map(GoalRequest.Share::percentage).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.subtract(HUNDRED).abs().compareTo(TOLERANCE) > 0) {
            throw new BadRequestException("La somma delle quote deve essere 100%");
        }
    }

    private void saveShares(long goalId, GoalRequest request) {
        request.shares().forEach(s -> mapper.insertShare(goalId, s.accountId(), s.percentage()));
    }

    private Goal requireGoal(long boardId, long goalId) {
        Goal goal = mapper.find(boardId, goalId);
        if (goal == null) {
            throw new NotFoundException("Obiettivo non trovato");
        }
        return withShares(boardId, List.of(goal)).getFirst();
    }

    private List<Goal> withShares(long boardId, List<Goal> goals) {
        if (goals.isEmpty()) {
            return goals;
        }
        Map<Long, List<GoalShare>> byGoal = mapper.findShares(boardId, goals.stream().map(Goal::getId).toList())
                .stream().collect(Collectors.groupingBy(GoalShare::getGoalId));
        goals.forEach(g -> g.setShares(byGoal.getOrDefault(g.getId(), List.of())));
        return goals;
    }
}
