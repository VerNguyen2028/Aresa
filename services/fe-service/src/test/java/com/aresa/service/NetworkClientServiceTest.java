package com.aresa.service;

import com.aresa.exception.ServiceUnavailableException;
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
                    {"success":true,"data":{"items":[
                      {"targetUserId":"owner","pair":{"lowUserId":"owner","highUserId":"viewer"},
                       "connected":false,"blocked":true,"following":false,"version":3}
                    ]}}
                    """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(endpoint)).andRespond(withSuccess("""
            {"success":true,"data":{"items":[]}}
            """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(endpoint)).andRespond(withSuccess("""
            {"success":false,"data":{"items":[{"targetUserId":"owner",
                "connected":true,"blocked":false,"following":true}]}}
            """, MediaType.APPLICATION_JSON));

        assertTrue(client.getRelationships("viewer", List.of("owner")).get("owner").blocked());

        assertThrows(ServiceUnavailableException.class,
                () -> client.getRelationships("viewer", List.of("owner")));
        assertThrows(ServiceUnavailableException.class,
                () -> client.getRelationships("viewer", List.of("owner")));
        server.verify();
    }
}
