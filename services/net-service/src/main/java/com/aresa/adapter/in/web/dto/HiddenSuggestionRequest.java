package com.aresa.adapter.in.web.dto;

import jakarta.validation.constraints.Size;

public record HiddenSuggestionRequest(
        @Size(max = 500, message = "feedback tối đa 500 ký tự") String feedback) {
}
