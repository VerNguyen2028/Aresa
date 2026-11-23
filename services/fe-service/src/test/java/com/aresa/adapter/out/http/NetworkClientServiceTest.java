package com.aresa.adapter.out.http;

import com.aresa.domain.exception.ServiceUnavailableException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class NetworkClientServiceTest {
    @Test void decodesNetBatchEnvelopeAndRejectsPartialReply() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:8080");
        var server = MockRestServiceServer.bindTo(builder).build();
        NetworkClientService client = new NetworkClientService(builder.build());
        String endpoint = "http://localhost:8080/api/v1/network/relationships/batch";
        server.expect(requestTo(endpoint))
                .andExpect(method(java.util.Objects.requireNonNull(HttpMethod.POST)))
                .andExpect(header("X-User-Id", "viewer"))
                .andExpect(content().json("{\"targetIds\":[\"owner\"]}"))
                .andRespond(withSuccess("""
                    {"code":"SUCCESS","message":"OK","data":{"items":[
                      {"targetUserId":"owner","pair":{"lowUserId":"owner","highUserId":"viewer"},
                       "connected":false,"blocked":true,"following":false,"version":3}
                    ]}}
                    """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(endpoint)).andRespond(withSuccess("""
            {"code":"SUCCESS","message":"OK","data":{"items":[]}}
            """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(endpoint)).andRespond(withSuccess("""
            {"code":"VALIDATION_ERROR","message":"bad","data":{"items":[{"targetUserId":"owner",
                "connected":true,"blocked":false,"following":true}]}}
            """, MediaType.APPLICATION_JSON));

        assertTrue(client.getRelationships("viewer", List.of("owner")).get("owner").blocked());

        assertThrows(ServiceUnavailableException.class,
                () -> client.getRelationships("viewer", List.of("owner")));
        assertThrows(ServiceUnavailableException.class,
                () -> client.getRelationships("viewer", List.of("owner")));
        server.verify();
    }

    private static final String OK_BATCH = """
        {"code":"SUCCESS","message":"OK","data":{"items":[
          {"targetUserId":"owner","connected":true,"blocked":false,"following":false,"version":"1"}]}}
        """;

    @Test void retriesOnceOnUnavailableThenSucceeds() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:8080");
        var server = MockRestServiceServer.bindTo(builder).build();
        NetworkClientService client = new NetworkClientService(builder.build());
        String endpoint = "http://localhost:8080/api/v1/network/relationships/batch";
        server.expect(requestTo(endpoint)).andRespond(withStatus(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE));
        server.expect(requestTo(endpoint)).andRespond(withSuccess(OK_BATCH, MediaType.APPLICATION_JSON));

        assertTrue(client.getRelationships("viewer", List.of("owner")).get("owner").connected());
        server.verify();
    }

    @Test void failsClosedAfterSecondUnavailableAndDoesNotRetryOtherErrors() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:8080");
        var server = MockRestServiceServer.bindTo(builder).build();
        NetworkClientService client = new NetworkClientService(builder.build());
        String endpoint = "http://localhost:8080/api/v1/network/relationships/batch";
        // 503 hai lần: đúng 2 request (1 retry), sau đó fail-closed.
        server.expect(requestTo(endpoint)).andRespond(withStatus(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE));
        server.expect(requestTo(endpoint)).andRespond(withStatus(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE));
        assertThrows(ServiceUnavailableException.class,
                () -> client.getRelationships("viewer", List.of("owner")));
        server.verify();

        // 500 không phải UNAVAILABLE: chỉ 1 request.
        server.reset();
        server.expect(requestTo(endpoint)).andRespond(withServerError());
        assertThrows(ServiceUnavailableException.class,
                () -> client.getRelationships("viewer", List.of("owner")));
        server.verify();
    }
}
