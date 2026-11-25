package it.vitalegi.spesucce.category;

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
class CategoryResourceTest extends ApiTest {

    @Test
    void given_owner_when_createExpenseCategory_then_categoryIsCreated() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").body(Map.of("name", "Spesa", "type", "EXPENSE"))
                .when().post("/boards/{id}/categories", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.jsonPath().getString("name")).isEqualTo("Spesa");
        assertThat(response.jsonPath().getString("type")).isEqualTo("EXPENSE");
    }

    @Test
    void given_missingType_when_createCategory_then_returns400() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").body(Map.of("name", "Spesa"))
                .when().post("/boards/{id}/categories", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_unknownType_when_createCategory_then_returns400() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").body(Map.of("name", "Spesa", "type", "OTHER"))
                .when().post("/boards/{id}/categories", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_sameNameAndType_when_createCategory_then_returns409() {
        // given
        long boardId = createBoard("alice", "Casa");
        createCategory("alice", boardId, "Regali", "EXPENSE");

        // when
        Response response = as("alice").body(Map.of("name", "regali", "type", "EXPENSE"))
                .when().post("/boards/{id}/categories", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void given_sameNameDifferentType_when_createCategory_then_categoryIsCreated() {
        // given
        long boardId = createBoard("alice", "Casa");
        createCategory("alice", boardId, "Regali", "EXPENSE");

        // when
        Response response = as("alice").body(Map.of("name", "Regali", "type", "INCOME"))
                .when().post("/boards/{id}/categories", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
    }

    @Test
    void given_member_when_createCategory_then_returns403() {
        // given
        long boardId = createBoard("alice", "Casa");
        join(boardId, "alice", "bob");

        // when
        Response response = as("bob").body(Map.of("name", "Spesa", "type", "EXPENSE"))
                .when().post("/boards/{id}/categories", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void given_member_when_listCategories_then_returnsSortedByTypeAndName() {
        // given
        long boardId = createBoard("alice", "Casa");
        createCategory("alice", boardId, "Spesa", "EXPENSE");
        createCategory("alice", boardId, "Stipendio", "INCOME");
        createCategory("alice", boardId, "Bollette", "EXPENSE");
        join(boardId, "alice", "bob");

        // when
        Response response = as("bob").when().get("/boards/{id}/categories", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getList("name", String.class)).containsExactly("Bollette", "Spesa", "Stipendio");
    }

    @Test
    void given_owner_when_renameCategory_then_nameChangesAndTypeIsKept() {
        // given
        long boardId = createBoard("alice", "Casa");
        long categoryId = createCategory("alice", boardId, "Spesa", "EXPENSE");

        // when
        Response response = as("alice").body(Map.of("name", "Supermercato"))
                .when().put("/boards/{id}/categories/{categoryId}", boardId, categoryId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("name")).isEqualTo("Supermercato");
        assertThat(response.jsonPath().getString("type")).isEqualTo("EXPENSE");
    }

    @Test
    void given_categoryOfAnotherBoard_when_renameCategory_then_returns404() {
        // given
        long boardId = createBoard("alice", "Casa");
        long foreign = createCategory("alice", createBoard("alice", "Altra"), "Spesa", "EXPENSE");

        // when
        Response response = as("alice").body(Map.of("name", "X"))
                .when().put("/boards/{id}/categories/{categoryId}", boardId, foreign);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_owner_when_deleteCategoryWithoutEntries_then_categoryIsRemoved() {
        // given
        long boardId = createBoard("alice", "Casa");
        long categoryId = createCategory("alice", boardId, "Spesa", "EXPENSE");

        // when
        Response response = as("alice").when().delete("/boards/{id}/categories/{categoryId}", boardId, categoryId);

        // then
        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(as("alice").when().get("/boards/{id}/categories", boardId).jsonPath().getList("id")).isEmpty();
    }

    @Test
    void given_member_when_deleteCategory_then_returns403() {
        // given
        long boardId = createBoard("alice", "Casa");
        long categoryId = createCategory("alice", boardId, "Spesa", "EXPENSE");
        join(boardId, "alice", "bob");

        // when
        Response response = as("bob").when().delete("/boards/{id}/categories/{categoryId}", boardId, categoryId);

        // then
        assertThat(response.statusCode()).isEqualTo(403);
    }
}
