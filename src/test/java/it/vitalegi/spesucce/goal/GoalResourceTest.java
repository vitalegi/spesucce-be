package it.vitalegi.spesucce.goal;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import it.vitalegi.spesucce.support.ApiTest;
import it.vitalegi.spesucce.support.SandboxProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(SandboxProfile.class)
class GoalResourceTest extends ApiTest {

    long boardId;
    long giorgio;
    long federica;
    long spesa;
    long stipendio;

    @BeforeEach
    void setUp() {
        boardId = createBoard("alice", "Casa");
        giorgio = createAccount("alice", boardId, "Giorgio");
        federica = createAccount("alice", boardId, "Federica");
        spesa = createCategory("alice", boardId, "Spesa", "EXPENSE");
        stipendio = createCategory("alice", boardId, "Stipendio", "INCOME");
        join(boardId, "alice", "bob");
    }

    Map<String, Object> goal(Long categoryId, String from, String to, String giorgioPct, String federicaPct) {
        Map<String, Object> body = new HashMap<>();
        body.put("categoryId", categoryId);
        body.put("validFrom", from);
        body.put("validTo", to);
        body.put("shares", List.of(
                Map.of("accountId", giorgio, "percentage", giorgioPct),
                Map.of("accountId", federica, "percentage", federicaPct)));
        return body;
    }

    long createGoal(Map<String, Object> body) {
        return as("alice").body(body).when().post("/boards/{id}/goals", boardId)
                .then().statusCode(201).extract().jsonPath().getLong("id");
    }

    BigDecimal share(Response response, String path, long accountId) {
        return new BigDecimal(response.jsonPath()
                .getString(path + "shares.find { it.accountId == " + accountId + " }.percentage"));
    }

    @Test
    void given_validDefaultGoal_when_create_then_goalIsCreatedWithShares() {
        // given
        Map<String, Object> body = goal(null, null, null, "60", "40");

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.jsonPath().getString("categoryId")).isNull();
        assertThat(response.jsonPath().getString("validFrom")).isNull();
        assertThat(share(response, "", giorgio)).isEqualByComparingTo("60");
        assertThat(share(response, "", federica)).isEqualByComparingTo("40");
    }

    @Test
    void given_categoryGoalWithRange_when_create_then_datesAndCategoryAreStored() {
        // given
        Map<String, Object> body = goal(spesa, "2026-12-05", "2026-12-25", "50", "50");

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.jsonPath().getLong("categoryId")).isEqualTo(spesa);
        assertThat(response.jsonPath().getString("validFrom")).isEqualTo("2026-12-05");
        assertThat(response.jsonPath().getString("validTo")).isEqualTo("2026-12-25");
    }

    @Test
    void given_sharesNotSummingTo100_when_create_then_returns400() {
        // given
        Map<String, Object> body = goal(null, null, null, "60", "30");

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_sharesWithinTolerance_when_create_then_goalIsCreated() {
        // given
        Map<String, Object> body = goal(null, null, null, "33.333333", "66.666666");

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
    }

    @Test
    void given_missingAccountShare_when_create_then_returns400() {
        // given
        Map<String, Object> body = goal(null, null, null, "60", "40");
        body.put("shares", List.of(Map.of("accountId", giorgio, "percentage", "100")));

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_duplicateAccountShare_when_create_then_returns400() {
        // given
        Map<String, Object> body = goal(null, null, null, "60", "40");
        body.put("shares", List.of(
                Map.of("accountId", giorgio, "percentage", "50"),
                Map.of("accountId", giorgio, "percentage", "50"),
                Map.of("accountId", federica, "percentage", "0")));

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_accountOfAnotherBoard_when_create_then_returns404() {
        // given
        long foreign = createAccount("alice", createBoard("alice", "Altra"), "Altro");
        Map<String, Object> body = goal(null, null, null, "60", "40");
        body.put("shares", List.of(
                Map.of("accountId", giorgio, "percentage", "50"),
                Map.of("accountId", federica, "percentage", "50"),
                Map.of("accountId", foreign, "percentage", "0")));

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_negativeOrOver100Percentage_when_create_then_returns400() {
        // given
        Map<String, Object> body = goal(null, null, null, "120", "-20");

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_onlyOneDate_when_create_then_returns400() {
        // given
        Map<String, Object> body = goal(null, "2026-12-01", null, "50", "50");

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_fromAfterTo_when_create_then_returns400() {
        // given
        Map<String, Object> body = goal(null, "2026-12-10", "2026-12-01", "50", "50");

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_incomeCategory_when_create_then_returns400() {
        // given
        Map<String, Object> body = goal(stipendio, null, null, "50", "50");

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_categoryOfAnotherBoard_when_create_then_returns404() {
        // given
        long foreign = createCategory("alice", createBoard("alice", "Altra"), "Altro", "EXPENSE");
        Map<String, Object> body = goal(foreign, null, null, "50", "50");

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_existingDefaultInSameScope_when_createAnotherDefault_then_returns409() {
        // given
        createGoal(goal(null, null, null, "50", "50"));

        // when
        Response response = as("alice").body(goal(null, null, null, "60", "40"))
                .when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void given_globalDefault_when_createCategoryDefault_then_goalIsCreated() {
        // given
        createGoal(goal(null, null, null, "50", "50"));

        // when
        Response response = as("alice").body(goal(spesa, null, null, "70", "30"))
                .when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
    }

    @Test
    void given_overlappingRangeInSameScope_when_create_then_returns409() {
        // given
        createGoal(goal(null, "2026-12-01", "2026-12-10", "50", "50"));

        // when
        Response response = as("alice").body(goal(null, "2026-12-10", "2026-12-20", "60", "40"))
                .when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void given_adjacentRangeInSameScope_when_create_then_goalIsCreated() {
        // given
        createGoal(goal(null, "2026-12-01", "2026-12-10", "50", "50"));

        // when
        Response response = as("alice").body(goal(null, "2026-12-11", "2026-12-20", "60", "40"))
                .when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
    }

    @Test
    void given_member_when_create_then_returns403() {
        // given
        Map<String, Object> body = goal(null, null, null, "50", "50");

        // when
        Response response = as("bob").body(body).when().post("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void given_nonMember_when_list_then_returns404() {
        // given
        createGoal(goal(null, null, null, "50", "50"));

        // when
        Response response = as("mallory").when().get("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_goals_when_memberLists_then_allGoalsWithSharesAreReturned() {
        // given
        createGoal(goal(null, null, null, "50", "50"));
        createGoal(goal(spesa, "2026-12-01", "2026-12-31", "70", "30"));

        // when
        Response response = as("bob").when().get("/boards/{id}/goals", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getList("id")).hasSize(2);
        assertThat(response.jsonPath().getList("shares[0].accountId")).hasSize(2);
    }

    @Test
    void given_existingGoal_when_update_then_rangeAndSharesAreReplaced() {
        // given
        long goalId = createGoal(goal(null, "2026-12-01", "2026-12-10", "50", "50"));

        // when
        Response response = as("alice").body(goal(null, "2026-12-01", "2026-12-15", "80", "20"))
                .when().put("/boards/{id}/goals/{goalId}", boardId, goalId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("validTo")).isEqualTo("2026-12-15");
        assertThat(share(response, "", giorgio)).isEqualByComparingTo("80");
    }

    @Test
    void given_existingGoal_when_updateDoesNotOverlapItself_then_noConflict() {
        // given
        long goalId = createGoal(goal(null, null, null, "50", "50"));

        // when
        Response response = as("alice").body(goal(null, null, null, "40", "60"))
                .when().put("/boards/{id}/goals/{goalId}", boardId, goalId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
    }

    @Test
    void given_existingGoal_when_delete_then_goalIsRemoved() {
        // given
        long goalId = createGoal(goal(null, null, null, "50", "50"));

        // when
        Response response = as("alice").when().delete("/boards/{id}/goals/{goalId}", boardId, goalId);

        // then
        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(as("alice").when().get("/boards/{id}/goals/{goalId}", boardId, goalId).statusCode())
                .isEqualTo(404);
    }

    @Test
    void given_goalOfAnotherBoard_when_get_then_returns404() {
        // given
        long goalId = createGoal(goal(null, null, null, "50", "50"));
        long other = createBoard("alice", "Altra");

        // when
        Response response = as("alice").when().get("/boards/{id}/goals/{goalId}", other, goalId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_accountCreatedAfterGoal_when_get_then_newAccountHasZeroShare() {
        // given
        long goalId = createGoal(goal(null, null, null, "50", "50"));
        long contanti = createAccount("alice", boardId, "Contanti");

        // when
        Response response = as("alice").when().get("/boards/{id}/goals/{goalId}", boardId, goalId);

        // then
        assertThat(response.jsonPath().getList("shares.accountId")).hasSize(3);
        assertThat(share(response, "", contanti)).isEqualByComparingTo("0");
    }

    @Test
    void given_allScopes_when_applicable_then_precedenceIsCategoryRangeThenCategoryDefaultThenGlobal() {
        // given
        long globalDefault = createGoal(goal(null, null, null, "50", "50"));
        long globalRange = createGoal(goal(null, "2026-12-01", "2026-12-31", "60", "40"));
        long categoryDefault = createGoal(goal(spesa, null, null, "70", "30"));
        long categoryRange = createGoal(goal(spesa, "2026-12-10", "2026-12-20", "80", "20"));

        // when
        long inCategoryRange = applicable("2026-12-15", spesa);
        long categoryOutsideRange = applicable("2026-11-15", spesa);
        long noCategoryInRange = applicable("2026-12-15", null);
        long noCategoryOutsideRange = applicable("2027-01-15", null);

        // then
        assertThat(inCategoryRange).isEqualTo(categoryRange);
        assertThat(categoryOutsideRange).isEqualTo(categoryDefault);
        assertThat(noCategoryInRange).isEqualTo(globalRange);
        assertThat(noCategoryOutsideRange).isEqualTo(globalDefault);
    }

    @Test
    void given_noGoals_when_applicable_then_returns204() {
        // given no goals

        // when
        Response response = as("bob").queryParam("date", "2026-12-15")
                .when().get("/boards/{id}/goals/applicable", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(204);
    }

    @Test
    void given_goalWithCategory_when_categoryIsDeleted_then_goalIsDeletedToo() {
        // given
        long goalId = createGoal(goal(spesa, null, null, "50", "50"));

        // when
        as("alice").when().delete("/boards/{id}/categories/{c}", boardId, spesa).then().statusCode(204);

        // then
        assertThat(as("alice").when().get("/boards/{id}/goals/{goalId}", boardId, goalId).statusCode())
                .isEqualTo(404);
    }

    long applicable(String date, Long categoryId) {
        var request = as("bob").queryParam("date", date);
        if (categoryId != null) {
            request = request.queryParam("categoryId", categoryId);
        }
        return request.when().get("/boards/{id}/goals/applicable", boardId)
                .then().statusCode(200).extract().jsonPath().getLong("id");
    }
}
