package com.aresa.adapter.in.web.dto;

import java.util.List;

/** Trang lời mời theo cursor (UC-NET-05). nextCursor = null khi hết dữ liệu. */
public record InvitationPageResponse(List<InvitationResponse> items, String nextCursor) {
}
