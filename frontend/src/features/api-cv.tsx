"use client";

import { useEffect, useState, type ChangeEvent } from "react";
import { Card, Field, PageHeading } from "@/components/ui";
import { cvApi, MAX_CV_BYTES, type SavedCv } from "@/services/cv-api";
import type { RecApplication } from "@/services/rec-api";
import { CvEvaluateButton } from "./ai-assistant";

const formatSize = (size: number) =>
  `${new Intl.NumberFormat("vi-VN", { maximumFractionDigits: 1 }).format(size / 1000)} KB`;
const errorText = (error: unknown) =>
  error instanceof Error
    ? error.message
    : "Không thể xử lý tệp CV. Vui lòng thử lại.";

export function CvPicker({
  selected,
  onSelect,
  onUploading,
  disabled,
}: {
  selected?: SavedCv | null;
  onSelect?: (file: SavedCv | null) => void;
  onUploading?: (busy: boolean) => void;
  disabled?: boolean;
}) {
  const [files, setFiles] = useState<SavedCv[]>([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    cvApi
      .list(controller.signal)
      .then((result) => {
        if (!controller.signal.aborted) setFiles(result);
      })
      .catch((cause) => {
        if (!controller.signal.aborted) setError(errorText(cause));
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, []);

  async function upload(event: ChangeEvent<HTMLInputElement>) {
    const input = event.currentTarget;
    const file = input.files?.[0];
    input.value = "";
    if (!file || uploading || disabled) return;
    setError("");
    if (
      !/\.(pdf|docx)$/i.test(file.name) ||
      !file.size ||
      file.size > MAX_CV_BYTES
    ) {
      setError("Chọn tệp PDF hoặc DOCX có dung lượng tối đa 5 MB.");
      return;
    }
    setUploading(true);
    onUploading?.(true);
    try {
      const result = await cvApi.upload(file);
      setFiles((current) => [result, ...current]);
      onSelect?.(result);
    } catch (cause) {
      setError(errorText(cause));
    } finally {
      setUploading(false);
      onUploading?.(false);
    }
  }

  return (
    <section className="stack">
      {onSelect && <h2>CV ứng tuyển</h2>}
      <Field
        label="Tải CV từ máy"
        type="file"
        accept=".pdf,.docx"
        hint="PDF hoặc DOCX, tối đa 5 MB."
        disabled={disabled || uploading || loading}
        onChange={upload}
      />
      {onSelect && (
        <label className="field">
          <span>Chọn CV đã lưu</span>
          <select
            aria-label="Chọn CV đã lưu"
            value={selected?.cvFileId ?? ""}
            disabled={disabled || uploading || loading}
            onChange={(event) =>
              onSelect(
                files.find((file) => file.cvFileId === event.target.value) ??
                  null,
              )
            }
          >
            <option value="">
              {files.length ? "Không đính kèm CV" : "Chưa có CV đã lưu"}
            </option>
            {files.map((file) => (
              <option key={file.cvFileId} value={file.cvFileId}>
                {file.cvFileName} ·{" "}
                {new Date(file.createdAt).toLocaleDateString("vi-VN")}
              </option>
            ))}
          </select>
        </label>
      )}
      {onSelect && selected && (
        <div className="between wrap notice-box" role="status">
          <span>
            Đang đính kèm CV: <strong>{selected.cvFileName}</strong> (
            {formatSize(selected.cvSizeBytes)})
          </span>
          <a
            className="btn btn-secondary"
            href={cvApi.personalDownload(selected.cvFileId)}
            target="_blank"
            rel="noopener"
          >
            Xem / Tải CV
          </a>
        </div>
      )}
      {loading && <p role="status">Đang tải danh sách CV…</p>}
      {uploading && <p role="status">Đang tải CV lên…</p>}
      {error && <p role="alert">{error}</p>}
      {!onSelect &&
        !loading &&
        (files.length ? (
          <ul className="stack-sm">
            {files.map((file) => (
              <li key={file.cvFileId} className="stack-sm">
                <div className="between wrap">
                  <span>
                    {file.cvFileName} · {formatSize(file.cvSizeBytes)}
                  </span>
                  <a
                    className="btn btn-secondary"
                    href={cvApi.personalDownload(file.cvFileId)}
                  >
                    Tải xuống
                  </a>
                </div>
                <CvEvaluateButton cv={file} />
              </li>
            ))}
          </ul>
        ) : (
          <p className="muted">Bạn chưa lưu CV nào.</p>
        ))}
    </section>
  );
}

export function ApplicationCv({
  application,
}: {
  application: RecApplication;
}) {
  return application.cvFileId ? (
    <p>
      <a
        className="btn btn-secondary"
        href={cvApi.applicationDownload(application.id)}
        target="_blank"
        rel="noopener"
      >
        Tải CV ({application.cvFileName ?? "đính kèm"})
      </a>
    </p>
  ) : (
    <p className="muted">CV chưa được đính kèm.</p>
  );
}

export function ApiCv() {
  return (
    <div className="form-width">
      <PageHeading title="CV của tôi" />
      <Card>
        <CvPicker />
      </Card>
    </div>
  );
}
