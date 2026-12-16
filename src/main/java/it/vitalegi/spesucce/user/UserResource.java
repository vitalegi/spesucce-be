package it.vitalegi.spesucce.user;

import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/users")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class UserResource {

    /** {@code displayName}: il nome scelto dall'utente oppure, se non impostato, lo username. */
    public record UserDto(long id, String sub, String username, String displayName) {
        static UserDto of(AppUser user) {
            return new UserDto(user.getId(), user.getSub(), user.getUsername(), UserService.nameOf(user));
        }
    }

    @Inject
    UserService userService;

    @GET
    @Path("/me")
    public UserDto me() {
        return UserDto.of(userService.current());
    }

    @PUT
    @Path("/me")
    @Consumes(MediaType.APPLICATION_JSON)
    public UserDto updateMe(@Valid DisplayNameRequest request) {
        return UserDto.of(userService.updateDisplayName(request.displayName()));
    }
}
