package com.aresa.dto;

import java.util.Map;
import java.util.UUID;

import lombok.Data;

/**
 * DTO hồ sơ public đã lọc quyền (SFS-PRO-PRO-01/11).
 * Mọi field nhạy cảm bị loại trước khi serialize nếu viewer thiếu quyền.
 */
@Data
public class ProfileDto {
    private UUID accountId;
    private String displayName;
    private String headline;
    private String location;
    private String about;
    private Long version;
    private String contactEmail;
    private UUID avatarFileId;
    private UUID coverFileId;
    private Map<String, String> visibility;
    private boolean preview;
}
