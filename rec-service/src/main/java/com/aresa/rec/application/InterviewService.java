package com.aresa.rec.application;

import com.aresa.rec.application.dto.InterviewInvitation;
import com.aresa.rec.application.dto.InterviewInvitation.Details;
import com.aresa.rec.application.port.out.InterviewEvents;
import com.aresa.rec.application.port.out.InterviewEvents.CandidateInvitation;
import com.aresa.rec.application.port.out.InterviewEvents.Letter;
import com.aresa.rec.application.port.out.InterviewEvents.SentInvitation;
import com.aresa.rec.application.port.out.JobApplications;
import com.aresa.rec.application.port.out.RecruitmentAccess;
import com.aresa.rec.domain.model.ApplicationStatus;
import com.aresa.rec.domain.model.JobApplication;
import com.aresa.rec.exception.BusinessException;
import com.aresa.rec.security.Actor;
import java.net.URI;
import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class InterviewService {
    private final JobApplications applications;
    private final RecruitmentAccess org;
    private final InterviewEvents events;

    public InterviewService(JobApplications applications, RecruitmentAccess org, InterviewEvents events) {
        this.applications = applications;
        this.org = org;
        this.events = events;
    }

    public Optional<SentInvitation> latest(UUID applicationId, Actor actor) {
        checkRecruiter(applicationId, actor, false);
        return events.latestInvitation(applicationId);
    }

    @Transactional
    public SentInvitation send(UUID applicationId, UUID key, Details draft, String filename, byte[] bytes, Actor actor) {
        var application = checkRecruiter(applicationId, actor, true);
        var details = normalized(draft);
        var document = RecruitmentDocument.validate(filename, bytes, "thư mời");
        var invitation = new InterviewInvitation(details,
                new InterviewInvitation.Attachment(document.filename(), document.mimeType(), bytes.length));

        var previous = events.findSent(applicationId, key);
        if (previous.isPresent()) {
            var saved = previous.get();
            if (invitation.equals(saved.metadata().invitation()) && Arrays.equals(saved.bytes(), bytes)) {
                return saved.metadata();
            }
            throw new BusinessException(409, "Yêu cầu gửi này đã được dùng cho một thư mời khác.");
        }
        if (application.getStatus() != ApplicationStatus.INTERVIEW) {
            throw new BusinessException(409, "Hãy chuyển hồ sơ sang Phỏng vấn trước khi gửi thư mời.");
        }
        var now = Instant.now();
        if (details.startsAt() == null || !details.startsAt().isAfter(now)) {
            throw new BusinessException(400, "Thời gian phỏng vấn phải ở tương lai.");
        }
        return events.sendInvitation(applicationId, key, actor.userId(), invitation, bytes, now);
    }

    public CandidateInvitation invitation(Actor actor, UUID eventId) {
        requireCandidate(actor);
        return events.candidateInvitation(actor.userId(), eventId)
                .orElseThrow(() -> new BusinessException(404, "Không tìm thấy thư mời phỏng vấn."));
    }

    public Letter letter(Actor actor, UUID eventId) {
        requireCandidate(actor);
        return events.candidateLetter(actor.userId(), eventId)
                .orElseThrow(() -> new BusinessException(404, "Tệp thư mời không khả dụng."));
    }

    private JobApplication checkRecruiter(UUID id, Actor actor, boolean lock) {
        if (!actor.isCompany() && !actor.isAdmin()) {
            throw new BusinessException(403, "Chức năng này dành cho nhà tuyển dụng.");
        }
        var application = (lock ? applications.lock(id) : applications.load(id))
                .orElseThrow(() -> new BusinessException(404, "Không tìm thấy hồ sơ ứng tuyển."));
        org.requireRecruiter(application.getCompanyId(), actor);
        return application;
    }

    private static void requireCandidate(Actor actor) {
        if (!actor.isMember()) throw new BusinessException(403, "Thông báo này dành cho ứng viên.");
    }

    private static Details normalized(Details draft) {
        boolean online = "online".equals(draft.format());
        if (!online && !"onsite".equals(draft.format())) {
            throw new BusinessException(400, "Vui lòng chọn hình thức phỏng vấn.");
        }
        String meetingUrl = online ? required(draft.meetingUrl(), 2000, "liên kết phỏng vấn") : "";
        if (online) {
            try {
                var url = URI.create(meetingUrl);
                if (!"https".equalsIgnoreCase(url.getScheme()) || url.getHost() == null || url.getUserInfo() != null) {
                    throw new IllegalArgumentException();
                }
            } catch (IllegalArgumentException cause) {
                throw new BusinessException(400, "Vui lòng nhập liên kết họp HTTPS hợp lệ.");
            }
        }
        return new Details(required(draft.subject(), 200, "tiêu đề thư mời"), draft.startsAt(), draft.format(),
                online ? "" : required(draft.location(), 500, "địa điểm phỏng vấn"), meetingUrl,
                required(draft.contact(), 200, "thông tin liên hệ"), required(draft.message(), 5000, "nội dung thư mời"));
    }

    private static String required(String value, int maxLength, String field) {
        if (value == null || value.isBlank() || value.strip().length() > maxLength || value.indexOf(0) >= 0) {
            throw new BusinessException(400, "Vui lòng nhập " + field + " hợp lệ, tối đa " + maxLength + " ký tự.");
        }
        return value.strip();
    }
}
