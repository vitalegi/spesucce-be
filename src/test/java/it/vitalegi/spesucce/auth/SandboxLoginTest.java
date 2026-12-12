package it.vitalegi.spesucce.auth;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import it.vitalegi.spesucce.support.SandboxProfile;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(SandboxProfile.class)
class SandboxLoginTest {

    @Test
    void given_sandboxEnabledAndUserHeader_when_me_then_returnsSimulatedSub() {
        // given
        String simulatedUser = "sandbox-user-1";

        // when
        Response response = given().header("X-Sandbox-User", simulatedUser)
                .when().get("/users/me");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("sub")).isEqualTo(simulatedUser);
    }

    @Test
    void given_sandboxEnabledWithoutHeader_when_me_then_returns401() {
        // given
        // no X-Sandbox-User header

        // when
        Response response = given().when().get("/users/me");

        // then
        assertThat(response.statusCode()).isEqualTo(401);
    }
}
