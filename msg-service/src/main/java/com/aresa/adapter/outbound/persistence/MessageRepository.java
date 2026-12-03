package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.Message;
import com.aresa.core.port.out.MessageStore;

public interface MessageRepository extends JpaRepository<Message, UUID>, MessageStore {

}
