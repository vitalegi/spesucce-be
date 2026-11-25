package it.vitalegi.spesucce.transfer;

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

@Path("/boards/{boardId}/transfers")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TransferResource {

    @Inject
    TransferService service;

    @GET
    public TransferPage search(@PathParam("boardId") long boardId, @QueryParam("accountId") Long accountId,
                               @QueryParam("from") LocalDate from, @QueryParam("to") LocalDate to,
                               @QueryParam("page") Integer page, @QueryParam("size") Integer size) {
        return service.search(boardId, accountId, from, to, page, size);
    }

    @GET
    @Path("/{transferId}")
    public Transfer get(@PathParam("boardId") long boardId, @PathParam("transferId") long transferId) {
        return service.get(boardId, transferId);
    }

    @POST
    public Response create(@PathParam("boardId") long boardId, @Valid TransferRequest request) {
        return Response.status(Response.Status.CREATED).entity(service.create(boardId, request)).build();
    }

    @PUT
    @Path("/{transferId}")
    public Transfer update(@PathParam("boardId") long boardId, @PathParam("transferId") long transferId,
                           @Valid TransferRequest request) {
        return service.update(boardId, transferId, request);
    }

    @DELETE
    @Path("/{transferId}")
    public void delete(@PathParam("boardId") long boardId, @PathParam("transferId") long transferId) {
        service.delete(boardId, transferId);
    }
}
