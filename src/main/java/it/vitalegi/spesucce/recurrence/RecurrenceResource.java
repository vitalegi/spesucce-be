package it.vitalegi.spesucce.recurrence;

import io.quarkus.security.Authenticated;
import it.vitalegi.spesucce.entry.Entry;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.time.LocalDate;
import java.util.List;

@Path("/boards/{boardId}/recurrences")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class RecurrenceResource {

    @Inject
    RecurrenceService service;

    @GET
    public List<Recurrence> list(@PathParam("boardId") long boardId) {
        return service.list(boardId);
    }

    @GET
    @Path("/occurrences")
    public List<Entry> occurrences(@PathParam("boardId") long boardId, @QueryParam("from") LocalDate from,
                                   @QueryParam("to") LocalDate to) {
        return service.occurrences(boardId, from, to);
    }

    @GET
    @Path("/{recurrenceId}")
    public Recurrence get(@PathParam("boardId") long boardId, @PathParam("recurrenceId") long recurrenceId) {
        return service.get(boardId, recurrenceId);
    }

    @POST
    public Response create(@PathParam("boardId") long boardId, @Valid RecurrenceRequest request) {
        return Response.status(Response.Status.CREATED).entity(service.create(boardId, request)).build();
    }

    @PUT
    @Path("/{recurrenceId}")
    public Recurrence update(@PathParam("boardId") long boardId, @PathParam("recurrenceId") long recurrenceId,
                             @QueryParam("scope") RecurrenceScope scope, @QueryParam("from") LocalDate from,
                             @Valid RecurrenceRequest request) {
        return service.update(boardId, recurrenceId, scope, from, request);
    }

    @DELETE
    @Path("/{recurrenceId}")
    public void delete(@PathParam("boardId") long boardId, @PathParam("recurrenceId") long recurrenceId,
                       @QueryParam("scope") RecurrenceScope scope, @QueryParam("from") LocalDate from) {
        service.delete(boardId, recurrenceId, scope, from);
    }
}
