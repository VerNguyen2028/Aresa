package com.aresa.med.application.port.in;

import java.util.UUID;

/** Cổng vào: các việc về tệp mà bên ngoài được phép yêu cầu (CT-MED mục 8). */
public interface MediaUseCases {

    CreateUploadResult createUpload(CreateUploadCommand command);

    /** Gọi lại khi tệp đã READY sẽ trả đúng kết quả cũ, không tạo version thứ hai. */
    CompleteUploadResult completeUpload(UUID uploadId, CompleteUploadCommand command);

    FileStateView getFileState(UUID fileId);
}
