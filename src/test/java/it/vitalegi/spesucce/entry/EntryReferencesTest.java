package it.vitalegi.spesucce.entry;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import it.vitalegi.spesucce.support.SandboxProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(SandboxProfile.class)
class EntryReferencesTest extends EntryFixture {

    @BeforeEach
    void setUp() {
        givenBoard();
    }

    @Test
    void given_accountWithEntries_when_deleteAccount_then_returns409() {
        // given
        createEntry("alice", entry("2026-11-01", intesa, spesa, "10", null, List.of()));

        // when
        Response response = as("alice").when().delete("/boards/{id}/accounts/{accountId}", boardId, intesa);

        // then
        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void given_categoryWithEntries_when_deleteCategory_then_returns409() {
        // given
        createEntry("alice", entry("2026-11-01", intesa, spesa, "10", null, List.of()));

        // when
        Response response = as("alice").when().delete("/boards/{id}/categories/{categoryId}", boardId, spesa);

        // then
        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void given_tagUsedByEntry_when_deleteTag_then_tagIsRemovedFromEntry() {
        // given
        long entryId = createEntry("alice", entry("2026-11-01", intesa, spesa, "10", null, List.of(auto, vacanza)));

        // when
        Response response = as("alice").when().delete("/boards/{id}/tags/{tagId}", boardId, auto);

        // then
        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(as("alice").when().get("/boards/{id}/entries/{entryId}", boardId, entryId)
                .jsonPath().getList("tagIds", Long.class)).containsExactly(vacanza);
    }

    @Test
    void given_boardWithEntries_when_purgedAfterDeletion_then_entriesAreRemoved() {
        // given
        createEntry("alice", entry("2026-11-01", intesa, spesa, "10", null, List.of(auto)));
        database.execute("UPDATE board SET deleted_at = now() - interval '31 days' WHERE id = " + boardId);

        // when
        database.execute("DELETE FROM board WHERE id = " + boardId);

        // then
        assertThat(database.queryLong("SELECT count(*) FROM entry")).isZero();
        assertThat(database.queryLong("SELECT count(*) FROM entry_tag")).isZero();
    }
}
