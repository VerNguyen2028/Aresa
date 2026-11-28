package com.aresa.gov.service;

import com.aresa.gov.domain.TargetType;

/** Port: hỏi service owner (FE/ORG/PRO/REC/MSG) xem reporter có quyền thấy đối tượng và đối tượng còn tồn tại không. */
public interface TargetVerifier {
    boolean canReport(TargetType type, String targetId, String reporterId);
}
