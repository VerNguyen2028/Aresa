package com.aresa.rec.adapter.out.persistence;


import com.aresa.rec.adapter.out.persistence.entity.JobApplicationEntity;
import com.aresa.rec.application.dto.ApplicationExportRow;
import com.aresa.rec.application.port.out.JobApplications.Round;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface JobApplicationRepository extends JpaRepository<JobApplicationEntity, UUID> {
    @EntityGraph(attributePaths = {"job", "applicant"})
    Page<JobApplicationEntity> findByApplicant_CandidateUserId(UUID userId, Pageable pageable);
    @EntityGraph(attributePaths = {"job", "applicant"})
    Page<JobApplicationEntity> findByJob_JobId(UUID jobId, Pageable pageable);

    @Query("""
            select new com.aresa.rec.application.dto.ApplicationExportRow(
                a.id, a.job.title, a.status, a.answers, a.shortlisted, a.submittedAt)
            from JobApplicationEntity a
            where a.job.jobId = :jobId
              and (:hiredOnly = false or a.status = com.aresa.rec.domain.model.ApplicationStatus.HIRED)
            order by a.submittedAt desc, a.id desc
            """)
    List<ApplicationExportRow> exportForJob(@Param("jobId") UUID jobId, @Param("hiredOnly") boolean hiredOnly);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select application from JobApplicationEntity application where application.id = :id")
    Optional<JobApplicationEntity> lock(@Param("id") UUID id);

    Optional<JobApplicationEntity> findByApplicant_IdAndIdempotencyKey(UUID applicantId, String key);

    @Query("""
            select new com.aresa.rec.application.port.out.JobApplications$Round(a.job.jobId, a.status)
            from JobApplicationEntity a
            where a.applicant.candidateUserId = :candidateId
              and a.job.companyId = :companyId
              and (a.job.jobId = :rootId or a.job.originalJobId = :rootId)
            """)
    List<Round> roundsForCandidate(@Param("candidateId") UUID candidateId,
            @Param("companyId") UUID companyId, @Param("rootId") UUID rootId);
}
