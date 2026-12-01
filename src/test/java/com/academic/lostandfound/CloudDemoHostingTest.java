package com.academic.lostandfound;

import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles({"cloud-demo", "test"})
@TestPropertySource(properties = "spring.web.resources.static-locations=classpath:/web-hosting-test/")
class CloudDemoHostingTest {
    @LocalServerPort int port;
    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void servesBrowserEntryAndDeepLinksWithoutOpeningProtectedApi() throws Exception {
        for (String path : new String[]{"/", "/login", "/detail?id=1", "/profile", "/index.html"}) {
            var response = get(path);
            assertEquals(200, response.statusCode(), path);
            assertTrue(response.body().contains("hosting-test-entry"), path);
        }
        var health = get("/healthz");
        assertEquals(200, health.statusCode());
        assertTrue(health.body().contains("ok"));
        for (String path : new String[]{"/items", "/users/me", "/messages/inbox", "/locals"}) {
            assertEquals(401, get(path).statusCode(), path);
        }
        var login = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                    "{\"email\":\"william@demo.invalid\",\"password\":\"Demo@2026!\"}"))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, login.statusCode());
        assertTrue(login.body().contains("token"));
    }
}
