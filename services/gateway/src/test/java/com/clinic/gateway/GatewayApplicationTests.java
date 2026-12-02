package com.clinic.gateway;

import com.clinic.gateway.util.RequestIdUtil;
import java.time.Duration;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(classes = org.example.gateway.GatewayApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayApplicationTests {
    @Autowired
    private RouteDefinitionLocator routeLocator;

    @LocalServerPort
    private int port;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUpWebTestClient() {
        webTestClient = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void contextLoads() {
    }

    @Test
    void hasAllConfiguredRoutes() {
        java.util.List<RouteDefinition> routes =
                routeLocator.getRouteDefinitions().collectList()
                        .block(Duration.ofSeconds(2));
        org.junit.jupiter.api.Assertions.assertNotNull(routes);
        Set<String> ids = routes.stream()
                .map(RouteDefinition::getId)
                .collect(Collectors.toSet());
        org.junit.jupiter.api.Assertions.assertEquals(
                Set.of("doctor-service", "patient-service",
                        "appointment-service", "confirmation-service"),
                ids);
    }

    @Test
    void unknownRouteReturnsStructured404WithRequestId() {
        webTestClient.get()
                .uri("/api/v1/unknown")
                .header(RequestIdUtil.HEADER, "client-trace-123")
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().valueMatches(RequestIdUtil.HEADER, "[A-Za-z0-9._~-]{1,128}")
                .expectHeader().contentTypeCompatibleWith("application/json")
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.path").isEqualTo("/api/v1/unknown")
                .jsonPath("$.requestId").isEqualTo("client-trace-123");
    }

    @Test
    void invalidClientRequestIdIsReplaced() {
        webTestClient.get()
                .uri("/api/v1/unknown")
                .header(RequestIdUtil.HEADER, "invalid id")
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().valueMatches(RequestIdUtil.HEADER,
                        "[A-Za-z0-9._~-]{1,128}");
    }

    @Test
    void corsAllowsConfiguredLocalOriginForPreflight() {
        webTestClient.options()
                .uri("/api/v1/doctors")
                .header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "Authorization,X-Request-ID")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin",
                        "http://localhost:5173");
    }

    @Test
    void corsDoesNotExposeAllowedOriginForDisallowedOrigin() {
        webTestClient.get()
                .uri("/api/v1/unknown")
                .header("Origin", "https://example.com")
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().doesNotExist("Access-Control-Allow-Origin");
    }

    @Test
    void healthEndpointIsLimitedToHealthAndInfo() {
        webTestClient.get()
                .uri("/actuator/health")
                .exchange()
                .expectStatus().isOk();

        webTestClient.get()
                .uri("/actuator/env")
                .exchange()
                .expectStatus().isNotFound();
    }

}
