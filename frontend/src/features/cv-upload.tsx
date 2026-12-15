"use client";

import { useState, type ChangeEvent } from "react";
import { FileUp } from "lucide-react";
import { cvApi, MAX_CV_BYTES, type SavedCv } from "@/services/cv-api";

export function CvUpload({
  disabled,
  uploading,
  onUploading,
  onUploaded,
}: {
  disabled: boolean;
  uploading: boolean;
  onUploading: (busy: boolean) => void;
  onUploaded?: (file: SavedCv) => void;
}) {
  const [saved, setSaved] = useState<SavedCv | null>(null);
  const [error, setError] = useState("");

  async function upload(event: ChangeEvent<HTMLInputElement>) {
    const file = event.currentTarget.files?.[0];
    event.currentTarget.value = "";
    if (!file || disabled) return;
    setError("");
    setSaved(null);
    if (
      !/\.(pdf|docx)$/i.test(file.name) ||
      !file.size ||
      file.size > MAX_CV_BYTES
    ) {
      setError("Chọn tệp PDF hoặc DOCX có dung lượng tối đa 5 MB.");
      return;
    }
    onUploading(true);
    try {
      const result = await cvApi.upload(file);
      if (!onUploaded) setSaved(result);
      onUploaded?.(result);
    } catch (cause) {
      setError(
        cause instanceof Error
          ? cause.message
          : "Không thể tải CV lên. Vui lòng thử lại.",
      );
    } finally {
      onUploading(false);
    }
  }

  return (
    <div className="cv-upload-panel">
      <label className="cv-upload">
        <FileUp size={23} aria-hidden="true" />
        <span>
          <strong>Tải CV từ máy</strong>
          <small>PDF hoặc DOCX, tối đa 5 MB</small>
        </span>
        <span className="cv-choose">Chọn tệp</span>
        <input
          aria-label="Tải CV từ máy"
          type="file"
          accept=".pdf,.docx"
          disabled={disabled}
          onChange={upload}
        />
      </label>
      {uploading && <p role="status">Đang tải CV lên…</p>}
      {saved && <p role="status">Đã lưu {saved.cvFileName} vào CV của tôi.</p>}
      {error && <p role="alert">{error}</p>}
    </div>
  );
}
