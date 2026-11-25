package it.vitalegi.spesucce.auth;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.quarkus.test.security.oidc.Claim;
import io.quarkus.test.security.oidc.OidcSecurity;
import io.restassured.http.ContentType;
import io.restassured.http.Cookie;
import io.restassured.response.Response;
import it.vitalegi.spesucce.auth.client.CognitoOAuthClient;
import it.vitalegi.spesucce.auth.client.TokenResponse;
import it.vitalegi.spesucce.auth.dto.CallbackRequest;
import jakarta.ws.rs.WebApplicationException;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@QuarkusTest
class AuthResourceTest {

    @InjectMock
    @RestClient
    CognitoOAuthClient oauthClient;

    @Test
    void given_validCode_when_callback_then_returnsTokensAndSetsRefreshCookie() {
        // given
        when(oauthClient.exchangeToken(any()))
                .thenReturn(new TokenResponse("access-123", "id-123", "refresh-123", 3600, "Bearer"));

        // when
        Response response = given().contentType(ContentType.JSON)
                .body(new CallbackRequest("auth-code", "verifier-xyz"))
                .when().post("/auth/callback");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("access_token")).isEqualTo("access-123");
        assertThat(response.jsonPath().getString("id_token")).isEqualTo("id-123");
        assertThat(response.jsonPath().getString("refresh_token")).isNull();
        Cookie cookie = response.detailedCookie("refresh_token");
        assertThat(cookie.getValue()).isEqualTo("refresh-123");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecured()).isTrue();
        assertThat(cookie.getPath()).isEqualTo("/api/auth");
        assertThat(cookie.getSameSite()).isEqualToIgnoringCase("Strict");
    }

    @Test
    void given_cognitoRejectsCode_when_callback_then_returns401() {
        // given
        when(oauthClient.exchangeToken(any())).thenThrow(new WebApplicationException(400));

        // when
        Response response = given().contentType(ContentType.JSON)
                .body(new CallbackRequest("invalid-code", "verifier-xyz"))
                .when().post("/auth/callback");

        // then
        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.detailedCookie("refresh_token")).isNull();
    }

    @Test
    void given_missingCode_when_callback_then_returns400() {
        // given
        CallbackRequest request = new CallbackRequest(null, "verifier-xyz");

        // when
        Response response = given().contentType(ContentType.JSON)
                .body(request)
                .when().post("/auth/callback");

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_noRefreshCookie_when_refresh_then_returns401() {
        // given
        // no cookie

        // when
        Response response = given().when().post("/auth/refresh");

        // then
        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    void given_validRefreshCookie_when_refresh_then_returnsNewTokens() {
        // given
        when(oauthClient.exchangeToken(any()))
                .thenReturn(new TokenResponse("new-access", "new-id", null, 3600, "Bearer"));

        // when
        Response response = given().cookie("refresh_token", "refresh-123")
                .when().post("/auth/refresh");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("access_token")).isEqualTo("new-access");
        assertThat(response.jsonPath().getString("id_token")).isEqualTo("new-id");
    }

    @Test
    void given_cognitoRejectsRefreshToken_when_refresh_then_returns401() {
        // given
        when(oauthClient.exchangeToken(any())).thenThrow(new WebApplicationException(400));

        // when
        Response response = given().cookie("refresh_token", "expired")
                .when().post("/auth/refresh");

        // then
        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    void given_anyUser_when_logout_then_expiresCookieAndRedirectsToCognito() {
        // given
        // no session required

        // when
        Response response = given().redirects().follow(false)
                .when().get("/auth/logout");

        // then
        assertThat(response.statusCode()).isEqualTo(303);
        assertThat(response.header("Location"))
                .startsWith("http://localhost:8081/logout?client_id=test-client-id&logout_uri=");
        assertThat(response.detailedCookie("refresh_token").getMaxAge()).isZero();
    }

    @Test
    void given_noToken_when_me_then_returns401() {
        // given
        // no token

        // when
        Response response = given().when().get("/auth/me");

        // then
        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    void given_sandboxHeaderButSandboxDisabled_when_me_then_returns401() {
        // given
        // sandbox login disabled by default

        // when
        Response response = given().header("X-Sandbox-User", "intruder")
                .when().get("/auth/me");

        // then
        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    @TestSecurity(user = "user-sub-1")
    @OidcSecurity(claims = {@Claim(key = "sub", value = "user-sub-1"), @Claim(key = "email", value = "a@b.it")})
    void given_authenticatedUser_when_me_then_returnsSub() {
        // given
        // identity simulated by @TestSecurity / @OidcSecurity

        // when
        Response response = given().when().get("/auth/me");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("sub")).isEqualTo("user-sub-1");
    }
}
