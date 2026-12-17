"use client";

import { useEffect, useRef, useState } from "react";
import { Send, Users } from "lucide-react";
import { Badge, Button, Card, Field, FormActions, Modal, TextArea } from "@/components/ui";
import { useApp } from "@/components/provider";
import { getInterviewDetailsError } from "@/lib/interview-invitation";
import { interviewApi, type InterviewDetails, type InterviewRoster } from "@/services/interview-api";
import "./bulk-interview-invitation.css";

const messageFor = (error: unknown) =>
  error instanceof Error ? error.message : "Chưa thể xử lý thư mời. Vui lòng thử lại.";

export default function BulkInterviewInvitation({ jobId }: { jobId: string }) {
  const [open, setOpen] = useState(false);

  return (
    <>
      <Card className="bulk-interview-entry between wrap">
        <div className="row">
          <span className="bulk-interview-icon" aria-hidden="true"><Users size={21} /></span>
          <div>
            <h3>Mời phỏng vấn hàng loạt</h3>
            <p className="muted small">Gửi một lịch phỏng vấn chung cho các hồ sơ đã chọn vào vòng phỏng vấn của tin này.</p>
          </div>
        </div>
        <Button onClick={() => setOpen(true)}><Send size={16} /> Gửi lời mời phỏng vấn</Button>
      </Card>
      {open && <BulkInterviewDialog jobId={jobId} onClose={() => setOpen(false)} />}
    </>
  );
}

function BulkInterviewDialog({ jobId, onClose }: { jobId: string; onClose: () => void }) {
  const { data } = useApp();
  const [page, setPage] = useState(0);
  const [revision, setRevision] = useState(0);
  const [roster, setRoster] = useState<InterviewRoster>();
  const [loadError, setLoadError] = useState("");
  const [formError, setFormError] = useState("");
  const [format, setFormat] = useState<"onsite" | "online">("onsite");
  const [sending, setSending] = useState(false);
  const [queued, setQueued] = useState<number>();
  const sendingRef = useRef(false);
  const attempt = useRef<{ fingerprint: string; key: string } | null>(null);

  useEffect(() => {
    const controller = new AbortController();
    setLoadError("");
    interviewApi.roster(jobId, page, controller.signal)
      .then((value) => {
        if (!controller.signal.aborted) setRoster(value);
      })
      .catch((error) => {
        if (!controller.signal.aborted) setLoadError(messageFor(error));
      });
    return () => controller.abort();
  }, [jobId, page, revision]);

  function refresh() {
    setRevision((value) => value + 1);
  }

  async function send(form: HTMLFormElement) {
    if (!roster?.counts.ready || sendingRef.current || queued !== undefined || loadError) return;
    const values = new FormData(form);
    const read = (name: string) => String(values.get(name) ?? "");
    const startsAt = Date.parse(read("startsAt") + "+07:00");
    const details: InterviewDetails = {
      subject: read("subject"),
      startsAt: Number.isFinite(startsAt) ? new Date(startsAt).toISOString() : "",
      format,
      location: read("location"),
      meetingUrl: read("meetingUrl"),
      contact: read("contact"),
      message: read("message"),
    };
    const invalid = getInterviewDetailsError(details);
    if (invalid) {
      setFormError(invalid);
      return;
    }

    const count = roster.counts.ready;
    const fingerprint = JSON.stringify({ count, details });
    if (attempt.current?.fingerprint !== fingerprint) {
      attempt.current = { fingerprint, key: crypto.randomUUID() };
    }
    sendingRef.current = true;
    setSending(true);
    setFormError("");
    try {
      const result = await interviewApi.sendBatch(jobId, details, count, attempt.current.key);
      setQueued(result.queued);
      setPage(0);
      refresh();
    } catch (error) {
      setFormError(messageFor(error));
    } finally {
      sendingRef.current = false;
      setSending(false);
    }
  }

  return (
    <Modal title="Gửi lời mời phỏng vấn" onClose={() => { if (!sendingRef.current) onClose(); }}>
      <div className="stack bulk-interview">
        {loadError && <p role="alert">{loadError}</p>}
        {!roster && !loadError && <p role="status">Đang tải danh sách phỏng vấn…</p>}
        {roster && (
          <>
            <div className="between wrap">
              <h3>{roster.jobTitle}</h3>
              <Button type="button" variant="ghost" disabled={sending} onClick={refresh}>Làm mới danh sách</Button>
            </div>
            <div className="bulk-interview-counts">
              <div><strong>{roster.counts.total}</strong><span>Đã chọn phỏng vấn</span></div>
              <div><strong>{roster.counts.ready}</strong><span>Sẵn sàng gửi</span></div>
              <div><strong>{roster.counts.queued}</strong><span>Đang chuyển</span></div>
              <div><strong>{roster.counts.delivered}</strong><span>Đã gửi</span></div>
            </div>
            {roster.counts.missingName > 0 && (
              <p role="status">{roster.counts.missingName} hồ sơ thiếu họ tên sẽ được bỏ qua.</p>
            )}
            {roster.items.length > 0 && (
              <details className="bulk-interview-roster">
                <summary>Xem danh sách ứng viên phỏng vấn</summary>
                <ul>
                  {roster.items.map((person) => (
                    <li className="between wrap" key={person.applicationId}>
                      <span>{person.name ?? "Chưa cung cấp họ tên"}</span>
                      <Badge tone={person.deliveredAt ? "green" : undefined}>
                        {person.deliveredAt ? "Đã gửi" : person.invited ? "Đang chuyển" : person.name ? "Chưa gửi" : "Thiếu họ tên"}
                      </Badge>
                    </li>
                  ))}
                </ul>
                {roster.totalPages > 1 && (
                  <FormActions>
                    <Button type="button" variant="secondary" disabled={page === 0 || sending}
                      onClick={() => setPage(page - 1)}>Trang trước</Button>
                    <span>Trang {roster.page + 1}/{roster.totalPages}</span>
                    <Button type="button" variant="secondary" disabled={page >= roster.totalPages - 1 || sending}
                      onClick={() => setPage(page + 1)}>Trang sau</Button>
                  </FormActions>
                )}
              </details>
            )}
            {queued !== undefined ? (
              <p role="status"><strong>Đã lưu {queued} lời mời.</strong> Hệ thống đang chuyển thư vào mục Thông báo của từng ứng viên.</p>
            ) : (
              <form onSubmit={(event) => {
                event.preventDefault();
                void send(event.currentTarget);
              }}>
                <fieldset className="stack-sm" disabled={sending}>
                  <Field label="Tiêu đề thư mời" name="subject" required maxLength={200}
                    defaultValue={`Thư mời phỏng vấn vị trí ${roster.jobTitle}`.slice(0, 200)} />
                  <Field label="Thời gian phỏng vấn" name="startsAt" type="datetime-local" required
                    hint="Giờ Việt Nam (UTC+7). Tất cả người nhận trong đợt này dùng chung lịch." />
                  <label className="field">
                    <span>Hình thức phỏng vấn</span>
                    <select value={format} onChange={(event) => setFormat(event.target.value === "online" ? "online" : "onsite")}>
                      <option value="onsite">Trực tiếp</option>
                      <option value="online">Trực tuyến</option>
                    </select>
                  </label>
                  {format === "onsite"
                    ? <Field key="location" label="Địa điểm phỏng vấn" name="location" required maxLength={500} />
                    : <Field key="meetingUrl" label="Liên kết phỏng vấn" name="meetingUrl" type="url" required maxLength={2000} />}
                  <Field label="Thông tin liên hệ" name="contact" required maxLength={200} defaultValue={data.session?.email ?? ""} />
                  <TextArea label="Lời nhắn chung" name="message" required rows={4} maxLength={5000}
                    defaultValue="Mời bạn tham gia buổi phỏng vấn theo lịch trên. Vui lòng liên hệ bộ phận tuyển dụng nếu cần đổi lịch." />
                  <p className="muted small">Aresa tự thêm lời chào có họ tên vào thư của từng người nhận.</p>
                  {formError && <p role="alert">{formError}</p>}
                  <FormActions>
                    <Button type="button" variant="ghost" onClick={onClose}>Hủy</Button>
                    <Button type="submit" disabled={!roster.counts.ready || !!loadError}>
                      <Send size={16} />
                      {sending ? "Đang lưu lời mời…" : `Gửi cho ${roster.counts.ready} ứng viên`}
                    </Button>
                  </FormActions>
                </fieldset>
              </form>
            )}
          </>
        )}
        {!roster && loadError && <Button variant="secondary" onClick={refresh}>Thử lại</Button>}
        {queued !== undefined && <Button variant="secondary" onClick={onClose}>Đóng</Button>}
      </div>
    </Modal>
  );
}
