package it.vitalegi.spesucce.common;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.apache.ibatis.exceptions.PersistenceException;

import java.sql.SQLException;
import java.util.Map;

/**
 * Traduce le violazioni di vincoli di unicita' del database (SQLSTATE 23505) in 409 Conflict.
 * Le altre eccezioni di persistenza restano errori 500.
 */
@Provider
public class UniqueViolationMapper implements ExceptionMapper<PersistenceException> {

    static final String UNIQUE_VIOLATION = "23505";

    @Override
    public Response toResponse(PersistenceException exception) {
        if (isUniqueViolation(exception)) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(Map.of("error", "Esiste gia' un elemento con lo stesso nome"))
                    .build();
        }
        return Response.serverError().build();
    }

    static boolean isUniqueViolation(Throwable t) {
        for (Throwable cause = t; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql && UNIQUE_VIOLATION.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
