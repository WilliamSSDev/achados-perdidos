package com.academic.lostandfound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "security.rate-limit.login.max-attempts=2",
        "security.rate-limit.register.max-attempts=1",
        "security.rate-limit.login.window-seconds=3600",
        "security.rate-limit.register.window-seconds=3600"
})
class AuthRateLimitIntegrationTest {
    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> postInvalidRequest(String path, String forwardedAddress) throws Exception {
        String body = path.equals("/auth/login")
                ? "{\"email\":\"rate-limit-test@example.invalid\",\"password\":\"incorrect-password\"}"
                : "{}";
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .header("Origin", "http://localhost:8081")
                .header("X-Forwarded-For", forwardedAddress)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void failedAttemptsCountAndSpoofedForwardingHeadersCannotBypassLimits() throws Exception {
        assertEquals(401, postInvalidRequest("/auth/login", "192.0.2.1").statusCode());
        assertEquals(401, postInvalidRequest("/auth/login", "192.0.2.2").statusCode());
        var blocked = postInvalidRequest("/auth/login", "192.0.2.3");
        assertEquals(429, blocked.statusCode());
        assertTrue(Long.parseLong(blocked.headers().firstValue("Retry-After").orElseThrow()) > 0);
        assertTrue(blocked.headers().firstValue("Content-Type").orElseThrow().contains("application/json"));
        assertEquals("http://localhost:8081", blocked.headers().firstValue("Access-Control-Allow-Origin").orElseThrow());
        assertTrue(blocked.body().contains("Muitas tentativas"));

        // Registration has its own quota, independent of the exhausted login quota.
        assertEquals(400, postInvalidRequest("/auth/register", "192.0.2.1").statusCode());
        assertEquals(429, postInvalidRequest("/auth/register", "192.0.2.1").statusCode());

        var preflight = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/auth/login"))
                .header("Origin", "http://localhost:8081")
                .header("Access-Control-Request-Method", "POST")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build();
        assertEquals(200, client.send(preflight, HttpResponse.BodyHandlers.ofString()).statusCode());

        var otherRoute = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/items")).GET().build();
        assertEquals(401, client.send(otherRoute, HttpResponse.BodyHandlers.ofString()).statusCode());
    }
}
