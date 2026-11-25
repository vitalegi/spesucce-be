package it.vitalegi.spesucce.account;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.response.Response;
import it.vitalegi.spesucce.support.ApiTest;
import it.vitalegi.spesucce.support.SandboxProfile;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(SandboxProfile.class)
class AccountResourceTest extends ApiTest {

    @Test
    void given_owner_when_createAccount_then_accountIsCreatedWithInitialBalance() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").body(Map.of("name", "Intesa", "initialBalance", "1250.50"))
                .when().post("/boards/{id}/accounts", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.jsonPath().getLong("id")).isPositive();
        assertThat(response.jsonPath().getString("name")).isEqualTo("Intesa");
        assertThat(new BigDecimal(response.jsonPath().getString("initialBalance"))).isEqualByComparingTo("1250.50");
    }

    @Test
    void given_noInitialBalance_when_createAccount_then_initialBalanceIsZero() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").body(Map.of("name", "Contanti"))
                .when().post("/boards/{id}/accounts", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(new BigDecimal(response.jsonPath().getString("initialBalance"))).isEqualByComparingTo("0");
    }

    @Test
    void given_sixDecimals_when_createAccount_then_precisionIsKept() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").body(Map.of("name", "Directa", "initialBalance", "1234.123456"))
                .when().post("/boards/{id}/accounts", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(new BigDecimal(response.jsonPath().getString("initialBalance"))).isEqualByComparingTo("1234.123456");
    }

    @Test
    void given_moreThanSixDecimals_when_createAccount_then_returns400() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").body(Map.of("name", "Intesa", "initialBalance", "10.1234567"))
                .when().post("/boards/{id}/accounts", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void given_duplicateNameIgnoringCase_when_createAccount_then_returns409() {
        // given
        long boardId = createBoard("alice", "Casa");
        createAccount("alice", boardId, "Intesa");

        // when
        Response response = as("alice").body(Map.of("name", "INTESA"))
                .when().post("/boards/{id}/accounts", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void given_sameNameInAnotherBoard_when_createAccount_then_accountIsCreated() {
        // given
        createAccount("alice", createBoard("alice", "Casa"), "Contanti");
        long otherBoard = createBoard("alice", "Viaggi");

        // when
        Response response = as("alice").body(Map.of("name", "Contanti"))
                .when().post("/boards/{id}/accounts", otherBoard);

        // then
        assertThat(response.statusCode()).isEqualTo(201);
    }

    @Test
    void given_member_when_createAccount_then_returns403() {
        // given
        long boardId = createBoard("alice", "Casa");
        join(boardId, "alice", "bob");

        // when
        Response response = as("bob").body(Map.of("name", "Bob"))
                .when().post("/boards/{id}/accounts", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void given_member_when_listAccounts_then_returnsBoardAccountsSortedByName() {
        // given
        long boardId = createBoard("alice", "Casa");
        createAccount("alice", boardId, "Giorgio");
        createAccount("alice", boardId, "Federica");
        createAccount("alice", createBoard("alice", "Altra"), "Altro");
        join(boardId, "alice", "bob");

        // when
        Response response = as("bob").when().get("/boards/{id}/accounts", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getList("name", String.class)).containsExactly("Federica", "Giorgio");
    }

    @Test
    void given_nonMember_when_listAccounts_then_returns404() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("mallory").when().get("/boards/{id}/accounts", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_owner_when_updateAccount_then_accountIsUpdated() {
        // given
        long boardId = createBoard("alice", "Casa");
        long accountId = createAccount("alice", boardId, "Intesa");

        // when
        Response response = as("alice").body(Map.of("name", "Intesa SP", "initialBalance", "99.90"))
                .when().put("/boards/{id}/accounts/{accountId}", boardId, accountId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("name")).isEqualTo("Intesa SP");
        assertThat(new BigDecimal(response.jsonPath().getString("initialBalance"))).isEqualByComparingTo("99.90");
    }

    @Test
    void given_accountOfAnotherBoard_when_updateAccount_then_returns404() {
        // given
        long boardId = createBoard("alice", "Casa");
        long foreignAccount = createAccount("alice", createBoard("alice", "Altra"), "Altro");

        // when
        Response response = as("alice").body(Map.of("name", "X"))
                .when().put("/boards/{id}/accounts/{accountId}", boardId, foreignAccount);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_owner_when_deleteAccountWithoutMovements_then_accountIsRemoved() {
        // given
        long boardId = createBoard("alice", "Casa");
        long accountId = createAccount("alice", boardId, "Intesa");

        // when
        Response response = as("alice").when().delete("/boards/{id}/accounts/{accountId}", boardId, accountId);

        // then
        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(as("alice").when().get("/boards/{id}/accounts", boardId).jsonPath().getList("id")).isEmpty();
    }

    @Test
    void given_member_when_setFavouriteAccount_then_favouriteIsPersonal() {
        // given
        long boardId = createBoard("alice", "Casa");
        long giorgio = createAccount("alice", boardId, "Giorgio");
        long federica = createAccount("alice", boardId, "Federica");
        join(boardId, "alice", "bob");
        as("alice").body(Map.of("accountId", giorgio)).when().put("/boards/{id}/favourite-account", boardId)
                .then().statusCode(200);

        // when
        Response response = as("bob").body(Map.of("accountId", federica))
                .when().put("/boards/{id}/favourite-account", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(as("alice").when().get("/boards/{id}/favourite-account", boardId).jsonPath().getLong("accountId"))
                .isEqualTo(giorgio);
        assertThat(as("bob").when().get("/boards/{id}/favourite-account", boardId).jsonPath().getLong("accountId"))
                .isEqualTo(federica);
    }

    @Test
    void given_noFavourite_when_getFavouriteAccount_then_returnsNull() {
        // given
        long boardId = createBoard("alice", "Casa");

        // when
        Response response = as("alice").when().get("/boards/{id}/favourite-account", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("accountId")).isNull();
    }

    @Test
    void given_accountOfAnotherBoard_when_setFavouriteAccount_then_returns404() {
        // given
        long boardId = createBoard("alice", "Casa");
        long foreignAccount = createAccount("alice", createBoard("alice", "Altra"), "Altro");

        // when
        Response response = as("alice").body(Map.of("accountId", foreignAccount))
                .when().put("/boards/{id}/favourite-account", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void given_favouriteSet_when_clearFavouriteAccount_then_returnsNull() {
        // given
        long boardId = createBoard("alice", "Casa");
        long accountId = createAccount("alice", boardId, "Intesa");
        as("alice").body(Map.of("accountId", accountId)).when().put("/boards/{id}/favourite-account", boardId);
        Map<String, Object> clear = new HashMap<>();
        clear.put("accountId", null);

        // when
        Response response = as("alice").body(clear).when().put("/boards/{id}/favourite-account", boardId);

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(as("alice").when().get("/boards/{id}/favourite-account", boardId).jsonPath().getString("accountId"))
                .isNull();
    }
}
