package it.vitalegi.spesucce.board;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import it.vitalegi.spesucce.support.ApiTest;
import it.vitalegi.spesucce.support.SandboxProfile;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

@QuarkusTest
@TestProfile(SandboxProfile.class)
class InviteAndMemberResourceTest extends ApiTest {

    @Test
    void given_owner_when_createInvite_then_returnsTokenValidFor7Days() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").when().post("/boards/{id}/invites", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.jsonPath().getString("token")).hasSizeGreaterThanOrEqualTo(32);
        OffsetDateTime expiresAt = OffsetDateTime.parse(response.jsonPath().getString("expiresAt"));
        assertThat(expiresAt).isCloseTo(OffsetDateTime.now().plusDays(7), within(1, java.time.temporal.ChronoUnit.MINUTES));
    }

    @Test
    void given_member_when_createInvite_then_returns403() {
        // given
        long boardId = createBoard("alice", "Casa");
        join(boardId, "alice", "bob");

        // when
        Response response = as("bob").when().post("/boards/{id}/invites", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void given_validInvite_when_accept_then_userBecomesMember() {
        // given
        long boardId = createBoard("alice", "Casa");
        String token = createInvite(boardId);

        // when
        Response response = as("bob").when().post("/invites/{token}/accept", token);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getLong("id")).isEqualTo(boardId);
        assertThat(response.jsonPath().getString("role")).isEqualTo("MEMBER");
        assertThat(as("bob").when().get("/boards/{id}", boardId).statusCode()).isEqualTo(200);
    }

    @Test
    void given_inviteAlreadyUsed_when_acceptAgain_then_returns410() {
        // given
        long boardId = createBoard("alice", "Casa");
        String token = createInvite(boardId);
        as("bob").when().post("/invites/{token}/accept", token).then().statusCode(200);

        // when
        Response response = as("carol").when().post("/invites/{token}/accept", token);

        // then
        assertThat(response.statusCode()).isEqualTo(410);
        assertThat(as("carol").when().get("/boards/{id}", boardId).statusCode()).isEqualTo(404);
    }

    @Test
    void given_expiredInvite_when_accept_then_returns410() {
        // given
        long boardId = createBoard("alice", "Casa");
        String token = createInvite(boardId);
        database.execute("UPDATE board_invite SET expires_at = now() - interval '1 minute'");

        // when
        Response response = as("bob").when().post("/invites/{token}/accept", token);

        // then
        assertThat(response.statusCode()).isEqualTo(410);
    }

    @Test
    void given_unknownToken_when_accept_then_returns404() {
        // given
        String token = "non-esiste";

        // when
        Response response = as("bob").when().post("/invites/{token}/accept", token);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_inviteOfDeletedBoard_when_accept_then_returns404() {
        // given
        long boardId = createBoard("alice", "Casa");
        String token = createInvite(boardId);
        as("alice").when().delete("/boards/{id}", boardId).then().statusCode(204);

        // when
        Response response = as("bob").when().post("/invites/{token}/accept", token);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_alreadyMember_when_accept_then_returnsBoardWithoutConsumingInvite() {
        // given
        long boardId = createBoard("alice", "Casa");
        String token = createInvite(boardId);

        // when
        Response response = as("alice").when().post("/invites/{token}/accept", token);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("role")).isEqualTo("OWNER");
        assertThat(as("bob").when().post("/invites/{token}/accept", token).statusCode()).isEqualTo(200);
    }

    @Test
    void given_boardWithMembers_when_listMembers_then_returnsAllWithRoles() {
        // given
        long boardId = createBoard("alice", "Casa");
        join(boardId, "alice", "bob");

        // when
        Response response = as("bob").when().get("/boards/{id}/members", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getList("username", String.class)).containsExactlyInAnyOrder("alice", "bob");
        assertThat(response.jsonPath().getString("find { it.username == 'alice' }.role")).isEqualTo("OWNER");
        assertThat(response.jsonPath().getString("find { it.username == 'bob' }.role")).isEqualTo("MEMBER");
    }

    @Test
    void given_nonMember_when_listMembers_then_returns404() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("mallory").when().get("/boards/{id}/members", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_owner_when_removeMember_then_memberLosesAccess() {
        // given
        long boardId = createBoard("alice", "Casa");
        join(boardId, "alice", "bob");
        long bobId = userId("bob");

        // when
        Response response = as("alice").when().delete("/boards/{id}/members/{userId}", boardId, bobId);

        // then
        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(as("bob").when().get("/boards/{id}", boardId).statusCode()).isEqualTo(404);
    }

    @Test
    void given_member_when_removeOtherMember_then_returns403() {
        // given
        long boardId = createBoard("alice", "Casa");
        join(boardId, "alice", "bob");
        join(boardId, "alice", "carol");

        // when
        Response response = as("bob").when().delete("/boards/{id}/members/{userId}", boardId, userId("carol"));

        // then
        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void given_owner_when_removeOwner_then_returns409() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").when().delete("/boards/{id}/members/{userId}", boardId, userId("alice"));

        // then
        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void given_userNotInBoard_when_removeMember_then_returns404() {
        // given
        long boardId = createBoard("alice", "Casa");
        long outsiderId = userId("outsider");

        // when
        Response response = as("alice").when().delete("/boards/{id}/members/{userId}", boardId, outsiderId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    private String createInvite(long boardId) {
        return as("alice").when().post("/boards/{id}/invites", boardId)
                .then().statusCode(201).extract().jsonPath().getString("token");
    }

    private long userId(String sub) {
        return as(sub).when().get("/users/me").jsonPath().getLong("id");
    }

    @Test
    void given_memberWithDisplayName_when_listMembers_then_displayNameIsReturned() {
        // given
        long boardId = createBoard("alice", "Casa");
        join(boardId, "alice", "bob");
        rename("bob", "Roberto");

        // when
        Response response = as("alice").when().get("/boards/{id}/members", boardId);

        // then
        assertThat(response.jsonPath().getString("find { it.username == 'bob' }.displayName")).isEqualTo("Roberto");
        assertThat(response.jsonPath().getString("find { it.username == 'alice' }.displayName")).isEqualTo("alice");
    }
}
