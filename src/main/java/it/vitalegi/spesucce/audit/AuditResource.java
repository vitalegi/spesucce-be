package it.vitalegi.spesucce.audit;

import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.Locale;

@Path("/boards/{boardId}/audit")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class AuditResource {

    @Inject
    AuditService service;

    @GET
    public AuditPage search(@PathParam("boardId") long boardId, @QueryParam("entityType") String entityType,
                            @QueryParam("entityId") Long entityId, @QueryParam("action") String action,
                            @QueryParam("page") Integer page, @QueryParam("size") Integer size) {
        return service.search(boardId, parse(AuditEntityType.class, entityType), entityId,
                parse(AuditAction.class, action), page, size);
    }

    /** Valori sconosciuti: 400 (con il parametro tipizzato JAX-RS risponderebbe 404). */
    private static <E extends Enum<E>> E parse(Class<E> type, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Valore non valido: " + value);
        }
    }
}
