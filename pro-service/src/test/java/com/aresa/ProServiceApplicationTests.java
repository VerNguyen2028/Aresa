package com.aresa;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.aresa.core.port.in.ProfileUseCase;
import com.aresa.core.port.out.ProfileStore;

import jakarta.persistence.EntityManager;

@SpringBootTest
class ProServiceApplicationTests {

    @Autowired
    private ProfileUseCase profiles;

    @Autowired
    private ProfileStore profileStore;

    @Autowired
    private EntityManager entityManager;

    @Test
    void contextLoads() {
    }

    @Test
    @Transactional
    void persistsProfileImagesAndRunsProfileLifecycleCallback() {
        UUID ownerId = UUID.randomUUID();
        UUID avatarId = UUID.randomUUID();
        UUID coverId = UUID.randomUUID();

        assertThat(profiles.updateAvatar(ownerId, avatarId)).isEqualTo(avatarId);
        entityManager.flush();
        entityManager.clear();

        var created = profileStore.findById(ownerId).orElseThrow();
        assertThat(created.getVersion()).isNotNull();
        assertThat(created.getUpdatedAt()).isNotNull();
        Long originalVersion = created.getVersion();

        assertThat(profiles.updateCover(ownerId, coverId)).isEqualTo(coverId);
        entityManager.flush();
        entityManager.clear();

        var updated = profileStore.findById(ownerId).orElseThrow();
        assertThat(updated.getAvatarFileId()).isEqualTo(avatarId);
        assertThat(updated.getCoverFileId()).isEqualTo(coverId);
        assertThat(updated.getVersion()).isGreaterThan(originalVersion);
    }

}
