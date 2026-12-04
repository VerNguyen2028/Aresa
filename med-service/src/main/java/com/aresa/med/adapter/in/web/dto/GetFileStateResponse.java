package com.aresa.med.adapter.in.web.dto;

import com.aresa.med.application.port.in.FileStateView;

public record GetFileStateResponse(String state, long actualSize, String detectedMime, String reasonCode) {

    public static GetFileStateResponse from(FileStateView view) {
        return new GetFileStateResponse(view.state().name(), view.actualSize(), view.detectedMime(),
                view.reasonCode());
    }
}
