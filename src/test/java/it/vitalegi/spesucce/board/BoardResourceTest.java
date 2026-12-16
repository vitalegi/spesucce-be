package it.vitalegi.spesucce.board;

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
class BoardResourceTest extends ApiTest {

    @Test
    void given_validRequest_when_createBoard_then_creatorIsOwner() {
        // given
        Map<String, String> request = Map.of("name", "Casa", "currency", "EUR");

        // when
        Response response = as("alice").body(request).when().post("/boards");

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.jsonPath().getLong("id")).isPositive();
        assertThat(response.jsonPath().getString("name")).isEqualTo("Casa");
        assertThat(response.jsonPath().getString("currency")).isEqualTo("EUR");
        assertThat(response.jsonPath().getString("role")).isEqualTo("OWNER");
    }

    @Test
    void given_blankName_when_createBoard_then_returns400() {
        // given
        Map<String, String> request = Map.of("name", " ", "currency", "EUR");

        // when
        Response response = as("alice").body(request).when().post("/boards");

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_invalidCurrency_when_createBoard_then_returns400() {
        // given
        Map<String, String> request = Map.of("name", "Casa", "currency", "euro");

        // when
        Response response = as("alice").body(request).when().post("/boards");

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_boardsOfDifferentUsers_when_listBoards_then_returnsOnlyOwnBoards() {
        // given
        createBoard("alice", "Casa");
        createBoard("alice", "Viaggi");
        createBoard("bob", "Bob personale");

        // when
        Response response = as("alice").when().get("/boards");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getList("name", String.class)).containsExactlyInAnyOrder("Casa", "Viaggi");
    }

    @Test
    void given_member_when_getBoard_then_returnsBoard() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").when().get("/boards/{id}", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("name")).isEqualTo("Casa");
    }

    @Test
    void given_nonMember_when_getBoard_then_returns404() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("bob").when().get("/boards/{id}", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_owner_when_updateBoard_then_boardIsUpdated() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").body(Map.of("name", "Casa nuova", "currency", "CHF"))
                .when().put("/boards/{id}", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("name")).isEqualTo("Casa nuova");
        assertThat(response.jsonPath().getString("currency")).isEqualTo("CHF");
    }

    @Test
    void given_member_when_updateBoard_then_returns403() {
        // given
        long boardId = createBoard("alice", "Casa");
        addMember(boardId, "bob");

        // when
        Response response = as("bob").body(Map.of("name", "Mia", "currency", "EUR"))
                .when().put("/boards/{id}", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void given_owner_when_deleteBoard_then_boardIsNoLongerVisible() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").when().delete("/boards/{id}", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(as("alice").when().get("/boards/{id}", boardId).statusCode()).isEqualTo(404);
        assertThat(as("alice").when().get("/boards").jsonPath().getList("id")).isEmpty();
        assertThat(database.queryLong("SELECT count(*) FROM board WHERE deleted_at IS NOT NULL")).isEqualTo(1);
    }

    @Test
    void given_member_when_deleteBoard_then_returns403() {
        // given
        long boardId = createBoard("alice", "Casa");
        addMember(boardId, "bob");

        // when
        Response response = as("bob").when().delete("/boards/{id}", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void given_anonymous_when_listBoards_then_returns401() {
        // given
        // no user

        // when
        Response response = anonymous().when().get("/boards");

        // then
        assertThat(response.statusCode()).isEqualTo(401);
    }

    private void addMember(long boardId, String user) {
        as(user).when().get("/users/me").then().statusCode(200);
        database.execute("INSERT INTO board_member (board_id, user_id, role) "
                + "SELECT " + boardId + ", id, 'MEMBER' FROM app_user WHERE sub = '" + user + "'");
    }

    @Test
    void given_newBoard_when_get_then_hasNoColor() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").when().get("/boards/{id}", boardId);

        // then
        assertThat(response.jsonPath().getString("color")).isNull();
    }

    @Test
    void given_member_when_setColor_then_onlyThatMemberSeesIt() {
        // given
        long boardId = createBoard("alice", "Casa");
        join(boardId, "alice", "bob");

        // when
        Response response = as("bob").body(Map.of("color", "sky")).when().put("/boards/{id}/color", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("color")).isEqualTo("sky");
        assertThat(as("bob").when().get("/boards").jsonPath().getString("find { it.id == " + boardId + " }.color"))
                .isEqualTo("sky");
        assertThat(as("alice").when().get("/boards/{id}", boardId).jsonPath().getString("color")).isNull();
    }

    @Test
    void given_boardWithColor_when_setNullColor_then_colorIsRemoved() {
        // given
        long boardId = createBoard("alice", "Casa");
        as("alice").body(Map.of("color", "rose")).when().put("/boards/{id}/color", boardId).then().statusCode(200);
        Map<String, Object> noColor = new java.util.HashMap<>();
        noColor.put("color", null);

        // when
        Response response = as("alice").body(noColor).when().put("/boards/{id}/color", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(as("alice").when().get("/boards/{id}", boardId).jsonPath().getString("color")).isNull();
    }

    @Test
    void given_colorOutsideThePalette_when_setColor_then_returns400AndColorIsUnchanged() {
        // given
        long boardId = createBoard("alice", "Casa");
        as("alice").body(Map.of("color", "rose")).when().put("/boards/{id}/color", boardId).then().statusCode(200);

        // when
        Response response = as("alice").body(Map.of("color", "#ff0000")).when().put("/boards/{id}/color", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(as("alice").when().get("/boards/{id}", boardId).jsonPath().getString("color")).isEqualTo("rose");
    }

    @Test
    void given_nonMember_when_setColor_then_returns404() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("mallory").body(Map.of("color", "sky")).when().put("/boards/{id}/color", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_ownerWithColor_when_boardIsRenamed_then_theAuditSnapshotHasNoPersonalColor() {
        // given
        long boardId = createBoard("alice", "Casa");
        join(boardId, "alice", "bob");
        as("alice").body(Map.of("color", "rose")).when().put("/boards/{id}/color", boardId).then().statusCode(200);

        // when
        as("alice").body(Map.of("name", "Casa nuova", "currency", "EUR"))
                .when().put("/boards/{id}", boardId).then().statusCode(200);

        // then
        Response audit = as("bob").queryParam("entityType", "BOARD").when().get("/boards/{id}/audit", boardId);
        assertThat(audit.jsonPath().getString("items[0].data.name")).isEqualTo("Casa nuova");
        assertThat(audit.jsonPath().getMap("items[0].data")).doesNotContainKey("color");
    }
}
