package it.vitalegi.spesucce.csv;

import it.vitalegi.spesucce.account.Account;
import it.vitalegi.spesucce.account.AccountMapper;
import it.vitalegi.spesucce.audit.AuditAction;
import it.vitalegi.spesucce.audit.AuditEntityType;
import it.vitalegi.spesucce.audit.AuditService;
import it.vitalegi.spesucce.board.BoardAccess;
import it.vitalegi.spesucce.board.BoardView;
import it.vitalegi.spesucce.category.Category;
import it.vitalegi.spesucce.category.CategoryMapper;
import it.vitalegi.spesucce.category.CategoryType;
import it.vitalegi.spesucce.entry.EntryRequest;
import it.vitalegi.spesucce.entry.EntryService;
import it.vitalegi.spesucce.tag.Tag;
import it.vitalegi.spesucce.tag.TagMapper;
import it.vitalegi.spesucce.transfer.TransferRequest;
import it.vitalegi.spesucce.transfer.TransferService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RequestScoped
public class CsvService {

    @Inject
    CsvMapper mapper;

    @Inject
    BoardAccess access;

    @Inject
    AccountMapper accountMapper;

    @Inject
    CategoryMapper categoryMapper;

    @Inject
    TagMapper tagMapper;

    @Inject
    EntryService entryService;

    @Inject
    TransferService transferService;

    @Inject
    AuditService audit;

    public String exportEntries(long boardId) {
        access.requireMember(boardId);
        StringBuilder csv = line(new StringBuilder(), SpesucceFormat.ENTRY_HEADER);
        for (EntryExportRow r : mapper.exportEntries(boardId)) {
            line(csv, java.util.Arrays.asList(r.getDate().toString(), r.getAccount(), r.getCategory(),
                    r.getType().name(), Amounts.format(r.getAmount()), r.getDescription(), r.getTags(),
                    r.getCashflowMonths() == null ? "" : r.getCashflowMonths().toString()));
        }
        return csv.toString();
    }

    public String exportTransfers(long boardId) {
        access.requireMember(boardId);
        StringBuilder csv = line(new StringBuilder(), SpesucceFormat.TRANSFER_HEADER);
        for (TransferExportRow r : mapper.exportTransfers(boardId)) {
            line(csv, java.util.Arrays.asList(r.getDate().toString(), r.getFromAccount(), r.getToAccount(),
                    Amounts.format(r.getAmount()), r.getDescription()));
        }
        return csv.toString();
    }

    /**
     * Importa tutte le righe o nessuna: con anche un solo errore risponde 400 con l'elenco delle righe errate.
     * Account, categorie (per nome e tipo) e tag mancanti vengono creati; i nomi si confrontano senza maiuscole.
     */
    @Transactional
    public ImportResult importText(long boardId, ImportFormat format, String text) {
        BoardView board = access.requireOwner(boardId);
        ParsedImport parsed = format.parse(text, board.getCurrency());
        if (!parsed.errors().isEmpty()) {
            throw new ImportException(parsed.errors());
        }
        List<LineMessage> unusable = unusableReferences(boardId, parsed.rows());
        if (!unusable.isEmpty()) {
            throw new ImportException(unusable);
        }
        References refs = new References(boardId);
        int entries = 0;
        int transfers = 0;
        for (ImportRow row : parsed.rows()) {
            switch (row) {
                case ImportRow.EntryRow e -> {
                    entryService.create(boardId, new EntryRequest(e.date(), refs.account(e.account()),
                            refs.category(e.category(), e.type()), e.amount(), e.description(),
                            e.tags().stream().map(refs::tag).toList(), e.cashflowMonths()));
                    entries++;
                }
                case ImportRow.TransferRow t -> {
                    transferService.create(boardId, new TransferRequest(t.date(), refs.account(t.fromAccount()),
                            refs.account(t.toAccount()), t.amount(), t.description()));
                    transfers++;
                }
            }
        }
        return new ImportResult(entries, transfers, refs.createdAccounts, refs.createdCategories, refs.createdTags,
                parsed.skipped());
    }

    /** Righe che usano un account chiuso o una categoria archiviata (confronto per nome senza maiuscole). */
    private List<LineMessage> unusableReferences(long boardId, List<ImportRow> rows) {
        java.util.Set<String> closed = new java.util.HashSet<>();
        accountMapper.findByBoard(boardId).stream().filter(a -> a.getClosedAt() != null)
                .forEach(a -> closed.add(key(a.getName())));
        java.util.Set<String> archived = new java.util.HashSet<>();
        categoryMapper.findByBoard(boardId).stream().filter(Category::isArchived)
                .forEach(c -> archived.add(c.getType() + ":" + key(c.getName())));
        List<LineMessage> errors = new java.util.ArrayList<>();
        for (ImportRow row : rows) {
            List<String> accounts = switch (row) {
                case ImportRow.EntryRow e -> List.of(e.account());
                case ImportRow.TransferRow t -> List.of(t.fromAccount(), t.toAccount());
            };
            for (String account : accounts) {
                if (closed.contains(key(account))) {
                    errors.add(new LineMessage(row.line(), "Account chiuso: " + account));
                }
            }
            if (row instanceof ImportRow.EntryRow e && archived.contains(e.type() + ":" + key(e.category()))) {
                errors.add(new LineMessage(row.line(), "Categoria archiviata: " + e.category()));
            }
        }
        return errors;
    }

    private static StringBuilder line(StringBuilder csv, List<String> fields) {
        return csv.append(CsvParser.format(fields, SpesucceFormat.SEPARATOR)).append("\r\n");
    }

    private static String key(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    /** Riferimenti della board per nome, creati (e registrati nell'audit log) quando mancano. */
    private class References {
        final long boardId;
        final Map<String, Long> accounts = new HashMap<>();
        final Map<String, Long> categories = new HashMap<>();
        final Map<String, Long> tags = new HashMap<>();
        int createdAccounts;
        int createdCategories;
        int createdTags;

        References(long boardId) {
            this.boardId = boardId;
            accountMapper.findByBoard(boardId).forEach(a -> accounts.put(key(a.getName()), a.getId()));
            categoryMapper.findByBoard(boardId)
                    .forEach(c -> categories.put(c.getType() + ":" + key(c.getName()), c.getId()));
            tagMapper.findByBoard(boardId).forEach(t -> tags.put(key(t.getName()), t.getId()));
        }

        long account(String name) {
            return accounts.computeIfAbsent(key(name), k -> {
                long id = accountMapper.insert(boardId, name.trim(), BigDecimal.ZERO);
                Account account = accountMapper.find(boardId, id);
                audit.log(boardId, AuditEntityType.ACCOUNT, id, AuditAction.CREATE, account);
                createdAccounts++;
                return id;
            });
        }

        long category(String name, CategoryType type) {
            return categories.computeIfAbsent(type + ":" + key(name), k -> {
                long id = categoryMapper.insert(boardId, name.trim(), type);
                Category category = categoryMapper.find(boardId, id);
                audit.log(boardId, AuditEntityType.CATEGORY, id, AuditAction.CREATE, category);
                createdCategories++;
                return id;
            });
        }

        long tag(String name) {
            return tags.computeIfAbsent(key(name), k -> {
                long id = tagMapper.insert(boardId, name.trim());
                Tag tag = tagMapper.find(boardId, id);
                audit.log(boardId, AuditEntityType.TAG, id, AuditAction.CREATE, tag);
                createdTags++;
                return id;
            });
        }
    }
}
