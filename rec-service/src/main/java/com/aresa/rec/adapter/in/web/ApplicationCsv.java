package com.aresa.rec.adapter.in.web;

import com.aresa.rec.application.dto.ApplicationExportRow;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

final class ApplicationCsv {
    private static final Pattern FORMULA_PREFIX = Pattern.compile("^[\\p{Z}\\p{Cc}\\p{Cf}]*[=+@＝＋＠－-]");

    private ApplicationCsv() {}

    static byte[] encode(List<ApplicationExportRow> rows, JsonMapper mapper) {
        // The UTF-8 BOM lets Excel open Vietnamese text correctly.
        var csv = new StringBuilder("\uFEFF");
        appendRow(csv, "Mã hồ sơ", "Họ và tên", "Số điện thoại", "Vị trí",
                "Trạng thái", "Danh sách chọn", "Thời điểm nộp (UTC)");
        for (var row : rows) {
            var answers = mapper.readTree(row.answers());
            var details = answers.path("applicationDetails");
            appendRow(csv, row.id().toString(),
                    firstText(details.path("fullName"), answers.path("Họ và tên"), answers.path("Họ tên")),
                    firstText(details.path("phone"), answers.path("Số điện thoại")),
                    row.jobTitle(), switch (row.status()) {
                        case SUBMITTED -> "Đã nộp";
                        case REVIEWING -> "Đang xem xét";
                        case INTERVIEW -> "Phỏng vấn";
                        case APPROVED -> "Đã phê duyệt";
                        case ACCEPTED -> "Ứng viên đã đồng ý";
                        case HIRED -> "Đã tuyển";
                        case REJECTED -> "Từ chối";
                        case WITHDRAWN -> "Đã rút";
                    }, row.shortlisted() ? "Có" : "Không", row.submittedAt().toString());
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String firstText(JsonNode... values) {
        for (var value : values) {
            if (value.isTextual() && !value.asText().isBlank()) return value.asText().strip();
        }
        return "";
    }

    private static void appendRow(StringBuilder csv, String... values) {
        for (int index = 0; index < values.length; index++) {
            if (index > 0) csv.append(',');
            String value = values[index];
            csv.append('"');
            if (FORMULA_PREFIX.matcher(value).find() || (!value.isEmpty() && "\t\r\n".indexOf(value.charAt(0)) >= 0)) {
                csv.append('\'');
            }
            csv.append(value.replace("\"", "\"\"")).append('"');
        }
        csv.append("\r\n");
    }
}
