package com.aresa.med.adapter.in.web.dto;

import com.aresa.med.application.port.in.CompleteUploadResult;

/** {@code file} là null khi tệp bị từ chối. */
public record CompleteUploadResponse(FileRefResponse file, String state) {

    public static CompleteUploadResponse from(CompleteUploadResult result) {
        FileRefResponse file = result.file() == null ? null
                : new FileRefResponse(result.file().fileId(), result.file().fileVersion(),
                        result.file().sha256(), result.file().sizeBytes());
        return new CompleteUploadResponse(file, result.state().name());
    }
}
