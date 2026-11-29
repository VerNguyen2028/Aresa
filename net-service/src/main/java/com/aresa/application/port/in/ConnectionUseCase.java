package com.aresa.application.port.in;

import com.aresa.application.model.ConnectionPage;
import com.aresa.domain.Connection;
import java.util.List;
import org.springframework.data.domain.Page;

public interface ConnectionUseCase {
    List<Connection> getConnections(String userId);
    Page<Connection> getConnectionsPage(String userId, int page, int size);
    ConnectionPage getConnectionsByCursor(String userId, String cursor, int size);
    void removeConnection(String currentUserId, String connectionId);
}