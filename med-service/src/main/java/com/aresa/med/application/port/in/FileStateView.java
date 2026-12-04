package com.aresa.med.application.port.in;

import com.aresa.med.domain.model.FileObjectStatus;

public record FileStateView(FileObjectStatus state, long actualSize, String detectedMime, String reasonCode) {
}
