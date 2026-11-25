package it.vitalegi.spesucce.board;

import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/boards/{boardId}")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class MemberResource {

    @Inject
    MemberService service;

    @POST
    @Path("/invites")
    public Response createInvite(@PathParam("boardId") long boardId) {
        return Response.status(Response.Status.CREATED).entity(service.createInvite(boardId)).build();
    }

    @GET
    @Path("/members")
    public List<BoardMemberView> list(@PathParam("boardId") long boardId) {
        return service.list(boardId);
    }

    @DELETE
    @Path("/members/{userId}")
    public void remove(@PathParam("boardId") long boardId, @PathParam("userId") long userId) {
        service.remove(boardId, userId);
    }
}
