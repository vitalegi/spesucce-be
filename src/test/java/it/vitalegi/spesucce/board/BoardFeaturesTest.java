package it.vitalegi.spesucce.board;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import it.vitalegi.spesucce.support.ApiTest;
import it.vitalegi.spesucce.support.SandboxProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** BE-24: funzionalita' abilitabili per board (obiettivi opzionali). */
@QuarkusTest
@TestProfile(SandboxProfile.class)
class BoardFeaturesTest extends ApiTest {

    long createBoard(Map<String, Object> features) {
        Map<String, Object> body = new HashMap<>(Map.of("name", "Casa", "currency", "EUR"));
        if (features != null) {
            body.put("features", features);
        }
        return as("alice").body(body).when().post("/boards").then().statusCode(201)
                .extract().jsonPath().getLong("id");
    }

    Response setFeatures(String user, long boardId, Map<String, Object> body) {
        return as(user).body(body).when().put("/boards/{id}/features", boardId);
    }

    void createGoal(long boardId, long accountId) {
        as("alice").body(Map.of("shares", List.of(Map.of("accountId", accountId, "percentage", "100"))))
                .when().post("/boards/{id}/goals", boardId).then().statusCode(201);
    }

    long boardId;
    long intesa;

    @BeforeEach
    void setUp() {
        boardId = createBoard(null);
        intesa = createAccount("alice", boardId, "Intesa");
        join(boardId, "alice", "bob");
    }

    @Test
    void given_noFeaturesInRequest_when_createBoard_then_goalsAreEnabled() {
        // given the board of setUp

        // when
        Response response = as("bob").when().get("/boards/{id}", boardId);

        // then
        assertThat(response.jsonPath().getBoolean("features.goals")).isTrue();
    }

    @Test
    void given_goalsDisabledAtCreation_when_goalEndpointsAreCalled_then_theyAnswer404() {
        // given
        long board = createBoard(Map.of("goals", false));
        long account = createAccount("alice", board, "Intesa");

        // when
        int list = as("alice").when().get("/boards/{id}/goals", board).statusCode();
        int status = as("alice").when().get("/boards/{id}/goals/status", board).statusCode();
        int create = as("alice").body(Map.of("shares", List.of(Map.of("accountId", account, "percentage", "100"))))
                .when().post("/boards/{id}/goals", board).statusCode();

        // then
        assertThat(as("alice").when().get("/boards/{id}", board).jsonPath().getBoolean("features.goals")).isFalse();
        assertThat(List.of(list, status, create)).containsOnly(404);
    }

    @Test
    void given_goalsDisabled_when_ownerEnablesThem_then_goalsCanBeUsed() {
        // given
        long board = createBoard(Map.of("goals", false));

        // when
        Response response = setFeatures("alice", board, Map.of("goals", true));

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getBoolean("features.goals")).isTrue();
        assertThat(as("alice").when().get("/boards/{id}/goals", board).statusCode()).isEqualTo(200);
    }

    @Test
    void given_noGoalsDefined_when_disableGoals_then_noConfirmationIsNeeded() {
        // given no goals

        // when
        Response response = setFeatures("alice", boardId, Map.of("goals", false));

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getBoolean("features.goals")).isFalse();
    }

    @Test
    void given_goalsDefined_when_disableWithoutConfirmation_then_returns409WithTheDataToDeleteAndKeepsThem() {
        // given
        createGoal(boardId, intesa);

        // when
        Response response = setFeatures("alice", boardId, Map.of("goals", false));

        // then
        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(response.jsonPath().getInt("goals")).isEqualTo(1);
        assertThat(as("alice").when().get("/boards/{id}/goals", boardId).jsonPath().getList("id")).hasSize(1);
    }

    @Test
    void given_goalsDefined_when_disableWithConfirmation_then_goalsAreDeleted() {
        // given
        createGoal(boardId, intesa);

        // when
        Response response = setFeatures("alice", boardId, Map.of("goals", false, "confirmDataLoss", true));

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        setFeatures("alice", boardId, Map.of("goals", true)).then().statusCode(200);
        assertThat(as("alice").when().get("/boards/{id}/goals", boardId).jsonPath().getList("id")).isEmpty();
        Response audit = as("alice").queryParam("entityType", "GOAL").queryParam("action", "DELETE")
                .when().get("/boards/{id}/audit", boardId);
        assertThat(audit.jsonPath().getLong("total")).isEqualTo(1);
    }

    @Test
    void given_member_when_changeFeatures_then_returns403() {
        // given a member

        // when
        Response response = setFeatures("bob", boardId, Map.of("goals", false));

        // then
        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void given_featuresChanged_when_listBoards_then_featuresAreReported() {
        // given
        setFeatures("alice", boardId, Map.of("goals", false)).then().statusCode(200);

        // when
        Response response = as("bob").when().get("/boards");

        // then
        assertThat(response.jsonPath().getBoolean("find { it.id == " + boardId + " }.features.goals")).isFalse();
    }
}
