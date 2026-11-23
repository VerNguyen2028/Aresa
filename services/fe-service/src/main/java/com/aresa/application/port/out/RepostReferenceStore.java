package com.aresa.application.port.out;

import com.aresa.domain.RepostReference;
import java.util.Optional;

public interface RepostReferenceStore {
    Optional<RepostReference> findByRepostPostId(String repostPostId);
    RepostReference save(RepostReference reference);
}