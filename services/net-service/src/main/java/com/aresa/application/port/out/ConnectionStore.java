package com.aresa.application.port.out;

import com.aresa.adapter.out.persistence.entity.Connection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ConnectionStore {
    boolean existsByUserLowIdAndUserHighId(String lowId, String highId);
    Page<Connection> findPageByUser(String userId, Pageable pageable);
    List<Connection> findAllByUser(String userId);
    Optional<Connection> findConnectionById(String id);
    Connection saveConnection(Connection connection);
    void deleteConnection(Connection connection);
    void flushConnections();
}