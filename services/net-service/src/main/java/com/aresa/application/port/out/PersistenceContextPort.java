package com.aresa.application.port.out;

public interface PersistenceContextPort {
    void clear();
    void refresh(Object entity);
}