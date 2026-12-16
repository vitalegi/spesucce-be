package it.vitalegi.spesucce.board;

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

@Path("/boards")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class BoardResource {

    @Inject
    BoardService service;

    @POST
    public Response create(@Valid BoardRequest request) {
        return Response.status(Response.Status.CREATED).entity(service.create(request)).build();
    }

    @GET
    public List<BoardView> list() {
        return service.list();
    }

    @GET
    @Path("/{boardId}")
    public BoardView get(@PathParam("boardId") long boardId) {
        return service.get(boardId);
    }

    @PUT
    @Path("/{boardId}")
    public BoardView update(@PathParam("boardId") long boardId, @Valid BoardRequest request) {
        return service.update(boardId, request);
    }

    @PUT
    @Path("/{boardId}/features")
    public BoardView updateFeatures(@PathParam("boardId") long boardId, @Valid BoardFeaturesRequest request) {
        return service.updateFeatures(boardId, request);
    }

    @PUT
    @Path("/{boardId}/color")
    public BoardView updateColor(@PathParam("boardId") long boardId, @Valid BoardColorRequest request) {
        return service.updateColor(boardId, request.color());
    }

    @DELETE
    @Path("/{boardId}")
    public void delete(@PathParam("boardId") long boardId) {
        service.delete(boardId);
    }
}
