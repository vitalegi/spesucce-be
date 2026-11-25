package it.vitalegi.spesucce.goal;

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

@Path("/boards/{boardId}/goals")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class GoalResource {

    @Inject
    GoalService service;

    @GET
    public List<Goal> list(@PathParam("boardId") long boardId) {
        return service.list(boardId);
    }

    /** 200 con l'obiettivo che vale, 204 se nessuno. */
    @GET
    @Path("/applicable")
    public Goal applicable(@PathParam("boardId") long boardId, @QueryParam("date") LocalDate date,
                           @QueryParam("categoryId") Long categoryId) {
        return service.applicable(boardId, date, categoryId);
    }

    @GET
    @Path("/status")
    public GoalStatus status(@PathParam("boardId") long boardId, @QueryParam("from") LocalDate from,
                             @QueryParam("to") LocalDate to) {
        return service.status(boardId, from, to);
    }

    @GET
    @Path("/{goalId}")
    public Goal get(@PathParam("boardId") long boardId, @PathParam("goalId") long goalId) {
        return service.get(boardId, goalId);
    }

    @POST
    public Response create(@PathParam("boardId") long boardId, @Valid GoalRequest request) {
        return Response.status(Response.Status.CREATED).entity(service.create(boardId, request)).build();
    }

    @PUT
    @Path("/{goalId}")
    public Goal update(@PathParam("boardId") long boardId, @PathParam("goalId") long goalId,
                       @Valid GoalRequest request) {
        return service.update(boardId, goalId, request);
    }

    @DELETE
    @Path("/{goalId}")
    public void delete(@PathParam("boardId") long boardId, @PathParam("goalId") long goalId) {
        service.delete(boardId, goalId);
    }
}
