import type { InterviewInvitationInput, Notice, Session } from "@/types";

export function getInterviewAttachmentError(
  attachment: InterviewInvitationInput["attachment"] | null | undefined,
): string | undefined {
  if (!attachment) return "Vui lòng tải lên tệp thư mời phỏng vấn.";
  if (
    typeof attachment.name !== "string" ||
    !attachment.name.trim() ||
    attachment.name.length > 200 ||
    /[\\/\u0000-\u001f]/.test(attachment.name) ||
    typeof attachment.mimeType !== "string" ||
    !Number.isInteger(attachment.size) ||
    attachment.size <= 0 ||
    typeof attachment.dataUrl !== "string"
  )
    return "Thông tin tệp thư mời không hợp lệ.";
  if (attachment.size > 5 * 1024 * 1024)
    return "Tệp thư mời không được vượt quá 5 MB.";
  const pdf =
    attachment.mimeType === "application/pdf" &&
    /\.pdf$/i.test(attachment.name);
  const docx =
    attachment.mimeType ===
      "application/vnd.openxmlformats-officedocument.wordprocessingml.document" &&
    /\.docx$/i.test(attachment.name);
  if (!pdf && !docx)
    return "Thư mời chỉ chấp nhận tệp PDF hoặc DOCX đúng định dạng.";
  const prefix = `data:${attachment.mimeType};base64,`;
  if (
    !attachment.dataUrl.startsWith(prefix) ||
    attachment.dataUrl.length !==
      prefix.length + Math.ceil(attachment.size / 3) * 4
  )
    return "Nội dung tệp thư mời không khớp định dạng hoặc dung lượng.";
  const encoded = attachment.dataUrl.slice(prefix.length);
  if (!/^[A-Za-z0-9+/]+={0,2}$/.test(encoded))
    return "Nội dung tệp thư mời không hợp lệ.";
  try {
    const bytes = atob(encoded);
    if (bytes.length !== attachment.size)
      return "Dung lượng tệp thư mời không khớp nội dung.";
    if (pdf && !bytes.startsWith("%PDF-"))
      return "Nội dung tệp không phải PDF hợp lệ.";
    if (
      docx &&
      (!bytes.startsWith("PK\u0003\u0004") ||
        !bytes.includes("[Content_Types].xml") ||
        !bytes.includes("word/document.xml"))
    )
      return "Nội dung tệp không phải DOCX hợp lệ.";
  } catch {
    return "Không đọc được nội dung tệp thư mời.";
  }
}

export function noticeBelongsToSession(
  notice: Notice,
  session: Session | null,
): boolean {
  if (!session) return false;
  if (!notice.recipientEmail) return true;
  return (
    session.role === "member" &&
    notice.recipientEmail.trim().toLowerCase() ===
      session.email.trim().toLowerCase()
  );
}

export function formatInterviewTime(value: string): string {
  return new Date(value).toLocaleString("vi-VN", {
    timeZone: "Asia/Ho_Chi_Minh",
    dateStyle: "full",
    timeStyle: "short",
  });
}

export function getInterviewDetailsError(
  input: Omit<InterviewInvitationInput, "attachment">,
): string | undefined {
  if (
    !input ||
    [
      "subject",
      "startsAt",
      "location",
      "meetingUrl",
      "contact",
      "message",
    ].some(
      (field) =>
        typeof input[field as keyof typeof input] !== "string",
    )
  )
    return "Thông tin thư mời không hợp lệ.";
  if (!input.subject.trim() || input.subject.trim().length > 200)
    return "Vui lòng nhập tiêu đề thư mời, tối đa 200 ký tự.";
  const startsAt = Date.parse(input.startsAt);
  if (!Number.isFinite(startsAt) || startsAt <= Date.now())
    return "Thời gian phỏng vấn phải ở tương lai.";
  if (input.format !== "onsite" && input.format !== "online")
    return "Vui lòng chọn hình thức phỏng vấn.";
  if (
    input.format === "onsite" &&
    (!input.location.trim() || input.location.trim().length > 500)
  )
    return "Vui lòng nhập địa điểm phỏng vấn, tối đa 500 ký tự.";
  if (input.format === "online") {
    try {
      if (
        input.meetingUrl.trim().length > 2000 ||
        new URL(input.meetingUrl.trim()).protocol !== "https:"
      )
        return "Vui lòng nhập liên kết họp HTTPS hợp lệ.";
    } catch {
      return "Vui lòng nhập liên kết họp HTTPS hợp lệ.";
    }
  }
  if (!input.contact.trim() || input.contact.trim().length > 200)
    return "Vui lòng nhập thông tin liên hệ, tối đa 200 ký tự.";
  if (!input.message.trim() || input.message.trim().length > 5000)
    return "Vui lòng nhập nội dung thư mời, tối đa 5.000 ký tự.";
}

export function getInterviewInvitationError(input: InterviewInvitationInput): string | undefined {
  return getInterviewDetailsError(input) ?? getInterviewAttachmentError(input.attachment);
}
