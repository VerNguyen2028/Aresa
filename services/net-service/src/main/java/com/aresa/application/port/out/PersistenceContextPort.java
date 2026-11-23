package com.aresa.application.port.out;

import com.aresa.domain.ConnectionInvitation;

public interface PersistenceContextPort {
    void clear();
    void refresh(ConnectionInvitation invitation);
}