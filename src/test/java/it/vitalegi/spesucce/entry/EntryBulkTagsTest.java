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

/** BE-23: tag e descrizione nelle operazioni in blocco. */
@QuarkusTest
@TestProfile(SandboxProfile.class)
class EntryBulkTagsTest extends EntryFixture {

    long first;
    long second;
    long untouched;
    long casa;

    @BeforeEach
    void setUp() {
        givenBoard();
        casa = createTag("alice", boardId, "casa");
        first = createEntry("alice", entry("2026-11-01", intesa, spesa, "10", "a", List.of(vacanza)));
        second = createEntry("alice", entry("2026-11-02", intesa, spesa, "20", "b", List.of(auto, casa)));
        untouched = createEntry("alice", entry("2026-11-03", intesa, spesa, "30", "c", List.of(casa)));
    }

    Response bulkUpdate(Map<String, Object> body) {
        Map<String, Object> request = new HashMap<>(body);
        request.putIfAbsent("entryIds", List.of(first, second));
        return as("bob").body(request).when().post("/boards/{id}/entries/bulk-update", boardId);
    }

    List<Long> tagsOf(long entryId) {
        return as("alice").when().get("/boards/{id}/entries/{e}", boardId, entryId).jsonPath()
                .getList("tagIds", Long.class);
    }

    String descriptionOf(long entryId) {
        return as("alice").when().get("/boards/{id}/entries/{e}", boardId, entryId).jsonPath()
                .getString("description");
    }

    @Test
    void given_selectedEntries_when_addTags_then_theyAreAddedKeepingTheOtherTags() {
        // given entries with different tags

        // when
        Response response = bulkUpdate(Map.of("addTagIds", List.of(casa)));

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getInt("count")).isEqualTo(2);
        assertThat(tagsOf(first)).containsExactlyInAnyOrder(vacanza, casa);
        assertThat(tagsOf(second)).containsExactlyInAnyOrder(auto, casa);
        assertThat(tagsOf(untouched)).containsExactly(casa);
    }

    @Test
    void given_selectedEntries_when_removeTags_then_onlyThoseTagsAreRemoved() {
        // given entries with different tags

        // when
        Response response = bulkUpdate(Map.of("removeTagIds", List.of(casa, vacanza)));

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(tagsOf(first)).isEmpty();
        assertThat(tagsOf(second)).containsExactly(auto);
        assertThat(tagsOf(untouched)).containsExactly(casa);
    }

    @Test
    void given_selectedEntries_when_setDescription_then_allGetTheSameTrimmedDescription() {
        // given different descriptions

        // when
        Response response = bulkUpdate(Map.of("description", "  spesa del mese "));

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(descriptionOf(first)).isEqualTo("spesa del mese");
        assertThat(descriptionOf(second)).isEqualTo("spesa del mese");
        assertThat(descriptionOf(untouched)).isEqualTo("c");
    }

    @Test
    void given_selectedEntries_when_setEmptyDescription_then_descriptionsAreCleared() {
        // given different descriptions

        // when
        Response response = bulkUpdate(Map.of("description", ""));

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(descriptionOf(first)).isNull();
        assertThat(descriptionOf(second)).isNull();
    }

    @Test
    void given_onlyTagChanges_when_bulkUpdate_then_accountCategoryAndDescriptionAreUnchanged() {
        // given entries on intesa/spesa

        // when
        bulkUpdate(Map.of("addTagIds", List.of(auto))).then().statusCode(200);

        // then
        Response entry = as("alice").when().get("/boards/{id}/entries/{e}", boardId, first);
        assertThat(entry.jsonPath().getLong("accountId")).isEqualTo(intesa);
        assertThat(entry.jsonPath().getLong("categoryId")).isEqualTo(spesa);
        assertThat(entry.jsonPath().getString("description")).isEqualTo("a");
        assertThat(entry.jsonPath().getString("updatedBy")).isEqualTo("bob");
    }

    @Test
    void given_tagOfAnotherBoard_when_addTags_then_returns404AndNothingChanges() {
        // given
        long otherBoard = createBoard("alice", "Altra");
        long foreign = createTag("alice", otherBoard, "estero");

        // when
        Response response = bulkUpdate(Map.of("addTagIds", List.of(foreign), "description", "x"));

        // then
        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(tagsOf(first)).containsExactly(vacanza);
        assertThat(descriptionOf(first)).isEqualTo("a");
    }

    @Test
    void given_sameTagToAddAndRemove_when_bulkUpdate_then_returns400() {
        // given

        // when
        Response response = bulkUpdate(Map.of("addTagIds", List.of(casa), "removeTagIds", List.of(casa)));

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_emptyTagListsOnly_when_bulkUpdate_then_returns400() {
        // given

        // when
        Response response = bulkUpdate(Map.of("addTagIds", List.of(), "removeTagIds", List.of()));

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_bulkTagChange_when_audit_then_eachEntryIsLoggedWithItsNewTags() {
        // given

        // when
        bulkUpdate(Map.of("addTagIds", List.of(casa))).then().statusCode(200);

        // then
        Response audit = as("alice").queryParam("entityType", "ENTRY").queryParam("action", "UPDATE")
                .when().get("/boards/{id}/audit", boardId);
        assertThat(audit.jsonPath().getList("items.entityId", Long.class)).containsExactlyInAnyOrder(first, second);
        assertThat(audit.jsonPath().getList("items.find { it.entityId == " + first + " }.data.tagIds", Long.class))
                .containsExactlyInAnyOrder(vacanza, casa);
    }
}
