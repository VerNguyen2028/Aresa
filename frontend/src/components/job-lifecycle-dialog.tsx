"use client";

import { useState } from "react";
import { Button, Field, FormActions, Modal } from "./ui";
import { deadlineISO, deadlineTime, recruitmentDate } from "@/lib/job-deadline";

export type JobLifecycleAction = "renew" | "repost" | "delete";
export const jobActionLabels = {
  renew: "Gia hạn thời gian",
  repost: "Đăng tuyển lại",
  delete: "Xóa bài đăng tuyển",
};

export function JobLifecycleDialog({
  action,
  active = false,
  title,
  deadline,
  onClose,
  onConfirm,
}: {
  action: JobLifecycleAction;
  active?: boolean;
  title: string;
  deadline: string | null;
  onClose: () => void;
  onConfirm: (date: string) => Promise<boolean | void>;
}) {
  const [date, setDate] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  return (
    <Modal
      title={jobActionLabels[action]}
      onClose={() => {
        if (!busy) onClose();
      }}
    >
      <form
        className="stack"
        onSubmit={async (event) => {
          event.preventDefault();
          if (busy) return;
          setError("");
          try {
            if (action !== "delete") {
              deadlineISO(date);
              if (
                action === "renew" &&
                deadlineTime(date) <= deadlineTime(deadline)
              )
                throw new Error("Hạn mới phải sau hạn tuyển dụng cũ.");
            }
            setBusy(true);
            if ((await onConfirm(date)) !== false) onClose();
          } catch (cause) {
            setError(
              cause instanceof Error
                ? cause.message
                : "Không thể lưu thay đổi. Vui lòng thử lại.",
            );
          } finally {
            setBusy(false);
          }
        }}
      >
        <h3>{title}</h3>
        <p>
          {action === "renew"
            ? active
              ? "Đổi hạn nhận hồ sơ. Tin tiếp tục tuyển và giữ nguyên các hồ sơ đã nộp."
              : "Mở lại tin hiện tại với hạn tuyển mới. Các hồ sơ đã nộp được giữ nguyên."
            : action === "repost"
              ? "Tạo tin mới từ nội dung này với đợt tuyển mới. Tin cũ và lịch sử ứng tuyển được giữ lại."
              : "Tin sẽ được gỡ khỏi danh sách tuyển dụng. Lịch sử và các hồ sơ ứng viên đã nộp vẫn được giữ lại."}
        </p>
        {action !== "delete" && (
          <Field
            label="Ngày kết thúc tuyển mới"
            type="date"
            required
            min={recruitmentDate()}
            hint="Tin tự đóng sau 23:59 ngày đã chọn (giờ Việt Nam)."
            value={date}
            onChange={(event) => setDate(event.target.value)}
            disabled={busy}
          />
        )}
        {error && <p role="alert">{error}</p>}
        <FormActions>
          <Button
            type="submit"
            variant={action === "delete" ? "danger" : "primary"}
            disabled={busy}
          >
            {busy
              ? "Đang xử lý…"
              : `Xác nhận ${action === "renew" ? "gia hạn" : action === "repost" ? "đăng tuyển lại" : "xóa tin"}`}
          </Button>
          <Button
            type="button"
            variant="ghost"
            disabled={busy}
            onClick={onClose}
          >
            Hủy
          </Button>
        </FormActions>
      </form>
    </Modal>
  );
}
