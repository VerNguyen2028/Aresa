package com.aresa.adapter.out.persistence;

import com.aresa.adapter.out.persistence.entity.PersistenceEntityMapper;
import com.aresa.adapter.out.persistence.repository.ConnectionRepository;
import com.aresa.application.port.out.ConnectionStore;
import com.aresa.domain.Connection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
public class ConnectionPersistenceAdapter implements ConnectionStore {
    private final ConnectionRepository repository;

    public ConnectionPersistenceAdapter(ConnectionRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean existsByUserLowIdAndUserHighId(String lowId, String highId) {
        return repository.existsByUserLowIdAndUserHighId(lowId, highId);
    }

    @Override
    public Page<Connection> findPageByUser(String userId, Pageable pageable) {
        return repository.findPageByUser(userId, pageable).map(PersistenceEntityMapper::toDomain);
    }

    @Override
    public List<Connection> findAllByUser(String userId) {
        return repository.findAllByUser(userId).stream().map(PersistenceEntityMapper::toDomain).toList();
    }

    @Override
    public Optional<Connection> findConnectionById(String id) {
        return repository.findById(Objects.requireNonNull(id)).map(PersistenceEntityMapper::toDomain);
    }

    @Override
    public Connection saveConnection(Connection connection) {
        return PersistenceEntityMapper.toDomain(repository.saveAndFlush(
                Objects.requireNonNull(
                        PersistenceEntityMapper.toEntity(Objects.requireNonNull(connection)))));
    }

    @Override
    public void deleteConnection(Connection connection) {
        repository.delete(Objects.requireNonNull(
                PersistenceEntityMapper.toEntity(Objects.requireNonNull(connection))));
    }

    @Override
    public void flushConnections() {
        repository.flush();
    }
}
