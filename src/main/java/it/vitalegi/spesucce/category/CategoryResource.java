package it.vitalegi.spesucce.category;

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

@Path("/boards/{boardId}/categories")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CategoryResource {

    @Inject
    CategoryService service;

    @GET
    public List<Category> list(@PathParam("boardId") long boardId) {
        return service.list(boardId);
    }

    @POST
    public Response create(@PathParam("boardId") long boardId, @Valid CategoryRequest request) {
        return Response.status(Response.Status.CREATED).entity(service.create(boardId, request)).build();
    }

    @PUT
    @Path("/{categoryId}")
    public Category rename(@PathParam("boardId") long boardId, @PathParam("categoryId") long categoryId,
                           @Valid CategoryRenameRequest request) {
        return service.rename(boardId, categoryId, request);
    }

    @POST
    @Path("/{categoryId}/archive")
    public Category archive(@PathParam("boardId") long boardId, @PathParam("categoryId") long categoryId) {
        return service.archive(boardId, categoryId, true);
    }

    @POST
    @Path("/{categoryId}/restore")
    public Category restore(@PathParam("boardId") long boardId, @PathParam("categoryId") long categoryId) {
        return service.archive(boardId, categoryId, false);
    }

    @DELETE
    @Path("/{categoryId}")
    public void delete(@PathParam("boardId") long boardId, @PathParam("categoryId") long categoryId) {
        service.delete(boardId, categoryId);
    }
}
