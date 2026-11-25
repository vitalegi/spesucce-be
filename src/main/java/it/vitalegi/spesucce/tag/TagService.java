package it.vitalegi.spesucce.tag;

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

    public List<Tag> list(long boardId) {
        access.requireMember(boardId);
        return mapper.findByBoard(boardId);
    }

    @Transactional
    public Tag create(long boardId, TagRequest request) {
        access.requireOwner(boardId);
        long id = mapper.insert(boardId, request.name().trim());
        return mapper.find(boardId, id);
    }

    @Transactional
    public Tag rename(long boardId, long tagId, TagRequest request) {
        access.requireOwner(boardId);
        requireTag(boardId, tagId);
        mapper.rename(boardId, tagId, request.name().trim());
        return mapper.find(boardId, tagId);
    }

    /** Elimina il tag: viene rimosso anche dalle entry che lo usano. */
    @Transactional
    public void delete(long boardId, long tagId) {
        access.requireOwner(boardId);
        requireTag(boardId, tagId);
        mapper.delete(boardId, tagId);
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
