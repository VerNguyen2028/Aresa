package com.aresa.rec.adapter.out.org;

import com.aresa.rec.exception.BusinessException;
import com.aresa.rec.security.Actor;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

class OrgClientTests {
    private final UUID companyId = UUID.randomUUID();
    private final Actor recruiter = new Actor(UUID.randomUUID(), Set.of("company"), "signed-token-test");
    private final AtomicInteger status = new AtomicInteger(200);
    private final AtomicReference<String> body = new AtomicReference<>();
    private final AtomicReference<String> authorization = new AtomicReference<>();
    private final AtomicReference<String> path = new AtomicReference<>();
    private HttpServer server;
    private OrgClient client;

    @BeforeEach
    void start() throws Exception {
        body.set(company(companyId, true));
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            path.set(exchange.getRequestURI().getPath());
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            var bytes = body.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status.get(), bytes.length);
            try (var response = exchange.getResponseBody()) { response.write(bytes); }
        });
        server.start();
        client = new OrgClient("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void stop() { server.stop(0); }

    @Test
    void forwardsVerifiedBearerTokenToCompanyOwnershipEndpoint() {
        assertTrue(client.requireRecruiter(companyId, recruiter).canRecruit());
        assertEquals("/api/v1/companies/" + companyId + "/recruitment-access", path.get());
        assertEquals("Bearer signed-token-test", authorization.get());
    }

    @Test
    void candidatesCannotUseRecruiterAccessEvenIfOrgWouldApprove() {
        var member = new Actor(UUID.randomUUID(), Set.of("member"), "member-token");
        assertEquals(403, assertThrows(BusinessException.class, () -> client.requireRecruiter(companyId, member)).status());
        assertNull(path.get());
    }

    @Test
    void publicCompanyCheckDoesNotForwardAnIdentity() {
        body.set(company(companyId, true).replace("}", ",\"slug\":\"aresa\",\"industry\":\"Technology\"}"));
        assertTrue(client.requirePublicRecruiting(companyId).verified());
        assertEquals("/api/v1/companies/" + companyId, path.get());
        assertNull(authorization.get());
    }

    @Test
    void unverifiedCompanyCannotRecruit() {
        body.set(company(companyId, false));
        assertEquals(403, assertThrows(BusinessException.class, () -> client.requireRecruiter(companyId, recruiter)).status());
    }

    @Test
    void companyIdentityMismatchFailsClosed() {
        body.set(company(UUID.randomUUID(), true));
        assertEquals(503, assertThrows(BusinessException.class, () -> client.requireRecruiter(companyId, recruiter)).status());
    }

    @Test
    void orgOwnershipDenialRemainsForbidden() {
        status.set(403);
        body.set("{}");
        assertEquals(403, assertThrows(BusinessException.class, () -> client.requireRecruiter(companyId, recruiter)).status());
    }

    @Test
    void upstreamFailuresNeverAllowRecruitment() {
        status.set(500);
        body.set("{}");
        assertEquals(503, assertThrows(BusinessException.class, () -> client.requireRecruiter(companyId, recruiter)).status());
        server.stop(0);
        assertEquals(503, assertThrows(BusinessException.class, () -> client.requirePublicRecruiting(companyId)).status());
    }

    private static String company(UUID id, boolean approved) {
        return "{\"companyId\":\"" + id + "\",\"name\":\"Aresa\",\"verified\":" + approved + ",\"canRecruit\":" + approved + "}";
    }
}
