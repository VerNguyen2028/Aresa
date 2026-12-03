package com.aresa.rec.adapter.out.persistence;

import com.aresa.rec.application.port.out.Applicants;

import com.aresa.rec.adapter.out.persistence.entity.ApplicantEntity;
import com.aresa.rec.domain.model.Applicant;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ApplicantRepository extends JpaRepository<ApplicantEntity, UUID>, Applicants {
    Optional<ApplicantEntity> findByCandidateUserId(UUID userId);

    @Modifying
    @Query(value = "insert into applicants (id, candidate_user_id) values (:id, :userId) on conflict (candidate_user_id) do nothing", nativeQuery = true)
    int ensureApplicant(@Param("id") UUID id, @Param("userId") UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select applicant from ApplicantEntity applicant where applicant.candidateUserId = :userId")
    Optional<ApplicantEntity> lockByCandidateUserIdEntity(@Param("userId") UUID userId);

    @Override
    default Optional<Applicant> lockByCandidateUserId(UUID userId) {
        return lockByCandidateUserIdEntity(userId).map(ApplicantEntity::toDomain);
    }
}
