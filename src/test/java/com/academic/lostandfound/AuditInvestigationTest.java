package com.academic.lostandfound;

import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.academic.lostandfound.application.service.auth.infra.security.TokenService;
import com.academic.lostandfound.domain.model.*;
import com.academic.lostandfound.domain.repository.*;
import com.academic.lostandfound.domain.user.*;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:adversarialaudit;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "security.rate-limit.login.max-attempts=100",
        "security.rate-limit.register.max-attempts=100",
        "logging.level.org.springframework=ERROR",
        "logging.level.org.hibernate=ERROR"
})
class AuditInvestigationTest {
    @LocalServerPort private int port;
    @Autowired private UserRepository users;
    @Autowired private ItemRepository items;
    @Autowired private LocalRepository locals;
    @Autowired private MessageRepository messages;
    @Autowired private PasswordEncoder encoder;
    @Autowired private TokenService tokens;
    @Autowired private Environment environment;
    @Autowired private PlatformTransactionManager transactionManager;

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();
    private final List<Map<String, Object>> observations = new ArrayList<>();
    private record Reply(int status, JsonNode body) {}

    private Reply call(String method, String path, String token, Object body) throws Exception {
        String payload = body == null ? null : json.writeValueAsString(body);
        return raw(method, path, token, payload);
    }

    private Reply raw(String method, String path, String token, String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(15)).header("Content-Type", "application/json");
        if (token != null) request.header("Authorization", "Bearer " + token);
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        var response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        return new Reply(response.statusCode(), response.body().isBlank() ? json.nullNode() : json.readTree(response.body()));
    }

    private void observe(String scenario, Object actual, Object expected) {
        observations.add(Map.of("scenario", scenario, "actual", actual, "expected", expected,
                "conforms", actual.equals(expected)));
    }

    private User user(String login, String phone) {
        var user = new User();
        user.setLogin(login); user.setEmail(login); user.setName("Audit fixture");
        user.setPhoneString(phone); user.setCity(City.SAO_PAULO); user.setRole(UserRole.USER);
        user.setPassword(encoder.encode("synthetic-audit-only-password"));
        return users.saveAndFlush(user);
    }

    private Map<String, Object> itemPayload(long localId) {
        return new HashMap<>(Map.of("title", "Audit fixture", "description", "Synthetic isolated audit data",
                "category", "ACCESSORIES", "status", "LOST", "registeredAt", "2026-11-01T10:00:00", "localId", localId));
    }

    @Test
    void collectIsolatedAdversarialEvidence() throws Exception {
        assertTrue(environment.getProperty("spring.datasource.url").startsWith("jdbc:h2:mem:adversarialaudit"));
        User owner = user("audit-owner@example.invalid", "11980000001");
        User peer = user("audit-peer@example.invalid", "11980000002");
        User outsider = user("audit-outsider@example.invalid", "11980000003");
        String ownerToken = tokens.generateToken(owner);
        String peerToken = tokens.generateToken(peer);
        String outsiderToken = tokens.generateToken(outsider);
        long localId = call("POST", "/locals/ensure", ownerToken, Map.of("name", "Audit location")).body().get("id").asLong();

        observe("private feed without token", call("GET", "/items", null, null).status(), 401);
        observe("private feed with forged token", call("GET", "/items", "invalid", null).status(), 401);
        String secret = environment.getProperty("security.jwt.secret");
        String expired = JWT.create().withSubject(owner.getLogin()).withIssuer("auth-api")
                .withExpiresAt(Instant.now().minusSeconds(60)).sign(Algorithm.HMAC256(secret));
        observe("expired JWT", call("GET", "/items", expired, null).status(), 401);
        String wrongIssuer = JWT.create().withSubject(owner.getLogin()).withIssuer("other-service")
                .withExpiresAt(Instant.now().plusSeconds(60)).sign(Algorithm.HMAC256(secret));
        observe("JWT with wrong issuer", call("GET", "/items", wrongIssuer, null).status(), 401);

        observe("login null email", raw("POST", "/auth/login", null, "{\"email\":null,\"password\":\"x\"}").status(), 400);
        observe("login malformed JSON", raw("POST", "/auth/login", null, "{").status(), 400);
        var registration = new HashMap<String, Object>(Map.of("email", "MixedCase@example.invalid", "name", "Audit mixed case",
                "password", "synthetic-audit-only-password", "phoneString", "11980000004", "city", "SAO_PAULO", "role", "ADMIN"));
        assertEquals(200, call("POST", "/auth/register", null, registration).status());
        observe("registration cannot grant ADMIN", ((User) users.findByLogin("MixedCase@example.invalid")).getRole().name(), "USER");
        observe("mixed-case registered email can log in", call("POST", "/auth/login", null,
                Map.of("email", "MixedCase@example.invalid", "password", "synthetic-audit-only-password")).status(), 200);
        registration.put("email", "mixedcase@example.invalid"); registration.put("phoneString", "11980000005");
        observe("duplicate email differing only in case", call("POST", "/auth/register", null, registration).status(), 400);

        var payload = itemPayload(localId);
        long itemId = call("POST", "/items/create", ownerToken, payload).body().get("id").asLong();
        observe("other user cannot edit item", call("PUT", "/items/" + itemId, peerToken, payload).status(), 403);
        observe("other user cannot recover item", call("PATCH", "/items/" + itemId + "/recover", peerToken, null).status(), 403);
        observe("other user cannot delete item", call("DELETE", "/items/" + itemId, peerToken, null).status(), 403);
        payload.put("userId", owner.getId());
        observe("forged item author rejected", call("POST", "/items/create", peerToken, payload).status(), 403);
        payload.remove("userId");
        payload.put("status", "RECUPERADO");
        observe("direct creation as recovered rejected", call("POST", "/items/create", ownerToken, payload).status(), 400);
        payload.put("status", "LOST");
        payload.put("title", null);
        observe("null item title", call("POST", "/items/create", ownerToken, payload).status(), 400);
        payload.put("title", "Audit fixture");
        payload.put("registeredAt", "31/04/2026 10:00");
        observe("impossible date rejected", call("POST", "/items/create", ownerToken, payload).status(), 400);
        payload.put("registeredAt", "2026-11-01T10:00:00");
        payload.put("imageUrl", "data:image/png;base64,AAAA");
        observe("non-image bytes rejected", call("POST", "/items/create", ownerToken, payload).status(), 400);
        payload.remove("imageUrl");
        observe("invalid numeric path ID", call("GET", "/items/not-a-number", ownerToken, null).status(), 400);
        observe("missing item gives 404", call("GET", "/items/999999", ownerToken, null).status(), 404);
        observe("missing profile gives 404", call("GET", "/users/999999", ownerToken, null).status(), 404);

        var publicProfile = call("GET", "/users/" + owner.getId(), peerToken, null).body();
        observe("public profile omits private fields", publicProfile.has("password") || publicProfile.has("email") || publicProfile.has("phoneString"), false);
        observe("null profile city rejected at validation", raw("PUT", "/users/me", ownerToken,
                "{\"name\":\"Audit fixture\",\"city\":null}").status(), 400);

        observe("unrelated conversation participants rejected", call("POST", "/messages", peerToken,
                Map.of("itemId", itemId, "recipientId", outsider.getId(), "content", "Synthetic message")).status(), 403);
        var message = call("POST", "/messages", peerToken,
                Map.of("itemId", itemId, "recipientId", owner.getId(), "content", "Synthetic message"));
        assertEquals(201, message.status());
        observe("third user cannot read private thread", call("GET", "/messages?itemId=" + itemId + "&peerId=" + peer.getId(), outsiderToken, null).status(), 403);
        long messageId = message.body().get("id").asLong();
        call("GET", "/messages?itemId=" + itemId + "&peerId=" + peer.getId(), ownerToken, null);
        LocalDateTime firstRead = messages.findById(messageId).orElseThrow().getReadAt();
        call("GET", "/messages?itemId=" + itemId + "&peerId=" + peer.getId(), ownerToken, null);
        observe("message preserves first read time", messages.findById(messageId).orElseThrow().getReadAt().equals(firstRead), true);

        assertEquals(204, call("DELETE", "/items/" + itemId, ownerToken, null).status());
        boolean deletedItemListed = false;
        for (JsonNode row : call("GET", "/items", peerToken, null).body()) {
            if (row.get("id").asLong() == itemId) deletedItemListed = true;
        }
        observe("deleted item hidden from feed", deletedItemListed, false);
        observe("deleted item direct access blocked", call("GET", "/items/" + itemId, peerToken, null).status(), 404);
        observe("deleted item editing blocked", call("PUT", "/items/" + itemId, ownerToken, payload).status(), 404);
        observe("new message on deleted item blocked", call("POST", "/messages", peerToken,
                Map.of("itemId", itemId, "recipientId", owner.getId(), "content", "Synthetic message after delete")).status(), 404);
        observe("deleted item recovery blocked", call("PATCH", "/items/" + itemId + "/recover", ownerToken, null).status(), 404);
        observe("repeated delete is idempotent", call("DELETE", "/items/" + itemId, ownerToken, null).status(), 204);

        observe("coordinates outside geographic range rejected", call("POST", "/locals/ensure", ownerToken,
                Map.of("name", "Invalid coordinates fixture", "address", "", "latitude", 999, "longitude", -999)).status(), 400);
        observe("oversized address rejected by validation", call("POST", "/locals/ensure", ownerToken,
                Map.of("name", "Oversized address fixture", "address", "x".repeat(300))).status(), 400);
        assertEquals(201, call("POST", "/items/create", ownerToken, payload).status());
        observe("feed pagination limits result size", call("GET", "/items?page=0&size=1", ownerToken, null).body().size() <= 1, true);

        for (int copy = 0; copy < 2; copy++) {
            var duplicateLocal = new LocalEntity();
            duplicateLocal.setName("Duplicated audit location"); duplicateLocal.setAddress("Synthetic audit address");
            duplicateLocal.setLatitude(0.0); duplicateLocal.setLongitude(0.0);
            locals.saveAndFlush(duplicateLocal);
        }
        observe("schema rejects duplicate local names", locals.findAll().stream()
                .filter(local -> local.getName().equals("Duplicated audit location")).count(), 1L);
        observe("ensureLocal remains available after duplicate insertion", call("POST", "/locals/ensure", ownerToken,
                Map.of("name", "Duplicated audit location")).status(), 200);

        var tx = new TransactionTemplate(transactionManager);
        long concurrentId = call("POST", "/items/create", ownerToken, payload).body().get("id").asLong();
        var loaded = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        try (var executor = Executors.newSingleThreadExecutor()) {
            var edit = executor.submit(() -> tx.executeWithoutResult(status -> {
                Item stale = items.findById(concurrentId).orElseThrow();
                loaded.countDown();
                try { if (!release.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Audit barrier timed out"); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException(e); }
                stale.setDescription("Concurrent synthetic edit");
            }));
            assertTrue(loaded.await(10, TimeUnit.SECONDS));
            try {
                assertEquals(200, call("PATCH", "/items/" + concurrentId + "/recover", ownerToken, null).status());
            } finally { release.countDown(); }
            edit.get(10, TimeUnit.SECONDS);
        }
        observe("concurrent edit preserves committed recovery", items.findById(concurrentId).orElseThrow().getStatus().name(), "RECUPERADO");

        String header = Base64.getUrlEncoder().withoutPadding().encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String claims = Base64.getUrlEncoder().withoutPadding().encodeToString("{\"iss\":\"auth-api\",\"exp\":9223372036854775807}".getBytes(StandardCharsets.UTF_8));
        String extremeResult;
        try { tokens.validateTokenAndGetSubject(header + "." + claims + ".AA"); extremeResult = "rejected safely"; }
        catch (RuntimeException error) { extremeResult = error.getClass().getSimpleName(); }
        observe("JWT extreme expiration rejected safely", extremeResult, "rejected safely");

        Files.createDirectories(Path.of("target/audit"));
        Files.writeString(Path.of("target/audit/adversarial-results.json"), json.writerWithDefaultPrettyPrinter().writeValueAsString(observations));
        long deviations = observations.stream().filter(row -> row.get("conforms").equals(false)).count();
        System.out.printf("AUDIT: %d scenarios, %d deviations; sanitized evidence in target/audit/adversarial-results.json%n", observations.size(), deviations);
        assertEquals(0, deviations, "Security and correctness expectations failed; see sanitized audit evidence.");
    }
}
