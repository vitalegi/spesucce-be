package it.vitalegi.spesucce.user;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import it.vitalegi.spesucce.support.ApiTest;
import it.vitalegi.spesucce.support.SandboxProfile;
import org.junit.jupiter.api.Test;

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
}
