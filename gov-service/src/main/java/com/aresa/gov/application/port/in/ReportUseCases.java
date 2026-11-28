package com.aresa.gov.application.port.in;

import java.util.List;

import com.aresa.gov.domain.model.ReportStatus;

/** Cổng vào: những việc mà bên ngoài (web, job, message...) được phép yêu cầu service làm. */
public interface ReportUseCases {

    /** Mỗi người chỉ có 1 báo cáo đang chờ cho cùng 1 đối tượng, nếu trùng sẽ ném ConflictException. */
    ReportView submit(SubmitReportCommand command);

    List<ReportView> listAll();

    List<ReportView> listByStatus(ReportStatus status);
}
