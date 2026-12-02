package it.vitalegi.spesucce.category;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** Query in {@code src/main/resources/it/vitalegi/spesucce/category/CategoryMapper.xml}. */
@Mapper
public interface CategoryMapper {

    long insert(@Param("boardId") long boardId, @Param("name") String name, @Param("type") CategoryType type);

    int setArchived(@Param("boardId") long boardId, @Param("categoryId") long categoryId,
                    @Param("archived") boolean archived);

    List<Category> findByBoard(@Param("boardId") long boardId);

    Category find(@Param("boardId") long boardId, @Param("categoryId") long categoryId);

    int rename(@Param("boardId") long boardId, @Param("categoryId") long categoryId, @Param("name") String name);

    int delete(@Param("boardId") long boardId, @Param("categoryId") long categoryId);
}
