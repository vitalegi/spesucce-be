package it.vitalegi.spesucce.tag;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/** Query in {@code src/main/resources/it/vitalegi/spesucce/tag/TagMapper.xml}. */
@Mapper
public interface TagMapper {

    long insert(@Param("boardId") long boardId, @Param("name") String name);

    List<Tag> findByBoard(@Param("boardId") long boardId);

    Tag find(@Param("boardId") long boardId, @Param("tagId") long tagId);

    int countInBoard(@Param("boardId") long boardId, @Param("tagIds") Collection<Long> tagIds);

    int rename(@Param("boardId") long boardId, @Param("tagId") long tagId, @Param("name") String name);

    int delete(@Param("boardId") long boardId, @Param("tagId") long tagId);
}
