package it.vitalegi.spesucce.support;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/** Pulizia del database tra un test e l'altro. */
@ApplicationScoped
public class TestDatabase {

    @Mapper
    public interface CleanupMapper {
        @Select("SELECT tablename FROM pg_tables WHERE schemaname = 'public' AND tablename <> 'flyway_schema_history'")
        List<String> tables();

        @Update("TRUNCATE ${tables} RESTART IDENTITY CASCADE")
        void truncate(@Param("tables") String tables);

        @Update("${sql}")
        int execute(@Param("sql") String sql);

        @Select("${sql}")
        Long queryLong(@Param("sql") String sql);
    }

    @Inject
    CleanupMapper mapper;

    /** Esegue SQL arbitrario: solo per preparare scenari nei test. */
    public int execute(String sql) {
        return mapper.execute(sql);
    }

    public Long queryLong(String sql) {
        return mapper.queryLong(sql);
    }

    public void clean() {
        List<String> tables = mapper.tables();
        if (!tables.isEmpty()) {
            mapper.truncate(String.join(", ", tables));
        }
    }
}
