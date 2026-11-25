package it.vitalegi.spesucce.user;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** Query in {@code src/main/resources/it/vitalegi/spesucce/user/UserMapper.xml}. */
@Mapper
public interface UserMapper {

    AppUser findBySub(@Param("sub") String sub);

    void insertIfMissing(@Param("sub") String sub, @Param("username") String username);
}
