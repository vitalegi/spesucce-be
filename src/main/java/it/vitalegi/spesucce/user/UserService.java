package it.vitalegi.spesucce.user;

import io.quarkus.security.UnauthorizedException;
import it.vitalegi.spesucce.auth.security.CurrentUser;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;

/**
 * Utente applicativo della richiesta corrente: creato al primo accesso a partire dal sub del token.
 */
@RequestScoped
public class UserService {

    @Inject
    CurrentUser currentUser;

    @Inject
    UserMapper mapper;

    private AppUser cached;

    public AppUser current() {
        if (cached == null) {
            String sub = currentUser.sub().orElseThrow(UnauthorizedException::new);
            AppUser user = mapper.findBySub(sub);
            if (user == null) {
                mapper.insertIfMissing(sub, currentUser.username().orElse(null));
                user = mapper.findBySub(sub);
            }
            cached = user;
        }
        return cached;
    }

    public long currentId() {
        return current().getId();
    }
}
