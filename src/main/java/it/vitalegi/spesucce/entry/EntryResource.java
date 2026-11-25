package it.vitalegi.spesucce.entry;

import io.quarkus.security.Authenticated;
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

@Path("/boards/{boardId}/entries")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EntryResource {

    @Inject
    EntryService service;

    @GET
    public EntryPage search(@PathParam("boardId") long boardId,
                            @QueryParam("search") String search,
                            @QueryParam("accountId") Long accountId,
                            @QueryParam("categoryId") Long categoryId,
                            @QueryParam("from") LocalDate from,
                            @QueryParam("to") LocalDate to,
                            @QueryParam("tagIds") List<Long> tagIds,
                            @QueryParam("sort") String sort,
                            @QueryParam("dir") String dir,
                            @QueryParam("page") Integer page,
                            @QueryParam("size") Integer size) {
        return service.search(boardId, search, accountId, categoryId, from, to, tagIds, sort, dir, page, size);
    }

    @POST
    @Path("/bulk-delete")
    public BulkResult bulkDelete(@PathParam("boardId") long boardId, @Valid BulkDeleteRequest request) {
        return service.bulkDelete(boardId, request);
    }

    @POST
    @Path("/bulk-update")
    public BulkResult bulkUpdate(@PathParam("boardId") long boardId, @Valid BulkUpdateRequest request) {
        return service.bulkUpdate(boardId, request);
    }

    @GET
    @Path("/{entryId}")
    public Entry get(@PathParam("boardId") long boardId, @PathParam("entryId") long entryId) {
        return service.get(boardId, entryId);
    }

    @POST
    public Response create(@PathParam("boardId") long boardId, @Valid EntryRequest request) {
        return Response.status(Response.Status.CREATED).entity(service.create(boardId, request)).build();
    }

    @PUT
    @Path("/{entryId}")
    public Entry update(@PathParam("boardId") long boardId, @PathParam("entryId") long entryId,
                        @Valid EntryRequest request) {
        return service.update(boardId, entryId, request);
    }

    @DELETE
    @Path("/{entryId}")
    public void delete(@PathParam("boardId") long boardId, @PathParam("entryId") long entryId) {
        service.delete(boardId, entryId);
    }
}
