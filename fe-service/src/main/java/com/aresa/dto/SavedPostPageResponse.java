package com.aresa.dto;

import java.util.List;

public record SavedPostPageResponse(List<SavedPostItem> items, String nextCursor) {
}
