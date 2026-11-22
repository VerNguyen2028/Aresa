package com.aresa.core.port.out;

import com.aresa.core.model.HandoffAssignment;

public interface HandoffAssignmentStore {

    <S extends HandoffAssignment> S save(S entity);
}
