package org.example;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "eureka.client.enabled=false"
)
@AutoConfigureWebTestClient
class ApigatewayServiceApplicationTests {

    private static final HttpServer USER_SERVICE = startUserService();

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private RouteLocator routeLocator;

    @DynamicPropertySource
    static void registerTestService(DynamicPropertyRegistry registry) {
        registry.add(
                "spring.cloud.discovery.client.simple.instances.USER-SERVICE[0].uri",
                () -> "http://127.0.0.1:" + USER_SERVICE.getAddress().getPort()
        );
    }

    @AfterAll
    static void stopUserService() {
        USER_SERVICE.stop(0);
    }

    @Test
    void startsWithAllConfiguredServiceRoutes() {
        Set<String> routeIds = routeLocator.getRoutes()
                .collectList()
                .block(Duration.ofSeconds(5))
                .stream()
                .map(Route::getId)
                .collect(Collectors.toSet());

        assertTrue(routeIds.containsAll(Set.of(
                "user-service",
                "expense-service",
                "approval-service",
                "reimbursement-service",
                "payment-transactions",
                "user-auth",
                "employees",
                "departments",
                "expense-categories"
        )));
    }

    @Test
    void forwardsMethodPathQueryHeadersAndBody() {
        webTestClient.post()
                .uri("/api/users/echo?source=test")
                .header("X-Test-Header", "preserved")
                .bodyValue("request-body")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .isEqualTo("POST|/api/users/echo?source=test|preserved|request-body");
    }

    @Test
    void returnsServiceUnavailableWhenNoInstanceIsRegistered() {
        webTestClient.get()
                .uri("/api/expense-claims")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
                .expectBody(String.class)
                .consumeWith(response -> {
                    String body = response.getResponseBody();
                    assertTrue(body != null && !body.isBlank());
                    assertFalse(body != null && body.contains("java."));
                });
    }

    @Test
    void returnsNotFoundForUnmatchedPaths() {
        webTestClient.get()
                .uri("/api/not-a-service")
                .exchange()
                .expectStatus().isNotFound();
    }

    private static HttpServer startUserService() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                String requestBody = new String(
                        exchange.getRequestBody().readAllBytes(),
                        StandardCharsets.UTF_8
                );
                String responseBody = exchange.getRequestMethod()
                        + "|" + exchange.getRequestURI()
                        + "|" + exchange.getRequestHeaders().getFirst("X-Test-Header")
                        + "|" + requestBody;
                byte[] response = responseBody.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/plain");
                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }
}
