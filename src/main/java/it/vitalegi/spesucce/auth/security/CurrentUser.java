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
}
