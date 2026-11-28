package com.aresa.med.domain;

import java.util.EnumSet;
import java.util.Set;

/** Purpose lúc UPLOAD (quyết định giới hạn + định dạng). Usage purpose của owner là chuỗi riêng. */
public enum Purpose {
    CV(FileType.PDF, FileType.DOCX),
    AVATAR(FileType.PNG, FileType.JPG, FileType.GIF),
    COVER(FileType.PNG, FileType.JPG),
    COMPANY_LOGO(FileType.PNG, FileType.JPG),
    FEATURED(FileType.PDF, FileType.PNG, FileType.JPG, FileType.GIF, FileType.MP4),
    CHATBOT_SOURCE(FileType.PDF, FileType.TEXT),
    MESSAGE_ATTACHMENT(FileType.PDF, FileType.DOCX, FileType.PNG, FileType.JPG, FileType.GIF),
    VERIFICATION_EVIDENCE(FileType.PDF, FileType.DOCX, FileType.PNG, FileType.JPG),
    REPORT_EXPORT(FileType.PDF, FileType.XLSX);

    private final Set<FileType> allowed;

    Purpose(FileType first, FileType... rest) { this.allowed = EnumSet.of(first, rest); }

    public boolean allows(FileType t) { return allowed.contains(t); }
}
