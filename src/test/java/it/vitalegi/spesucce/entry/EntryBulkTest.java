package it.vitalegi.spesucce.entry;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import it.vitalegi.spesucce.support.SandboxProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(SandboxProfile.class)
class EntryBulkTest extends EntryFixture {

    long first;
    long second;
    long third;

    @BeforeEach
    void setUp() {
        givenBoard();
        first = createEntry("alice", entry("2026-11-01", intesa, spesa, "10", "a", List.of()));
        second = createEntry("alice", entry("2026-11-02", intesa, spesa, "20", "b", List.of()));
        third = createEntry("alice", entry("2026-11-03", intesa, spesa, "30", "c", List.of()));
    }

    private Response getEntry(long entryId) {
        return as("alice").when().get("/boards/{id}/entries/{entryId}", boardId, entryId);
    }

    @Test
    void given_selectedEntries_when_bulkDelete_then_onlySelectedAreRemoved() {
        // given
        Map<String, Object> body = Map.of("entryIds", List.of(first, third));

        // when
        Response response = as("bob").body(body).when().post("/boards/{id}/entries/bulk-delete", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getInt("count")).isEqualTo(2);
        assertThat(getEntry(first).statusCode()).isEqualTo(404);
        assertThat(getEntry(second).statusCode()).isEqualTo(200);
        assertThat(getEntry(third).statusCode()).isEqualTo(404);
    }

    @Test
    void given_entryOfAnotherBoard_when_bulkDelete_then_returns404AndNothingIsDeleted() {
        // given
        long otherBoard = createBoard("alice", "Altra");
        long otherAccount = createAccount("alice", otherBoard, "Altro");
        long otherCategory = createCategory("alice", otherBoard, "Altro", "EXPENSE");
        long foreign = as("alice").body(entry("2026-11-01", otherAccount, otherCategory, "5", null, List.of()))
                .when().post("/boards/{id}/entries", otherBoard).then().statusCode(201)
                .extract().jsonPath().getLong("id");
        Map<String, Object> body = Map.of("entryIds", List.of(first, foreign));

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/entries/bulk-delete", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(getEntry(first).statusCode()).isEqualTo(200);
    }

    @Test
    void given_emptySelection_when_bulkDelete_then_returns400() {
        // given
        Map<String, Object> body = Map.of("entryIds", List.of());

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/entries/bulk-delete", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_nonMember_when_bulkDelete_then_returns404() {
        // given
        Map<String, Object> body = Map.of("entryIds", List.of(first));

        // when
        Response response = as("mallory").body(body).when().post("/boards/{id}/entries/bulk-delete", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(getEntry(first).statusCode()).isEqualTo(200);
    }

    @Test
    void given_selectedEntries_when_bulkChangeAccount_then_onlyAccountChanges() {
        // given
        Map<String, Object> body = Map.of("entryIds", List.of(first, second), "accountId", contanti);

        // when
        Response response = as("bob").body(body).when().post("/boards/{id}/entries/bulk-update", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getInt("count")).isEqualTo(2);
        assertThat(getEntry(first).jsonPath().getLong("accountId")).isEqualTo(contanti);
        assertThat(getEntry(first).jsonPath().getLong("categoryId")).isEqualTo(spesa);
        assertThat(getEntry(first).jsonPath().getString("updatedBy")).isEqualTo("bob");
        assertThat(getEntry(second).jsonPath().getLong("accountId")).isEqualTo(contanti);
        assertThat(getEntry(third).jsonPath().getLong("accountId")).isEqualTo(intesa);
    }

    @Test
    void given_selectedEntries_when_bulkChangeCategory_then_onlyCategoryChanges() {
        // given
        Map<String, Object> body = Map.of("entryIds", List.of(third), "categoryId", stipendio);

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/entries/bulk-update", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(getEntry(third).jsonPath().getLong("categoryId")).isEqualTo(stipendio);
        assertThat(getEntry(third).jsonPath().getLong("accountId")).isEqualTo(intesa);
    }

    @Test
    void given_neitherAccountNorCategory_when_bulkUpdate_then_returns400() {
        // given
        Map<String, Object> body = new HashMap<>();
        body.put("entryIds", List.of(first));

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/entries/bulk-update", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_accountOfAnotherBoard_when_bulkUpdate_then_returns404AndNothingChanges() {
        // given
        long foreignAccount = createAccount("alice", createBoard("alice", "Altra"), "Altro");
        Map<String, Object> body = Map.of("entryIds", List.of(first), "accountId", foreignAccount);

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/entries/bulk-update", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(getEntry(first).jsonPath().getLong("accountId")).isEqualTo(intesa);
    }
}
