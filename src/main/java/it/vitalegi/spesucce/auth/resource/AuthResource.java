package it.vitalegi.spesucce.auth.resource;

import io.quarkus.security.Authenticated;
import io.quarkus.security.UnauthorizedException;
import it.vitalegi.spesucce.auth.client.TokenResponse;
import it.vitalegi.spesucce.auth.dto.CallbackRequest;
import it.vitalegi.spesucce.auth.security.CurrentUser;
import it.vitalegi.spesucce.auth.service.CognitoAuthService;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.CookieParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.NewCookie;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

@Path("/auth")
public class AuthResource {

    static final String REFRESH_COOKIE = "refresh_token";
    static final String REFRESH_COOKIE_PATH = "/api/auth";

    private static final Logger LOG = Logger.getLogger(AuthResource.class);

    @Inject
    CognitoAuthService authService;

    @Inject
    CurrentUser currentUser;

    @ConfigProperty(name = "cognito.domain")
    String cognitoDomain;

    @ConfigProperty(name = "cognito.client-id")
    String clientId;

    @ConfigProperty(name = "cognito.logout-uri")
    String logoutUri;

    @POST
    @Path("/callback")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response callback(@Valid CallbackRequest request) {
        TokenResponse tokens;
        try {
            tokens = authService.exchangeCode(request.code(), request.codeVerifier());
        } catch (Exception e) {
            LOG.errorf("callback fallita. %s: %s", e.getClass().getSimpleName(), e.getMessage());
            throw new UnauthorizedException(e);
        }
        return Response.ok(Map.of("access_token", tokens.accessToken(), "id_token", tokens.idToken()))
                .cookie(refreshCookie(tokens.refreshToken(), Duration.ofDays(30)))
                .build();
    }

    @POST
    @Path("/refresh")
    @Produces(MediaType.APPLICATION_JSON)
    public Response refresh(@CookieParam(REFRESH_COOKIE) String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }
        try {
            var tokens = authService.refresh(refreshToken);
            return Response.ok(Map.of("access_token", tokens.accessToken(), "id_token", tokens.idToken())).build();
        } catch (Exception e) {
            LOG.errorf("refresh fallito. %s: %s", e.getClass().getSimpleName(), e.getMessage());
            return Response.status(Response.Status.UNAUTHORIZED).build();
        }
    }

    @GET
    @Path("/logout")
    public Response logout() {
        String cognitoLogoutUrl = cognitoDomain + "/logout?client_id=" + clientId
                + "&logout_uri=" + URLEncoder.encode(logoutUri, StandardCharsets.UTF_8);
        return Response.seeOther(URI.create(cognitoLogoutUrl))
                .cookie(refreshCookie("", Duration.ZERO))
                .build();
    }

    @GET
    @Path("/me")
    @Authenticated
    @Produces(MediaType.APPLICATION_JSON)
    public Response me() {
        return currentUser.sub()
                .map(sub -> Response.ok(Map.of("sub", sub)).build())
                .orElseGet(() -> Response.status(Response.Status.UNAUTHORIZED).build());
    }

    private static NewCookie refreshCookie(String value, Duration maxAge) {
        return new NewCookie.Builder(REFRESH_COOKIE)
                .value(value)
                .path(REFRESH_COOKIE_PATH)
                .httpOnly(true)
                .secure(true)
                .sameSite(NewCookie.SameSite.STRICT)
                .maxAge((int) maxAge.toSeconds())
                .build();
    }
}
