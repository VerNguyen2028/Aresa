package com.aresa.adapter.outbound.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aresa.core.model.Participant;
import com.aresa.core.port.out.ParticipantStore;

public interface ParticipantRepository extends JpaRepository<Participant, UUID>, ParticipantStore {

}
