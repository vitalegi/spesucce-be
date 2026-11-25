package it.vitalegi.spesucce.tag;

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

@Path("/boards/{boardId}/tags")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TagResource {

    @Inject
    TagService service;

    @GET
    public List<Tag> list(@PathParam("boardId") long boardId) {
        return service.list(boardId);
    }

    @POST
    public Response create(@PathParam("boardId") long boardId, @Valid TagRequest request) {
        return Response.status(Response.Status.CREATED).entity(service.create(boardId, request)).build();
    }

    @PUT
    @Path("/{tagId}")
    public Tag rename(@PathParam("boardId") long boardId, @PathParam("tagId") long tagId,
                      @Valid TagRequest request) {
        return service.rename(boardId, tagId, request);
    }

    @DELETE
    @Path("/{tagId}")
    public void delete(@PathParam("boardId") long boardId, @PathParam("tagId") long tagId) {
        service.delete(boardId, tagId);
    }
}
