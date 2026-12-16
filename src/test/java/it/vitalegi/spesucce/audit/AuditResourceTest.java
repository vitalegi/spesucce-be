package it.vitalegi.spesucce.audit;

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
class AuditResourceTest extends ApiTest {

    long boardId;
    long intesa;
    long contanti;
    long spesa;

    @BeforeEach
    void setUp() {
        boardId = createBoard("alice", "Casa");
        intesa = createAccount("alice", boardId, "Intesa");
        contanti = createAccount("alice", boardId, "Contanti");
        spesa = createCategory("alice", boardId, "Spesa", "EXPENSE");
        join(boardId, "alice", "bob");
    }

    Map<String, Object> entry(String amount) {
        Map<String, Object> body = new HashMap<>();
        body.put("date", "2026-11-20");
        body.put("accountId", intesa);
        body.put("categoryId", spesa);
        body.put("amount", amount);
        body.put("description", "spesa");
        return body;
    }

    long createEntry(String user, String amount) {
        return as(user).body(entry(amount)).when().post("/boards/{id}/entries", boardId)
                .then().statusCode(201).extract().jsonPath().getLong("id");
    }

    Response audit(String user, Map<String, Object> query) {
        return as(user).queryParams(query).when().get("/boards/{id}/audit", boardId);
    }

    @Test
    void given_entryCreatedByMember_when_audit_then_creationIsLoggedWithAuthorAndSnapshot() {
        // given
        long entryId = createEntry("bob", "12.50");

        // when
        Response response = audit("alice", Map.of("entityType", "ENTRY"));

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getLong("total")).isEqualTo(1);
        assertThat(response.jsonPath().getString("items[0].action")).isEqualTo("CREATE");
        assertThat(response.jsonPath().getLong("items[0].entityId")).isEqualTo(entryId);
        assertThat(response.jsonPath().getString("items[0].user")).isEqualTo("bob");
        assertThat(new BigDecimal(response.jsonPath().getString("items[0].data.amount"))).isEqualByComparingTo("12.5");
        assertThat(response.jsonPath().getString("items[0].createdAt")).isNotNull();
    }

    @Test
    void given_entryUpdatedAndDeleted_when_auditForEntity_then_historyIsNewestFirst() {
        // given
        long entryId = createEntry("bob", "10");
        as("alice").body(entry("20")).when().put("/boards/{id}/entries/{e}", boardId, entryId)
                .then().statusCode(200);
        as("bob").when().delete("/boards/{id}/entries/{e}", boardId, entryId).then().statusCode(204);

        // when
        Response response = audit("bob", Map.of("entityType", "ENTRY", "entityId", entryId));

        // then
        assertThat(response.jsonPath().getList("items.action", String.class))
                .containsExactly("DELETE", "UPDATE", "CREATE");
        assertThat(response.jsonPath().getList("items.user", String.class)).containsExactly("bob", "alice", "bob");
        assertThat(new BigDecimal(response.jsonPath().getString("items[0].data.amount"))).isEqualByComparingTo("20");
    }

    @Test
    void given_bulkDelete_when_audit_then_eachEntryIsLogged() {
        // given
        long first = createEntry("bob", "1");
        long second = createEntry("bob", "2");
        as("bob").body(Map.of("entryIds", List.of(first, second)))
                .when().post("/boards/{id}/entries/bulk-delete", boardId).then().statusCode(200);

        // when
        Response response = audit("bob", Map.of("entityType", "ENTRY", "action", "DELETE"));

        // then
        assertThat(response.jsonPath().getList("items.entityId", Long.class)).containsExactlyInAnyOrder(first, second);
    }

    @Test
    void given_bulkUpdate_when_audit_then_eachEntryIsLoggedWithNewValues() {
        // given
        long first = createEntry("bob", "1");
        as("bob").body(Map.of("entryIds", List.of(first), "accountId", contanti))
                .when().post("/boards/{id}/entries/bulk-update", boardId).then().statusCode(200);

        // when
        Response response = audit("bob", Map.of("entityType", "ENTRY", "action", "UPDATE"));

        // then
        assertThat(response.jsonPath().getLong("items[0].data.accountId")).isEqualTo(contanti);
    }

    @Test
    void given_changesToSeveralEntities_when_auditWithoutFilters_then_allAreListed() {
        // given
        as("bob").body(Map.of("date", "2026-11-20", "fromAccountId", intesa, "toAccountId", contanti, "amount", "5"))
                .when().post("/boards/{id}/transfers", boardId).then().statusCode(201);
        createTag("alice", boardId, "casa");

        // when
        Response response = audit("bob", Map.of());

        // then
        assertThat(response.jsonPath().getList("items.entityType", String.class))
                .contains("ACCOUNT", "CATEGORY", "MEMBER", "TRANSFER", "TAG");
    }

    @Test
    void given_memberJoined_when_audit_then_memberCreationIsLogged() {
        // given: bob e' entrato nel setUp

        // when
        Response response = audit("alice", Map.of("entityType", "MEMBER"));

        // then
        assertThat(response.jsonPath().getString("items[0].action")).isEqualTo("CREATE");
        assertThat(response.jsonPath().getString("items[0].user")).isEqualTo("bob");
    }

    @Test
    void given_pageSize_when_audit_then_resultsArePaginated() {
        // given
        createEntry("bob", "1");
        createEntry("bob", "2");
        createEntry("bob", "3");

        // when
        Response response = audit("bob", Map.of("entityType", "ENTRY", "page", 1, "size", 2));

        // then
        assertThat(response.jsonPath().getLong("total")).isEqualTo(3);
        assertThat(response.jsonPath().getList("items")).hasSize(1);
    }

    @Test
    void given_invalidPageSize_when_audit_then_returns400() {
        // given no changes

        // when
        Response response = audit("bob", Map.of("size", 500));

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_unknownEntityType_when_audit_then_returns400() {
        // given no changes

        // when
        Response response = audit("bob", Map.of("entityType", "PIZZA"));

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_otherBoardChanges_when_audit_then_theyAreNotVisible() {
        // given
        long other = createBoard("alice", "Altra");
        createAccount("alice", other, "Altro");

        // when
        Response response = audit("alice", Map.of("entityType", "ACCOUNT"));

        // then
        assertThat(response.jsonPath().getLong("total")).isEqualTo(2);
    }

    @Test
    void given_nonMember_when_audit_then_returns404() {
        // given no changes

        // when
        Response response = audit("mallory", Map.of());

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_authorWithDisplayName_when_audit_then_userIsTheCurrentDisplayName() {
        // given
        createEntry("bob", "12.50");
        rename("bob", "Roberto");

        // when
        Response response = audit("alice", Map.of("entityType", "ENTRY"));

        // then
        assertThat(response.jsonPath().getString("items[0].user")).isEqualTo("Roberto");
    }
}
