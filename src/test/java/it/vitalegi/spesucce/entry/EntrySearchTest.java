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
class EntrySearchTest extends EntryFixture {

    long esselunga;
    long benzina;
    long hotel;
    long busta;

    @BeforeEach
    void setUp() {
        givenBoard();
        esselunga = createEntry("alice", entry("2026-11-01", intesa, spesa, "42.50", "Esselunga", List.of()));
        benzina = createEntry("alice", entry("2026-11-03", contanti, spesa, "60.00", "Benzina", List.of(auto, vacanza)));
        hotel = createEntry("bob", entry("2026-11-02", intesa, spesa, "300.00", "Hotel Rimini", List.of(vacanza)));
        busta = createEntry("alice", entry("2026-11-05", intesa, stipendio, "1500.00", "Busta paga", List.of()));
    }

    private List<Long> ids(Response response) {
        return response.jsonPath().getList("items.id", Long.class);
    }

    @Test
    void given_entries_when_listWithoutParameters_then_sortedByDateDescending() {
        // given
        // four entries on different dates

        // when
        Response response = as("alice").when().get("/boards/{id}/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(ids(response)).containsExactly(busta, benzina, hotel, esselunga);
        assertThat(response.jsonPath().getInt("total")).isEqualTo(4);
    }

    @Test
    void given_entries_when_searchDescriptionIgnoringCase_then_returnsMatches() {
        // given
        String search = "RIMINI";

        // when
        Response response = as("alice").queryParam("search", search).when().get("/boards/{id}/entries", boardId);

        // then
        assertThat(ids(response)).containsExactly(hotel);
    }

    @Test
    void given_entries_when_filterByTag_then_returnsEntriesWithThatTag() {
        // given
        long tag = vacanza;

        // when
        Response response = as("alice").queryParam("tagIds", tag).when().get("/boards/{id}/entries", boardId);

        // then
        assertThat(ids(response)).containsExactly(benzina, hotel);
    }

    @Test
    void given_entries_when_filterByAccountAndDateRange_then_returnsMatches() {
        // given
        String from = "2026-11-02";
        String to = "2026-11-05";

        // when
        Response response = as("alice").queryParam("accountId", intesa).queryParam("from", from)
                .queryParam("to", to).when().get("/boards/{id}/entries", boardId);

        // then
        assertThat(ids(response)).containsExactly(busta, hotel);
    }

    @Test
    void given_entries_when_filterByCategory_then_returnsMatches() {
        // given
        long category = stipendio;

        // when
        Response response = as("alice").queryParam("categoryId", category).when().get("/boards/{id}/entries", boardId);

        // then
        assertThat(ids(response)).containsExactly(busta);
    }

    @Test
    void given_entries_when_sortByAmountAscending_then_sortedByAmount() {
        // given
        String sort = "amount";

        // when
        Response response = as("alice").queryParam("sort", sort).queryParam("dir", "asc")
                .when().get("/boards/{id}/entries", boardId);

        // then
        assertThat(ids(response)).containsExactly(esselunga, benzina, hotel, busta);
    }

    @Test
    void given_entries_when_sortByDescription_then_sortedAlphabetically() {
        // given
        String sort = "description";

        // when
        Response response = as("alice").queryParam("sort", sort).queryParam("dir", "asc")
                .when().get("/boards/{id}/entries", boardId);

        // then
        assertThat(ids(response)).containsExactly(benzina, busta, esselunga, hotel);
    }

    @Test
    void given_entries_when_sortByTag_then_sortedByFirstTagNameWithUntaggedLast() {
        // given
        String sort = "tag";

        // when
        Response response = as("alice").queryParam("sort", sort).queryParam("dir", "asc")
                .when().get("/boards/{id}/entries", boardId);

        // then
        assertThat(ids(response).subList(0, 2)).containsExactly(benzina, hotel);
        assertThat(ids(response).subList(2, 4)).containsExactlyInAnyOrder(esselunga, busta);
    }

    @Test
    void given_entries_when_requestSecondPage_then_returnsRemainingItemsAndTotal() {
        // given
        int size = 3;

        // when
        Response response = as("alice").queryParam("page", 1).queryParam("size", size)
                .when().get("/boards/{id}/entries", boardId);

        // then
        assertThat(ids(response)).containsExactly(esselunga);
        assertThat(response.jsonPath().getInt("total")).isEqualTo(4);
        assertThat(response.jsonPath().getInt("page")).isEqualTo(1);
        assertThat(response.jsonPath().getInt("size")).isEqualTo(3);
    }

    @Test
    void given_invalidSort_when_list_then_returns400() {
        // given
        String sort = "drop table";

        // when
        Response response = as("alice").queryParam("sort", sort).when().get("/boards/{id}/entries", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_entriesInAnotherBoard_when_list_then_areNotReturned() {
        // given
        long otherBoard = createBoard("alice", "Altra");

        // when
        Response response = as("alice").when().get("/boards/{id}/entries", otherBoard);

        // then
        assertThat(ids(response)).isEmpty();
        assertThat(response.jsonPath().getInt("total")).isZero();
    }
}
