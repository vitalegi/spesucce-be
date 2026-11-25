package it.vitalegi.spesucce.board;

import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/invites")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class InviteResource {

    @Inject
    MemberService service;

    @POST
    @Path("/{token}/accept")
    public BoardView accept(@PathParam("token") String token) {
        return service.accept(token);
    }
}
