package it.vitalegi.spesucce.auth.security;

import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.security.Principal;
import java.util.Optional;

/**
 * Utente della richiesta corrente, identificato dal {@code sub} del token Cognito
 * (o dall'utente simulato in sandbox).
 */
@RequestScoped
public class CurrentUser {

    @Inject
    SecurityIdentity identity;

    public Optional<String> sub() {
        if (identity.isAnonymous()) {
            return Optional.empty();
        }
        Principal principal = identity.getPrincipal();
        if (principal instanceof JsonWebToken jwt) {
            return Optional.ofNullable(jwt.getSubject());
        }
        return Optional.ofNullable(principal.getName());
    }

    /** Nome utente leggibile: claim {@code username} di Cognito se presente, altrimenti il nome del principal. */
    public Optional<String> username() {
        if (identity.isAnonymous()) {
            return Optional.empty();
        }
        Principal principal = identity.getPrincipal();
        if (principal instanceof JsonWebToken jwt) {
            String username = jwt.getClaim("username");
            if (username == null) {
                username = jwt.getClaim("cognito:username");
            }
            return Optional.ofNullable(username);
        }
        return Optional.ofNullable(principal.getName());
    }
}
