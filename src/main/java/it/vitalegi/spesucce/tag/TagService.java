package it.vitalegi.spesucce.tag;

import it.vitalegi.spesucce.audit.AuditAction;
import it.vitalegi.spesucce.audit.AuditEntityType;
import it.vitalegi.spesucce.audit.AuditService;
import it.vitalegi.spesucce.board.BoardAccess;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;

import java.util.Collection;
import java.util.List;

@RequestScoped
public class TagService {

    @Inject
    TagMapper mapper;

    @Inject
    BoardAccess access;

    @Inject
    AuditService audit;

    public List<Tag> list(long boardId) {
        access.requireMember(boardId);
        return mapper.findByBoard(boardId);
    }

    @Transactional
    public Tag create(long boardId, TagRequest request) {
        access.requireOwner(boardId);
        long id = mapper.insert(boardId, request.name().trim());
        Tag tag = mapper.find(boardId, id);
        audit.log(boardId, AuditEntityType.TAG, id, AuditAction.CREATE, tag);
        return tag;
    }

    @Transactional
    public Tag rename(long boardId, long tagId, TagRequest request) {
        access.requireOwner(boardId);
        requireTag(boardId, tagId);
        mapper.rename(boardId, tagId, request.name().trim());
        Tag tag = mapper.find(boardId, tagId);
        audit.log(boardId, AuditEntityType.TAG, tagId, AuditAction.UPDATE, tag);
        return tag;
    }

    /** Elimina il tag: viene rimosso anche dalle entry che lo usano. */
    @Transactional
    public void delete(long boardId, long tagId) {
        access.requireOwner(boardId);
        Tag tag = requireTag(boardId, tagId);
        mapper.delete(boardId, tagId);
        audit.log(boardId, AuditEntityType.TAG, tagId, AuditAction.DELETE, tag);
    }

    public Tag requireTag(long boardId, long tagId) {
        Tag tag = mapper.find(boardId, tagId);
        if (tag == null) {
            throw new NotFoundException("Tag non trovato");
        }
        return tag;
    }

    /** Verifica che tutti i tag appartengano alla board, altrimenti 404. */
    public void requireTags(long boardId, Collection<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }
        long distinct = tagIds.stream().distinct().count();
        if (mapper.countInBoard(boardId, tagIds.stream().distinct().toList()) != distinct) {
            throw new NotFoundException("Tag non trovato");
        }
    }
}
