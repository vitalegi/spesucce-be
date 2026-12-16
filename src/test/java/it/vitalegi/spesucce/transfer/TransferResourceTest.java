package it.vitalegi.spesucce.transfer;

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
class TransferResourceTest extends ApiTest {

    long boardId;
    long giorgio;
    long federica;
    long contanti;

    @BeforeEach
    void setUp() {
        boardId = createBoard("alice", "Casa");
        giorgio = createAccount("alice", boardId, "Giorgio");
        federica = createAccount("alice", boardId, "Federica");
        contanti = createAccount("alice", boardId, "Contanti");
        join(boardId, "alice", "bob");
    }

    Map<String, Object> transfer(String date, long from, long to, String amount, String description) {
        Map<String, Object> body = new HashMap<>();
        body.put("date", date);
        body.put("fromAccountId", from);
        body.put("toAccountId", to);
        body.put("amount", amount);
        body.put("description", description);
        return body;
    }

    long createTransfer(String user, Map<String, Object> body) {
        return as(user).body(body).when().post("/boards/{id}/transfers", boardId)
                .then().statusCode(201).extract().jsonPath().getLong("id");
    }

    @Test
    void given_validTransfer_when_create_then_transferIsCreated() {
        // given
        Map<String, Object> body = transfer("2026-11-20", giorgio, federica, "150.00", "pareggio novembre");

        // when
        Response response = as("bob").body(body).when().post("/boards/{id}/transfers", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.jsonPath().getString("date")).isEqualTo("2026-11-20");
        assertThat(response.jsonPath().getLong("fromAccountId")).isEqualTo(giorgio);
        assertThat(response.jsonPath().getLong("toAccountId")).isEqualTo(federica);
        assertThat(new BigDecimal(response.jsonPath().getString("amount"))).isEqualByComparingTo("150");
        assertThat(response.jsonPath().getString("description")).isEqualTo("pareggio novembre");
        assertThat(response.jsonPath().getString("createdBy")).isEqualTo("bob");
    }

    @Test
    void given_sameAccountOnBothSides_when_create_then_returns400() {
        // given
        Map<String, Object> body = transfer("2026-11-20", giorgio, giorgio, "10", null);

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/transfers", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_nonPositiveAmount_when_create_then_returns400() {
        // given
        Map<String, Object> body = transfer("2026-11-20", giorgio, federica, "0", null);

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/transfers", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_accountOfAnotherBoard_when_create_then_returns404() {
        // given
        long foreign = createAccount("alice", createBoard("alice", "Altra"), "Altro");
        Map<String, Object> body = transfer("2026-11-20", giorgio, foreign, "10", null);

        // when
        Response response = as("alice").body(body).when().post("/boards/{id}/transfers", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_nonMember_when_create_then_returns404() {
        // given
        Map<String, Object> body = transfer("2026-11-20", giorgio, federica, "10", null);

        // when
        Response response = as("mallory").body(body).when().post("/boards/{id}/transfers", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_existingTransfer_when_update_then_fieldsAreReplaced() {
        // given
        long id = createTransfer("alice", transfer("2026-11-20", giorgio, federica, "10", null));

        // when
        Response response = as("bob").body(transfer("2026-11-21", federica, contanti, "20", "corretto"))
                .when().put("/boards/{id}/transfers/{transferId}", boardId, id);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getLong("fromAccountId")).isEqualTo(federica);
        assertThat(response.jsonPath().getLong("toAccountId")).isEqualTo(contanti);
        assertThat(response.jsonPath().getString("updatedBy")).isEqualTo("bob");
    }

    @Test
    void given_existingTransfer_when_delete_then_isRemoved() {
        // given
        long id = createTransfer("alice", transfer("2026-11-20", giorgio, federica, "10", null));

        // when
        Response response = as("bob").when().delete("/boards/{id}/transfers/{transferId}", boardId, id);

        // then
        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(as("alice").when().get("/boards/{id}/transfers/{transferId}", boardId, id).statusCode())
                .isEqualTo(404);
    }

    @Test
    void given_transfers_when_listFilteredByAccount_then_returnsBothDirectionsNewestFirst() {
        // given
        long t1 = createTransfer("alice", transfer("2026-11-01", giorgio, federica, "10", null));
        long t2 = createTransfer("alice", transfer("2026-11-03", contanti, giorgio, "20", null));
        createTransfer("alice", transfer("2026-11-02", federica, contanti, "30", null));

        // when
        Response response = as("alice").queryParam("accountId", giorgio)
                .when().get("/boards/{id}/transfers", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getList("items.id", Long.class)).containsExactly(t2, t1);
        assertThat(response.jsonPath().getInt("total")).isEqualTo(2);
    }

    @Test
    void given_transfers_when_listByDateRange_then_returnsOnlyInRange() {
        // given
        createTransfer("alice", transfer("2026-10-31", giorgio, federica, "10", null));
        long inRange = createTransfer("alice", transfer("2026-11-15", giorgio, federica, "10", null));

        // when
        Response response = as("alice").queryParam("from", "2026-11-01").queryParam("to", "2026-11-30")
                .when().get("/boards/{id}/transfers", boardId);

        // then
        assertThat(response.jsonPath().getList("items.id", Long.class)).containsExactly(inRange);
    }

    @Test
    void given_accountWithTransfers_when_deleteAccount_then_returns409() {
        // given
        createTransfer("alice", transfer("2026-11-20", giorgio, federica, "10", null));

        // when
        Response response = as("alice").when().delete("/boards/{id}/accounts/{accountId}", boardId, federica);

        // then
        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void given_authorWithDisplayName_when_get_then_createdByIsTheDisplayName() {
        // given
        long transferId = createTransfer("bob", transfer("2026-11-20", giorgio, federica, "150.00", null));
        rename("bob", "Roberto");

        // when
        Response response = as("alice").when().get("/boards/{id}/transfers/{transferId}", boardId, transferId);

        // then
        assertThat(response.jsonPath().getString("createdBy")).isEqualTo("Roberto");
    }
}
