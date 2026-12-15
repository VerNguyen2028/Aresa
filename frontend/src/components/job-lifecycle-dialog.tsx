"use client";

import { useState } from "react";
import { Button, Field, FormActions, Modal } from "./ui";
import { deadlineISO, deadlineTime, recruitmentDate } from "@/lib/job-deadline";

export type JobLifecycleAction = "renew" | "repost" | "restart" | "delete";
export const jobActionLabels = {
  renew: "Gia hạn",
  repost: "Đăng tuyển lại",
  restart: "Tuyển lại",
  delete: "Xóa bài đăng tuyển",
};

export function JobLifecycleDialog({
  action,
  active = false,
  paused = false,
  draft = false,
  title,
  deadline,
  onClose,
  onConfirm,
}: {
  action: JobLifecycleAction;
  active?: boolean;
  paused?: boolean;
  draft?: boolean;
  title: string;
  deadline: string | null;
  onClose: () => void;
  onConfirm: (date: string, keepApplications: boolean) => Promise<boolean | void>;
}) {
  const [date, setDate] = useState("");
  const [keepApplications, setKeepApplications] = useState(true);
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
            if ((await onConfirm(date, keepApplications)) !== false) onClose();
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
        {action === "restart" ? (
          <fieldset className="stack-sm">
            <legend>Cách tuyển lại</legend>
            <label>
              <input type="radio" name="restart-mode" checked={keepApplications} disabled={busy}
                onChange={() => setKeepApplications(true)} /> Giữ nguyên hồ sơ cũ
            </label>
            <label>
              <input type="radio" name="restart-mode" checked={!keepApplications} disabled={busy}
                onChange={() => setKeepApplications(false)} /> Tuyển lại từ đầu
            </label>
            <p>{keepApplications
              ? "Mở lại tin này và giữ nguyên hồ sơ cùng trạng thái xét duyệt."
              : "Tạo tin mới với danh sách hồ sơ trống. Tin và hồ sơ của đợt cũ vẫn có trong lịch sử."}</p>
          </fieldset>
        ) : <p>
          {action === "renew"
            ? paused
              ? "Đổi hạn nhận hồ sơ. Tin vẫn tạm dừng cho đến khi bạn mở lại."
              : active
              ? "Đổi hạn nhận hồ sơ. Tin tiếp tục tuyển và giữ nguyên các hồ sơ đã nộp."
              : "Mở lại tin hiện tại với hạn tuyển mới. Các hồ sơ đã nộp được giữ nguyên."
            : action === "repost"
              ? "Đợt mới có danh sách ứng viên riêng. Ứng viên có hồ sơ đang xử lý ở đợt trước chưa thể nộp lại."
              : draft
                ? "Bản nháp sẽ được gỡ khỏi danh sách tin tuyển dụng."
                : "Tin sẽ được gỡ khỏi danh sách đang quản lý. Tin và hồ sơ vẫn xem được trong lịch sử."}
        </p>}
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
              : `Xác nhận ${action === "renew" ? "gia hạn" : action === "delete" ? "xóa tin" : "tuyển lại"}`}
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
