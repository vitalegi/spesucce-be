package it.vitalegi.spesucce.entry;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import it.vitalegi.spesucce.support.SandboxProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(SandboxProfile.class)
class EntryResourceTest extends EntryFixture {

    @BeforeEach
    void setUp() {
        givenBoard();
    }

    @Test
    void given_validEntry_when_create_then_entryIsCreatedWithTags() {
        // given
        Map<String, Object> body = entry("2026-11-20", intesa, spesa, "42.50", "Esselunga", List.of(vacanza, auto));

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.jsonPath().getLong("id")).isPositive();
        assertThat(response.jsonPath().getString("date")).isEqualTo("2026-11-20");
        assertThat(response.jsonPath().getLong("accountId")).isEqualTo(intesa);
        assertThat(response.jsonPath().getLong("categoryId")).isEqualTo(spesa);
        assertThat(response.jsonPath().getString("categoryType")).isEqualTo("EXPENSE");
        assertThat(new BigDecimal(response.jsonPath().getString("amount"))).isEqualByComparingTo("42.50");
        assertThat(response.jsonPath().getString("description")).isEqualTo("Esselunga");
        assertThat(response.jsonPath().getList("tagIds", Long.class)).containsExactlyInAnyOrder(vacanza, auto);
    }

    @Test
    void given_member_when_createEntryOnAnyAccount_then_entryIsCreated() {
        // given
        Map<String, Object> body = entry("2026-11-20", intesa, spesa, "10", null, List.of());

        // when
        Response response = as("bob").body(body).when().post("/boards/{id}/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.jsonPath().getList("tagIds")).isEmpty();
    }

    @Test
    void given_nonMember_when_createEntry_then_returns404() {
        // given
        Map<String, Object> body = entry("2026-11-20", intesa, spesa, "10", null, List.of());

        // when
        Response response = as("mallory").body(body).when().post("/boards/{id}/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_zeroAmount_when_createEntry_then_returns400() {
        // given
        Map<String, Object> body = entry("2026-11-20", intesa, spesa, "0", null, List.of());

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_negativeAmount_when_createEntry_then_returns400() {
        // given
        Map<String, Object> body = entry("2026-11-20", intesa, spesa, "-5", null, List.of());

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_sixDecimals_when_createEntry_then_precisionIsKept() {
        // given
        Map<String, Object> body = entry("2026-11-20", intesa, spesa, "0.000001", null, List.of());

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(new BigDecimal(response.jsonPath().getString("amount"))).isEqualByComparingTo("0.000001");
    }

    @Test
    void given_moreThanSixDecimals_when_createEntry_then_returns400() {
        // given
        Map<String, Object> body = entry("2026-11-20", intesa, spesa, "1.0000001", null, List.of());

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_missingDate_when_createEntry_then_returns400() {
        // given
        Map<String, Object> body = entry(null, intesa, spesa, "10", null, List.of());

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_accountOfAnotherBoard_when_createEntry_then_returns404() {
        // given
        long otherBoard = createBoard("alice", "Altra");
        long foreignAccount = createAccount("alice", otherBoard, "Altro");
        Map<String, Object> body = entry("2026-11-20", foreignAccount, spesa, "10", null, List.of());

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_categoryOfAnotherBoard_when_createEntry_then_returns404() {
        // given
        long otherBoard = createBoard("alice", "Altra");
        long foreignCategory = createCategory("alice", otherBoard, "Altro", "EXPENSE");
        Map<String, Object> body = entry("2026-11-20", intesa, foreignCategory, "10", null, List.of());

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_tagOfAnotherBoard_when_createEntry_then_returns404() {
        // given
        long otherBoard = createBoard("alice", "Altra");
        long foreignTag = createTag("alice", otherBoard, "altro");
        Map<String, Object> body = entry("2026-11-20", intesa, spesa, "10", null, List.of(vacanza, foreignTag));

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_existingEntry_when_get_then_returnsEntry() {
        // given
        long entryId = createEntry("alice", entry("2026-11-20", intesa, spesa, "10", "pane", List.of(auto)));

        // when
        Response response = as("bob").when().get("/boards/{id}/entries/{entryId}", boardId, entryId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("description")).isEqualTo("pane");
    }

    @Test
    void given_entryOfAnotherBoard_when_get_then_returns404() {
        // given
        long entryId = createEntry("alice", entry("2026-11-20", intesa, spesa, "10", null, List.of()));
        long otherBoard = createBoard("alice", "Altra");

        // when
        Response response = as("alice").when().get("/boards/{id}/entries/{entryId}", otherBoard, entryId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_existingEntry_when_updateByMember_then_fieldsAndTagsAreReplaced() {
        // given
        long entryId = createEntry("alice", entry("2026-11-20", intesa, spesa, "10", "pane", List.of(auto)));

        // when
        Response response = as("bob")
                .body(entry("2026-11-21", contanti, stipendio, "1500", "novembre", List.of(vacanza)))
                .when().put("/boards/{id}/entries/{entryId}", boardId, entryId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("date")).isEqualTo("2026-11-21");
        assertThat(response.jsonPath().getLong("accountId")).isEqualTo(contanti);
        assertThat(response.jsonPath().getLong("categoryId")).isEqualTo(stipendio);
        assertThat(response.jsonPath().getString("categoryType")).isEqualTo("INCOME");
        assertThat(new BigDecimal(response.jsonPath().getString("amount"))).isEqualByComparingTo("1500");
        assertThat(response.jsonPath().getList("tagIds", Long.class)).containsExactly(vacanza);
    }

    @Test
    void given_existingEntry_when_delete_then_entryIsRemoved() {
        // given
        long entryId = createEntry("alice", entry("2026-11-20", intesa, spesa, "10", null, List.of(auto)));

        // when
        Response response = as("bob").when().delete("/boards/{id}/entries/{entryId}", boardId, entryId);

        // then
        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(as("alice").when().get("/boards/{id}/entries/{entryId}", boardId, entryId).statusCode())
                .isEqualTo(404);
    }

    @Test
    void given_entryCreatedByAliceAndUpdatedByBob_when_get_then_tracksAuthors() {
        // given
        long entryId = createEntry("alice", entry("2026-11-20", intesa, spesa, "10", null, List.of()));
        as("bob").body(entry("2026-11-20", intesa, spesa, "11", null, List.of()))
                .when().put("/boards/{id}/entries/{entryId}", boardId, entryId).then().statusCode(200);

        // when
        Response response = as("alice").when().get("/boards/{id}/entries/{entryId}", boardId, entryId);

        // then
        assertThat(response.jsonPath().getString("createdBy")).isEqualTo("alice");
        assertThat(response.jsonPath().getString("updatedBy")).isEqualTo("bob");
    }

    @Test
    void given_authorsWithDisplayNames_when_get_then_authorsAreDisplayNames() {
        // given
        long entryId = createEntry("alice", entry("2026-11-20", intesa, spesa, "10", null, List.of()));
        as("bob").body(entry("2026-11-20", intesa, spesa, "11", null, List.of()))
                .when().put("/boards/{id}/entries/{entryId}", boardId, entryId).then().statusCode(200);
        rename("alice", "Alice B.");
        rename("bob", "Roberto");

        // when
        Response response = as("alice").when().get("/boards/{id}/entries/{entryId}", boardId, entryId);

        // then
        assertThat(response.jsonPath().getString("createdBy")).isEqualTo("Alice B.");
        assertThat(response.jsonPath().getString("updatedBy")).isEqualTo("Roberto");
    }
}
