package com.aresa.core.port.in;

import java.util.UUID;

import com.aresa.dto.SwapCvRequest;
import com.aresa.core.model.PrimaryCvReference;

public interface CvUseCase {

    PrimaryCvReference get(UUID ownerId);

    PrimaryCvReference swap(UUID ownerId, SwapCvRequest req);

    void delete(UUID ownerId);

    PrimaryCvReference saveFromDraft(UUID ownerId, UUID draftId, String fileVersion, Long expectedVersion);
}
