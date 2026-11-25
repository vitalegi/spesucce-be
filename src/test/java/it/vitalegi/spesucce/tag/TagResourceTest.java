package it.vitalegi.spesucce.tag;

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
class TagResourceTest extends ApiTest {

    @Test
    void given_owner_when_createTag_then_tagIsCreated() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").body(Map.of("name", "vacanza-2026"))
                .when().post("/boards/{id}/tags", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.jsonPath().getString("name")).isEqualTo("vacanza-2026");
    }

    @Test
    void given_blankName_when_createTag_then_returns400() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").body(Map.of("name", ""))
                .when().post("/boards/{id}/tags", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_duplicateNameIgnoringCase_when_createTag_then_returns409() {
        // given
        long boardId = createBoard("alice", "Casa");
        createTag("alice", boardId, "Vacanza");

        // when
        Response response = as("alice").body(Map.of("name", "vacanza"))
                .when().post("/boards/{id}/tags", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void given_member_when_createTag_then_returns403() {
        // given
        long boardId = createBoard("alice", "Casa");
        join(boardId, "alice", "bob");

        // when
        Response response = as("bob").body(Map.of("name", "bob"))
                .when().post("/boards/{id}/tags", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void given_member_when_listTags_then_returnsBoardTagsSortedByName() {
        // given
        long boardId = createBoard("alice", "Casa");
        createTag("alice", boardId, "regali");
        createTag("alice", boardId, "auto");
        createTag("alice", createBoard("alice", "Altra"), "altro");
        join(boardId, "alice", "bob");

        // when
        Response response = as("bob").when().get("/boards/{id}/tags", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getList("name", String.class)).containsExactly("auto", "regali");
    }

    @Test
    void given_owner_when_renameTag_then_tagIsRenamed() {
        // given
        long boardId = createBoard("alice", "Casa");
        long tagId = createTag("alice", boardId, "auto");

        // when
        Response response = as("alice").body(Map.of("name", "macchina"))
                .when().put("/boards/{id}/tags/{tagId}", boardId, tagId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("name")).isEqualTo("macchina");
    }

    @Test
    void given_tagOfAnotherBoard_when_deleteTag_then_returns404() {
        // given
        long boardId = createBoard("alice", "Casa");
        long foreign = createTag("alice", createBoard("alice", "Altra"), "altro");

        // when
        Response response = as("alice").when().delete("/boards/{id}/tags/{tagId}", boardId, foreign);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_owner_when_deleteTag_then_tagIsRemoved() {
        // given
        long boardId = createBoard("alice", "Casa");
        long tagId = createTag("alice", boardId, "auto");

        // when
        Response response = as("alice").when().delete("/boards/{id}/tags/{tagId}", boardId, tagId);

        // then
        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(as("alice").when().get("/boards/{id}/tags", boardId).jsonPath().getList("id")).isEmpty();
    }
}
