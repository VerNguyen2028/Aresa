package com.aresa.med.application.port.in;

import com.aresa.med.domain.model.FileObjectStatus;

/** {@code file} là null khi tệp bị từ chối. */
public record CompleteUploadResult(FileRef file, FileObjectStatus state) {
}
