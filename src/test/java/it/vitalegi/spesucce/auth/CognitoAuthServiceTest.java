package it.vitalegi.spesucce.auth;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import it.vitalegi.spesucce.auth.client.CognitoOAuthClient;
import it.vitalegi.spesucce.auth.client.TokenResponse;
import it.vitalegi.spesucce.auth.service.CognitoAuthService;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.MultivaluedMap;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@QuarkusTest
class CognitoAuthServiceTest {

    @InjectMock
    @RestClient
    CognitoOAuthClient oauthClient;

    @Inject
    CognitoAuthService service;

    @SuppressWarnings("unchecked")
    private MultivaluedMap<String, String> capturedForm() {
        ArgumentCaptor<MultivaluedMap<String, String>> captor = ArgumentCaptor.forClass(MultivaluedMap.class);
        verify(oauthClient).exchangeToken(captor.capture());
        return captor.getValue();
    }

    @Test
    void given_authorizationCode_when_exchangeCode_then_sendsAuthorizationCodeGrant() {
        // given
        when(oauthClient.exchangeToken(any())).thenReturn(new TokenResponse("a", "i", "r", 3600, "Bearer"));

        // when
        TokenResponse tokens = service.exchangeCode("auth-code", "verifier-xyz");

        // then
        assertThat(tokens.accessToken()).isEqualTo("a");
        MultivaluedMap<String, String> form = capturedForm();
        assertThat(form.getFirst("grant_type")).isEqualTo("authorization_code");
        assertThat(form.getFirst("client_id")).isEqualTo("test-client-id");
        assertThat(form.getFirst("code")).isEqualTo("auth-code");
        assertThat(form.getFirst("code_verifier")).isEqualTo("verifier-xyz");
        assertThat(form.getFirst("redirect_uri")).isEqualTo("http://localhost:5173/callback");
    }

    @Test
    void given_refreshToken_when_refresh_then_sendsRefreshTokenGrant() {
        // given
        when(oauthClient.exchangeToken(any())).thenReturn(new TokenResponse("a2", "i2", null, 3600, "Bearer"));

        // when
        TokenResponse tokens = service.refresh("refresh-123");

        // then
        assertThat(tokens.accessToken()).isEqualTo("a2");
        MultivaluedMap<String, String> form = capturedForm();
        assertThat(form.getFirst("grant_type")).isEqualTo("refresh_token");
        assertThat(form.getFirst("client_id")).isEqualTo("test-client-id");
        assertThat(form.getFirst("refresh_token")).isEqualTo("refresh-123");
    }
}
