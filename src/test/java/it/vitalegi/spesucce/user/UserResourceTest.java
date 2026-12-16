package it.vitalegi.spesucce.user;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import it.vitalegi.spesucce.support.ApiTest;
import it.vitalegi.spesucce.support.SandboxProfile;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(SandboxProfile.class)
class UserResourceTest extends ApiTest {

    @Test
    void given_userNeverSeen_when_getMe_then_userIsCreated() {
        // given
        String sub = "new-user";

        // when
        Response response = as(sub).when().get("/users/me");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getLong("id")).isPositive();
        assertThat(response.jsonPath().getString("sub")).isEqualTo(sub);
    }

    @Test
    void given_userAlreadySeen_when_getMe_then_returnsSameUser() {
        // given
        long firstId = as("returning-user").when().get("/users/me").jsonPath().getLong("id");

        // when
        Response response = as("returning-user").when().get("/users/me");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getLong("id")).isEqualTo(firstId);
    }

    @Test
    void given_twoDifferentUsers_when_getMe_then_returnsDistinctUsers() {
        // given
        long aliceId = as("alice").when().get("/users/me").jsonPath().getLong("id");

        // when
        long bobId = as("bob").when().get("/users/me").jsonPath().getLong("id");

        // then
        assertThat(bobId).isNotEqualTo(aliceId);
    }

    @Test
    void given_anonymousRequest_when_getMe_then_returns401() {
        // given
        // no user

        // when
        Response response = anonymous().when().get("/users/me");

        // then
        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    void given_newUser_when_getMe_then_displayNameDefaultsToUsername() {
        // given
        String sub = "carla";

        // when
        Response response = as(sub).when().get("/users/me");

        // then
        assertThat(response.jsonPath().getString("username")).isEqualTo("carla");
        assertThat(response.jsonPath().getString("displayName")).isEqualTo("carla");
    }

    @Test
    void given_displayName_when_putMe_then_itIsSavedTrimmedAndReturned() {
        // given
        as("carla").when().get("/users/me").then().statusCode(200);

        // when
        Response response = as("carla").body(Map.of("displayName", "  Carla Rossi ")).when().put("/users/me");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("displayName")).isEqualTo("Carla Rossi");
        assertThat(response.jsonPath().getString("username")).isEqualTo("carla");
        assertThat(as("carla").when().get("/users/me").jsonPath().getString("displayName")).isEqualTo("Carla Rossi");
    }

    @Test
    void given_customDisplayName_when_putBlank_then_itFallsBackToUsername() {
        // given
        rename("carla", "Carla Rossi");

        // when
        Response response = as("carla").body(Map.of("displayName", "   ")).when().put("/users/me");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("displayName")).isEqualTo("carla");
    }

    @Test
    void given_displayNameOver100Chars_when_putMe_then_returns400AndNameIsUnchanged() {
        // given
        rename("carla", "Carla Rossi");

        // when
        Response response = as("carla").body(Map.of("displayName", "x".repeat(101))).when().put("/users/me");

        // then
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(as("carla").when().get("/users/me").jsonPath().getString("displayName")).isEqualTo("Carla Rossi");
    }
}
