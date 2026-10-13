package com.aresa.dto;

import java.util.List;

/** Trang kết nối theo cursor (UC-NET-11). nextCursor = null khi hết dữ liệu. */
public record ConnectionPageResponse(List<ConnectionResponse> items, String nextCursor) {
}
