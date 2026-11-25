package it.vitalegi.spesucce.user;

import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/users")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class UserResource {

    public record UserDto(long id, String sub, String username) {
    }

    @Inject
    UserService userService;

    @GET
    @Path("/me")
    public UserDto me() {
        AppUser user = userService.current();
        return new UserDto(user.getId(), user.getSub(), user.getUsername());
    }
}
