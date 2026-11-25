package it.vitalegi.spesucce.db;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class MyBatisSmokeTest {

    @Mapper
    public interface ServerInfoMapper {
        @Select("SELECT current_setting('server_version_num')::int / 10000")
        int majorVersion();
    }

    @Inject
    ServerInfoMapper mapper;

    @Test
    void given_mapperOnDatasource_when_queryServerVersion_then_isPostgres18() {
        // given
        // mapper injected by quarkus-mybatis

        // when
        int major = mapper.majorVersion();

        // then
        assertThat(major).isEqualTo(18);
    }
}
