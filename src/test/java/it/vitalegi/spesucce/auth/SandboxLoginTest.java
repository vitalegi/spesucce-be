package it.vitalegi.spesucce.auth;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(SandboxLoginTest.SandboxEnabled.class)
class SandboxLoginTest {

    public static class SandboxEnabled implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("spesucce.auth.sandbox.enabled", "true");
        }
    }

    @Test
    void given_sandboxEnabledAndUserHeader_when_me_then_returnsSimulatedSub() {
        // given
        String simulatedUser = "sandbox-user-1";

        // when
        Response response = given().header("X-Sandbox-User", simulatedUser)
                .when().get("/auth/me");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("sub")).isEqualTo(simulatedUser);
    }

    @Test
    void given_sandboxEnabledWithoutHeader_when_me_then_returns401() {
        // given
        // no X-Sandbox-User header

        // when
        Response response = given().when().get("/auth/me");

        // then
        assertThat(response.statusCode()).isEqualTo(401);
    }
}
