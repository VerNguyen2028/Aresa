"use client";

import { useState } from "react";
import { FileText, Upload } from "lucide-react";
import { Button, Field, FormActions, Modal, TextArea } from "@/components/ui";
import { useApp } from "@/components/provider";
import { service } from "@/services/aresa-service";
import {
  getInterviewAttachmentError,
  getInterviewInvitationError,
} from "@/lib/interview-invitation";
import type { Application, InterviewInvitationInput } from "@/types";

const docxMime =
  "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

export default function InterviewInvitationForm({
  application,
  onClose,
  onSent,
}: {
  application: Application;
  onClose: () => void;
  onSent: () => void;
}) {
  const { data, run, busy } = useApp();
  const [subject, setSubject] = useState(
    `Thư mời phỏng vấn vị trí ${application.jobTitle}`,
  );
  const [startsAt, setStartsAt] = useState("");
  const [format, setFormat] = useState<"onsite" | "online">("onsite");
  const [location, setLocation] = useState("");
  const [meetingUrl, setMeetingUrl] = useState("");
  const [contact, setContact] = useState(data.session?.email ?? "");
  const [message, setMessage] = useState(
    `Chào ${application.name}, ${application.company} mời bạn tham gia phỏng vấn vị trí ${application.jobTitle}. Bạn vui lòng xem thư mời đính kèm và liên hệ nếu cần thay đổi lịch.`,
  );
  const [attachment, setAttachment] = useState<
    InterviewInvitationInput["attachment"] | null
  >(null);
  const [reading, setReading] = useState(false);
  const [error, setError] = useState("");
  return (
    <Modal
      title="Gửi thư mời phỏng vấn"
      onClose={() => {
        if (!busy && !reading) onClose();
      }}
    >
      <form
        onSubmit={async (event) => {
          event.preventDefault();
          if (busy || reading) return;
          setError("");
          if (!attachment) {
            setError("Vui lòng tải lên tệp thư mời phỏng vấn.");
            return;
          }
          const time = Date.parse(startsAt);
          const input: InterviewInvitationInput = {
            subject,
            startsAt: Number.isFinite(time) ? new Date(time).toISOString() : "",
            format,
            location: format === "onsite" ? location : "",
            meetingUrl: format === "online" ? meetingUrl : "",
            contact,
            message,
            attachment,
          };
          const invalid = getInterviewInvitationError(input);
          if (invalid) {
            setError(invalid);
            return;
          }
          if (
            await run(
              service.sendInterviewInvitation(application.id, input),
              "Đã gửi thư mời vào thông báo của ứng viên",
            )
          )
            onSent();
          else
            setError(
              "Chưa gửi được thư mời. Vui lòng kiểm tra thông báo lỗi rồi thử lại.",
            );
        }}
      >
        <fieldset
          className="stack"
          disabled={busy || reading}
          style={{ border: 0, padding: 0, minWidth: 0 }}
        >
          <p>
            Gửi đến <strong>{application.name}</strong> · {application.email}
          </p>
          <Field
            label="Thư mời phỏng vấn"
            type="file"
            required
            accept={`.pdf,.docx,application/pdf,${docxMime}`}
            hint="Tải thư mời từ máy lên. PDF hoặc DOCX, tối đa 5 MB. Ứng viên có thể tải tệp này từ thông báo."
            onChange={async (event) => {
              const input = event.currentTarget;
              const file = input.files?.[0];
              setAttachment(null);
              setError("");
              if (!file) return;
              const mimeType =
                file.type ||
                (/\.pdf$/i.test(file.name)
                  ? "application/pdf"
                  : /\.docx$/i.test(file.name)
                    ? docxMime
                    : "");
              if (
                file.size <= 0 ||
                file.size > 5 * 1024 * 1024 ||
                !["application/pdf", docxMime].includes(mimeType)
              ) {
                setError(
                  "Hãy chọn thư mời PDF hoặc DOCX có dung lượng từ 1 byte đến 5 MB.",
                );
                input.value = "";
                return;
              }
              setReading(true);
              try {
                const dataUrl = await new Promise<string>((resolve, reject) => {
                  const reader = new FileReader();
                  reader.onload = () =>
                    typeof reader.result === "string"
                      ? resolve(reader.result)
                      : reject(new Error("Không đọc được tệp thư mời."));
                  reader.onerror = () =>
                    reject(
                      new Error(
                        "Không đọc được tệp thư mời. Vui lòng chọn lại tệp.",
                      ),
                    );
                  reader.readAsDataURL(file);
                });
                const selected = {
                  name: file.name,
                  mimeType,
                  size: file.size,
                  dataUrl: file.type
                    ? dataUrl
                    : dataUrl.replace(
                        /^data:[^;]*;base64,/,
                        `data:${mimeType};base64,`,
                      ),
                };
                const invalid = getInterviewAttachmentError(selected);
                if (invalid) throw new Error(invalid);
                setAttachment(selected);
              } catch (cause) {
                input.value = "";
                setError(
                  cause instanceof Error
                    ? cause.message
                    : "Không đọc được tệp thư mời.",
                );
              } finally {
                setReading(false);
              }
            }}
          />
          {attachment && (
            <div className="file-row">
              <FileText size={22} />
              <div className="grow">
                <strong style={{ overflowWrap: "anywhere" }}>
                  {attachment.name}
                </strong>
                <p className="small muted">
                  {Math.ceil(attachment.size / 1024)} KB · Đã tải lên
                </p>
              </div>
            </div>
          )}
          <Field
            label="Tiêu đề thư mời"
            required
            value={subject}
            onChange={(event) => setSubject(event.target.value)}
            maxLength={200}
          />
          <Field
            label="Thời gian phỏng vấn"
            type="datetime-local"
            required
            value={startsAt}
            onChange={(event) => setStartsAt(event.target.value)}
            hint="Theo giờ trên thiết bị của bạn. Thời gian phải ở tương lai."
          />
          <label className="field">
            <span>Hình thức phỏng vấn</span>
            <select
              value={format}
              onChange={(event) =>
                setFormat(event.target.value as "onsite" | "online")
              }
            >
              <option value="onsite">Trực tiếp</option>
              <option value="online">Trực tuyến</option>
            </select>
          </label>
          {format === "onsite" ? (
            <Field
              label="Địa điểm phỏng vấn"
              required
              value={location}
              onChange={(event) => setLocation(event.target.value)}
              maxLength={500}
              placeholder="Địa chỉ văn phòng, tầng và phòng phỏng vấn"
            />
          ) : (
            <Field
              label="Liên kết phỏng vấn"
              type="url"
              required
              value={meetingUrl}
              onChange={(event) => setMeetingUrl(event.target.value)}
              maxLength={2000}
              placeholder="https://meet.google.com/..."
            />
          )}
          <Field
            label="Thông tin liên hệ"
            required
            value={contact}
            onChange={(event) => setContact(event.target.value)}
            maxLength={200}
            placeholder="Email hoặc số điện thoại của bộ phận tuyển dụng"
          />
          <TextArea
            label="Lời nhắn cho ứng viên"
            required
            value={message}
            onChange={(event) => setMessage(event.target.value)}
            maxLength={5000}
            rows={4}
          />
          {error && <p role="alert">{error}</p>}
          <FormActions>
            <Button type="button" variant="ghost" onClick={onClose}>
              Hủy
            </Button>
            <Button type="submit">
              <Upload size={16} />
              {reading ? "Đang đọc tệp…" : busy ? "Đang gửi…" : "Gửi thư mời"}
            </Button>
          </FormActions>
        </fieldset>
      </form>
    </Modal>
  );
}
