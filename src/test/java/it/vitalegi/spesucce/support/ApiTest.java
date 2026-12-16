package it.vitalegi.spesucce.support;

import io.restassured.RestAssured;
import io.restassured.config.JsonConfig;
import io.restassured.http.ContentType;
import io.restassured.path.json.config.JsonPathConfig;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;

import static io.restassured.RestAssured.given;

/**
 * Base per i test delle API: database pulito prima di ogni test e richieste per utente simulato.
 * Le sottoclassi vanno annotate con {@code @QuarkusTest @TestProfile(SandboxProfile.class)}.
 */
public abstract class ApiTest {

    @Inject
    protected TestDatabase database;

    @BeforeEach
    void cleanDatabase() {
        // i numeri JSON si leggono come BigDecimal: con float/double gli importi a 6 decimali perderebbero precisione
        RestAssured.config = RestAssured.config()
                .jsonConfig(JsonConfig.jsonConfig().numberReturnType(JsonPathConfig.NumberReturnType.BIG_DECIMAL));
        database.clean();
    }

    protected RequestSpecification as(String user) {
        return given().header("X-Sandbox-User", user).contentType(ContentType.JSON);
    }

    /** Crea una board come {@code owner} e ne restituisce l'id. */
    protected long createBoard(String owner, String name) {
        return as(owner).body(java.util.Map.of("name", name, "currency", "EUR"))
                .when().post("/boards")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");
    }

    /** {@code user} imposta il proprio nome visualizzato. */
    protected void rename(String user, String displayName) {
        as(user).body(java.util.Map.of("displayName", displayName))
                .when().put("/users/me")
                .then().statusCode(200);
    }

    /** L'owner crea un invito e {@code user} lo accetta. */
    protected void join(long boardId, String owner, String user) {
        String token = as(owner).when().post("/boards/{id}/invites", boardId)
                .then().statusCode(201).extract().jsonPath().getString("token");
        as(user).when().post("/invites/{token}/accept", token).then().statusCode(200);
    }

    protected long createAccount(String owner, long boardId, String name) {
        return as(owner).body(java.util.Map.of("name", name, "initialBalance", "0"))
                .when().post("/boards/{id}/accounts", boardId)
                .then().statusCode(201).extract().jsonPath().getLong("id");
    }

    protected long createCategory(String owner, long boardId, String name, String type) {
        return as(owner).body(java.util.Map.of("name", name, "type", type))
                .when().post("/boards/{id}/categories", boardId)
                .then().statusCode(201).extract().jsonPath().getLong("id");
    }

    protected long createTag(String owner, long boardId, String name) {
        return as(owner).body(java.util.Map.of("name", name))
                .when().post("/boards/{id}/tags", boardId)
                .then().statusCode(201).extract().jsonPath().getLong("id");
    }

    protected RequestSpecification anonymous() {
        return given().contentType(ContentType.JSON);
    }
}
