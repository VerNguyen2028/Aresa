package com.aresa.application.port.in;

import com.aresa.adapter.in.web.dto.ConnectionPageResponse;
import com.aresa.adapter.out.persistence.entity.Connection;
import java.util.List;
import org.springframework.data.domain.Page;

public interface ConnectionUseCase {
    List<Connection> getConnections(String userId);
    Page<Connection> getConnectionsPage(String userId, int page, int size);
    ConnectionPageResponse getConnectionsByCursor(String userId, String cursor, int size);
    void removeConnection(String currentUserId, String connectionId);
}