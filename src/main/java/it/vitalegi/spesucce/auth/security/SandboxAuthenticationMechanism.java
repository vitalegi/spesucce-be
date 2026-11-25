package it.vitalegi.spesucce.auth.security;

import io.quarkus.arc.properties.IfBuildProperty;
import io.quarkus.runtime.StartupEvent;
import io.quarkus.security.identity.IdentityProviderManager;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.security.identity.request.AuthenticationRequest;
import io.quarkus.security.runtime.QuarkusPrincipal;
import io.quarkus.security.runtime.QuarkusSecurityIdentity;
import io.quarkus.vertx.http.runtime.security.ChallengeData;
import io.quarkus.vertx.http.runtime.security.HttpAuthenticationMechanism;
import io.smallrye.mutiny.Uni;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.jboss.logging.Logger;

import java.util.Set;

/**
 * Login simulato, SOLO per gli sviluppi nella sandbox di Claude: l'utente e' preso dall'header
 * {@code X-Sandbox-User}, senza alcuna verifica.
 * <p>
 * Il bean esiste solo se la build e' fatta con {@code spesucce.auth.sandbox.enabled=true}:
 * nelle build normali (prod inclusa) viene rimosso e l'header viene ignorato.
 */
@ApplicationScoped
@IfBuildProperty(name = "spesucce.auth.sandbox.enabled", stringValue = "true")
public class SandboxAuthenticationMechanism implements HttpAuthenticationMechanism {

    public static final String HEADER = "X-Sandbox-User";

    private static final Logger LOG = Logger.getLogger(SandboxAuthenticationMechanism.class);

    void onStart(@Observes StartupEvent event) {
        LOG.warnf("Login simulato ATTIVO: header %s accettato senza verifiche. Mai in produzione.", HEADER);
    }

    @Override
    public Uni<SecurityIdentity> authenticate(RoutingContext context, IdentityProviderManager identityProviderManager) {
        String user = context.request().getHeader(HEADER);
        if (user == null || user.isBlank()) {
            return Uni.createFrom().nullItem();
        }
        SecurityIdentity identity = QuarkusSecurityIdentity.builder()
                .setPrincipal(new QuarkusPrincipal(user.trim()))
                .build();
        return Uni.createFrom().item(identity);
    }

    @Override
    public Uni<ChallengeData> getChallenge(RoutingContext context) {
        return Uni.createFrom().item(new ChallengeData(401, null, null));
    }

    @Override
    public Set<Class<? extends AuthenticationRequest>> getCredentialTypes() {
        return Set.of();
    }
}
