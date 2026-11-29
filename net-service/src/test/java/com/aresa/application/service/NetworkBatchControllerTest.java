package com.aresa.application.service;

import com.aresa.adapter.in.web.NetworkQueryController;
import com.aresa.adapter.in.web.dto.*;
import com.aresa.application.model.CanonicalPair;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NetworkBatchControllerTest {
    @Mock NetworkQueryService queries;
    @InjectMocks NetworkQueryController controller;

    @Test void batchEnvelopeHasContractItems() {
        var fact = new com.aresa.application.model.RelationshipFact("owner", new CanonicalPair("owner", "viewer"),
                false, true, false, 3L);
        when(queries.relationships("viewer", List.of("owner"))).thenReturn(List.of(fact));
        var response = controller.relationships("viewer", new BatchRelationshipRequest(List.of("owner")));
        assertEquals("SUCCESS", response.getCode());
        assertEquals(List.of(new RelationshipFact("owner",
                new com.aresa.adapter.in.web.dto.CanonicalPair("owner", "viewer"),
                false, true, false, 3L)), response.getData().items());
    }
}
