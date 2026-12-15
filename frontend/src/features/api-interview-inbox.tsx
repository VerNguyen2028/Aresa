"use client";

import { useEffect, useState } from "react";
import { Briefcase, Check, Mail } from "lucide-react";
import { Button, ButtonLink, Card, Empty, IconButton, Modal, PageHeading, Tabs } from "@/components/ui";
import { inboxChangedEvent, interviewApi, notificationsApi, type CandidateInvitation, type InboxNotice } from "@/services/interview-api";
import InterviewInvitationDetails from "./interview-invitation-details";
import "./interview-notifications.css";

const errorMessage = (error: unknown) =>
  error instanceof Error ? error.message : "Chưa thể tải thông báo. Vui lòng thử lại.";

function InvitationPopup({
  resourceId,
  onClose,
}: {
  resourceId: string;
  onClose: () => void;
}) {
  const [result, setResult] = useState<CandidateInvitation>();
  const [error, setError] = useState("");
  const [revision, setRevision] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setError("");
    interviewApi.candidate(resourceId, controller.signal)
      .then((invitation) => {
        if (!controller.signal.aborted) setResult(invitation);
      })
      .catch((cause) => {
        if (!controller.signal.aborted) setError(errorMessage(cause));
      });
    return () => controller.abort();
  }, [resourceId, revision]);

  return (
    <Modal title="Thư mời phỏng vấn" onClose={onClose}>
      {result ? (
        <InterviewInvitationDetails
          details={result.metadata.invitation.details}
          company={result.companyName}
          jobTitle={result.jobTitle}
          attachment={{ ...result.metadata.invitation.attachment, href: interviewApi.attachment(resourceId) }}
          onClose={onClose}
        />
      ) : error ? (
        <div className="stack-sm">
          <p role="alert">{error}</p>
          <Button variant="secondary" onClick={() => setRevision((value) => value + 1)}>Thử lại</Button>
        </div>
      ) : (
        <p role="status">Đang tải thư mời…</p>
      )}
    </Modal>
  );
}

export default function ApiInterviewInbox() {
  const [notices, setNotices] = useState<InboxNotice[]>();
  const [tab, setTab] = useState("Tất cả");
  const [selected, setSelected] = useState<InboxNotice>();
  const [error, setError] = useState("");
  const [actionError, setActionError] = useState("");
  const [revision, setRevision] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    let pending = false;
    async function refresh() {
      if (pending || document.hidden) return;
      pending = true;
      try {
        const rows = await notificationsApi.list(controller.signal);
        if (!controller.signal.aborted) {
          setNotices(rows);
          setError("");
        }
      } catch (cause) {
        if (!controller.signal.aborted) setError(errorMessage(cause));
      } finally {
        pending = false;
      }
    }
    void refresh();
    const timer = window.setInterval(refresh, 15000);
    window.addEventListener("focus", refresh);
    return () => {
      controller.abort();
      window.clearInterval(timer);
      window.removeEventListener("focus", refresh);
    };
  }, [revision]);

  async function change(action: () => Promise<unknown>) {
    setActionError("");
    try {
      await action();
      setRevision((value) => value + 1);
      window.dispatchEvent(new Event(inboxChangedEvent));
    } catch (cause) {
      setActionError(errorMessage(cause));
    }
  }

  const visible = notices?.filter((notice) => tab !== "Chưa đọc" || !notice.readAt);
  const selectedInvitation = selected?.type === "InterviewInvitationSent" && selected.resourceId;

  return (
    <>
      <PageHeading
        title="Thông báo"
        action={(
          <Button variant="secondary" disabled={!notices?.some((notice) => !notice.readAt)}
                  onClick={() => void change(notificationsApi.readAll)}>
            <Check size={15} /> Đọc tất cả
          </Button>
        )}
      />
      <Tabs items={["Tất cả", "Chưa đọc"]} value={tab} onChange={setTab} />
      {(actionError || error) && (
        <Card className="stack-sm">
          <p role="alert">{actionError || error}</p>
          {error && <Button variant="secondary" onClick={() => setRevision((value) => value + 1)}>Thử lại</Button>}
        </Card>
      )}
      {!notices && !error && <p role="status">Đang tải thông báo…</p>}
      {visible && (
        <Card className="no-padding">
          {visible.map((notice) => (
            <div className={`notification ${notice.readAt ? "" : "unread"}`} key={notice.id}>
              <span className="interview-notice-icon" aria-hidden="true">
                {notice.type === "InterviewInvitationSent" ? <Mail size={21} /> : <Briefcase size={21} />}
              </span>
              <button
                type="button"
                className="interview-notice-link grow"
                onClick={() => {
                  setSelected(notice);
                  if (!notice.readAt) void change(() => notificationsApi.read(notice.id));
                }}
              >
                <strong>{notice.title}</strong>
                <small>{new Date(notice.createdAt).toLocaleString("vi-VN", { timeZone: "Asia/Ho_Chi_Minh" })}</small>
              </button>
              {!notice.readAt && <span className="unread-dot" role="img" aria-label="Chưa đọc" />}
              <IconButton label="Xóa thông báo" onClick={() => void change(() => notificationsApi.dismiss(notice.id))}>
                <span aria-hidden="true">×</span>
              </IconButton>
            </div>
          ))}
          {!visible.length && (
            <Empty title={tab === "Chưa đọc" ? "Bạn đã đọc tất cả thông báo" : "Chưa có thông báo"} />
          )}
        </Card>
      )}
      {selected && (selectedInvitation ? (
        <InvitationPopup key={selectedInvitation} resourceId={selectedInvitation} onClose={() => setSelected(undefined)} />
      ) : (
        <Modal title={selected.title} onClose={() => setSelected(undefined)}>
          <div className="stack-sm">
            {selected.type === "InterviewSelected" && (
              <>
                <p>Bạn có thể theo dõi hồ sơ và xem thư mời tại đây khi doanh nghiệp gửi lịch phỏng vấn.</p>
                <ButtonLink href={selected.resourceId ? `/applications?id=${encodeURIComponent(selected.resourceId)}` : "/applications"}>
                  Xem hồ sơ đã ứng tuyển
                </ButtonLink>
              </>
            )}
            {selected.type === "ConnectionInvited" && (
              <ButtonLink href="/network/invitations">Xem lời mời kết nối</ButtonLink>
            )}
            {(selected.type === "ConnectionAccepted" || selected.type === "UserFollowed") && (
              <ButtonLink href="/network?tab=connected">Xem mạng lưới</ButtonLink>
            )}
            {selected.type === "ChatMessageSent" && (
              <ButtonLink href={selected.resourceId ? `/messages?id=${encodeURIComponent(selected.resourceId)}` : "/messages"}>
                Mở cuộc trò chuyện
              </ButtonLink>
            )}
            {(selected.type === "PostLiked" || selected.type === "PostCommented") && (
              <ButtonLink href={selected.resourceId ? `/posts/detail?id=${encodeURIComponent(selected.resourceId)}` : "/feed"}>
                Xem bài viết
              </ButtonLink>
            )}
            {selected.type === "ApplicationStatusChanged" && (
              <ButtonLink href="/applications">Xem hồ sơ đã ứng tuyển</ButtonLink>
            )}
            {selected.type === "CandidateApprovalResponded" && (
              <ButtonLink href="/company/candidates">Xem danh sách ứng viên</ButtonLink>
            )}
          </div>
        </Modal>
      ))}
    </>
  );
}
