package it.vitalegi.spesucce.health;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class HealthCheckTest {

    @Test
    void given_applicationStarted_when_liveness_then_statusIsUp() {
        // given
        // application started by @QuarkusTest

        // when
        Response response = given().when().get("/q/health/live");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("status")).isEqualTo("UP");
    }

    @Test
    void given_databaseAvailable_when_readiness_then_databaseCheckIsUp() {
        // given
        // PostgreSQL started by Dev Services

        // when
        Response response = given().when().get("/q/health/ready");

        // then
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.jsonPath().getString("status")).isEqualTo("UP");
        assertThat(response.jsonPath().getList("checks.name"))
                .contains("Database connections health check");
    }
}
