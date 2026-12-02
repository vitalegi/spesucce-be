package it.vitalegi.spesucce.account;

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
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/boards/{boardId}")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AccountResource {

    @Inject
    AccountService service;

    @GET
    @Path("/accounts")
    public List<Account> list(@PathParam("boardId") long boardId) {
        return service.list(boardId);
    }

    @POST
    @Path("/accounts")
    public Response create(@PathParam("boardId") long boardId, @Valid AccountRequest request) {
        return Response.status(Response.Status.CREATED).entity(service.create(boardId, request)).build();
    }

    @PUT
    @Path("/accounts/{accountId}")
    public Account update(@PathParam("boardId") long boardId, @PathParam("accountId") long accountId,
                          @Valid AccountRequest request) {
        return service.update(boardId, accountId, request);
    }

    @DELETE
    @Path("/accounts/{accountId}")
    public void delete(@PathParam("boardId") long boardId, @PathParam("accountId") long accountId) {
        service.delete(boardId, accountId);
    }

    @POST
    @Path("/accounts/{accountId}/close")
    public Account close(@PathParam("boardId") long boardId, @PathParam("accountId") long accountId,
                         CloseAccountRequest request) {
        return service.close(boardId, accountId, request);
    }

    @POST
    @Path("/accounts/{accountId}/reopen")
    public Account reopen(@PathParam("boardId") long boardId, @PathParam("accountId") long accountId) {
        return service.reopen(boardId, accountId);
    }

    @GET
    @Path("/favourite-account")
    public FavouriteAccountDto getFavourite(@PathParam("boardId") long boardId) {
        return service.getFavourite(boardId);
    }

    @PUT
    @Path("/favourite-account")
    public FavouriteAccountDto setFavourite(@PathParam("boardId") long boardId, FavouriteAccountDto request) {
        return service.setFavourite(boardId, request);
    }
}
