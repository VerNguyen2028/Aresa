"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { Download, FileText, Plus, Search, Trash2 } from "lucide-react";
import { Button, ButtonLink, Modal } from "@/components/ui";
import { CvUpload } from "./cv-upload";
import { CvBuilder } from "./cv-builder";
import "./cv-library.css";
import { cvApi, type SavedCv } from "@/services/cv-api";
import type { RecApplication } from "@/services/rec-api";

const formatSize = (size: number) =>
  `${new Intl.NumberFormat("vi-VN", { maximumFractionDigits: 1 }).format(size / 1000)} KB`;
const errorText = (error: unknown) =>
  error instanceof Error
    ? error.message
    : "Không thể xử lý tệp CV. Vui lòng thử lại.";

export function CvPicker({
  position,
  selected,
  onSelect,
  onUploading,
  disabled,
}: {
  position?: string;
  selected?: SavedCv | null;
  onSelect?: (file: SavedCv | null) => void;
  onUploading?: (busy: boolean) => void;
  disabled?: boolean;
}) {
  const [files, setFiles] = useState<SavedCv[]>([]);
  const [search, setSearch] = useState("");
  const [revision, setRevision] = useState(0);
  const [listError, setListError] = useState("");
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    setListError("");
    setLoading(true);
    cvApi
      .list(controller.signal)
      .then((result) => {
        if (!controller.signal.aborted) setFiles(result);
      })
      .catch((cause) => {
        if (!controller.signal.aborted) setListError(errorText(cause));
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [revision]);

  const [pendingDelete, setPendingDelete] = useState<SavedCv | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [notice, setNotice] = useState("");
  const [deleteError, setDeleteError] = useState("");
  const locked = disabled || loading || uploading || deleting;

  async function removeCv() {
    if (!pendingDelete || deleting) return;
    setDeleting(true);
    setDeleteError("");
    try {
      await cvApi.remove(pendingDelete.cvFileId);
      setFiles((current) =>
        current.filter((file) => file.cvFileId !== pendingDelete.cvFileId),
      );
      setNotice("Đã xóa " + pendingDelete.cvFileName + " khỏi thư viện.");
      setPendingDelete(null);
    } catch (cause) {
      setDeleteError(errorText(cause));
    } finally {
      setDeleting(false);
    }
  }
  const matches = (file: SavedCv) =>
    !!position &&
    file.cvFileName.toLowerCase().startsWith(
      "cv - " +
        position
          .trim()
          .toLowerCase()
          .replace(/[\\/:*?"<>|]/g, "-") +
        " - ",
    );
  const visible = files.filter((file) =>
    file.cvFileName.toLowerCase().includes(search.trim().toLowerCase()),
  );
  const date = (file: SavedCv) =>
    new Date(file.createdAt).toLocaleString("vi-VN", {
      dateStyle: "short",
      timeStyle: "short",
    });
  return (
    <section
      className={onSelect ? "cv-library cv-picker" : "cv-library cv-sheet"}
    >
      {onSelect && (
        <>
          <h2>CV ứng tuyển</h2>
          <label className="field">
            <span>Chọn CV đã lưu</span>
            <select
              aria-label="Chọn CV đã lưu"
              value={selected?.cvFileId ?? ""}
              disabled={locked}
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
              {visible
                .sort((a, b) => Number(matches(b)) - Number(matches(a)))
                .map((file) => (
                  <option key={file.cvFileId} value={file.cvFileId}>
                    {matches(file) ? "Đúng vị trí · " : ""}
                    {file.cvFileName} · {date(file)}
                  </option>
                ))}
            </select>
          </label>
          {selected && (
            <div className="cv-selection">
              <strong>{selected.cvFileName}</strong>
              <a
                className="cv-download"
                href={cvApi.personalDownload(selected.cvFileId)}
              >
                <Download size={16} /> Tải bản đã chọn
              </a>
            </div>
          )}
        </>
      )}
      <CvUpload
        disabled={locked}
        uploading={uploading}
        onUploading={(value) => {
          if (value) setNotice("");
          setUploading(value);
          onUploading?.(value);
        }}
        onUploaded={(result) => {
          setFiles((current) => [result, ...current]);
          setSearch("");
          setNotice("Đã lưu " + result.cvFileName + " vào CV của tôi.");
          onSelect?.(result);
        }}
      />
      {notice && <p role="status">{notice}</p>}
      {loading && <p role="status">Đang tải danh sách CV…</p>}
      {listError && (
        <p role="alert">
          {listError}{" "}
          <Button
            type="button"
            variant="ghost"
            disabled={locked}
            onClick={() => setRevision((v) => v + 1)}
          >
            Thử lại
          </Button>
        </p>
      )}
      {pendingDelete && (
        <Modal
          title="Xóa CV khỏi thư viện?"
          onClose={() => !deleting && setPendingDelete(null)}
        >
          <div className="cv-confirm">
            <strong>{pendingDelete.cvFileName}</strong>
            <p>
              Bạn sẽ không thể chọn CV này cho lần ứng tuyển tiếp theo. Các đơn
              đã gửi vẫn giữ bản CV đính kèm.
            </p>
            {deleteError && <p role="alert">{deleteError}</p>}
            <div className="cv-row-actions">
              <Button
                type="button"
                variant="ghost"
                disabled={deleting}
                onClick={() => setPendingDelete(null)}
              >
                Hủy
              </Button>
              <Button
                type="button"
                variant="danger"
                disabled={deleting}
                onClick={removeCv}
              >
                {deleting ? "Đang xóa…" : "Xóa CV"}
              </Button>
            </div>
          </div>
        </Modal>
      )}
      {!onSelect && !loading && (
        <>
          <div className="cv-heading">
            <h2>CV đã lưu {!listError && <span>({files.length})</span>}</h2>
            {files.length > 0 && (
              <label className="cv-search">
                <Search size={17} />
                <input
                  aria-label="Tìm CV"
                  type="search"
                  placeholder="Tìm theo vị trí hoặc tên tệp"
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                />
              </label>
            )}
          </div>
          {visible.length ? (
            <ul className="cv-list">
              {visible.map((file) => (
                <li key={file.cvFileId}>
                  <FileText size={26} aria-hidden="true" />
                  <div>
                    <strong>{file.cvFileName}</strong>
                    <small>
                      {file.cvFileName.split(".").pop()?.toUpperCase()} ·{" "}
                      {formatSize(file.cvSizeBytes)} · {date(file)}
                    </small>
                  </div>
                  <div className="cv-row-actions">
                    <a
                      className="cv-download"
                      href={cvApi.personalDownload(file.cvFileId)}
                      aria-label={"Tải xuống " + file.cvFileName}
                    >
                      <Download size={16} /> Tải xuống
                    </a>
                    <button
                      type="button"
                      className="cv-remove"
                      disabled={locked}
                      aria-label={"Xóa " + file.cvFileName}
                      onClick={() => {
                        setDeleteError("");
                        setPendingDelete(file);
                      }}
                    >
                      <Trash2 size={16} aria-hidden="true" /> Xóa
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          ) : (
            !listError && (
              <div className="cv-empty">
                <FileText size={34} aria-hidden="true" />
                <strong>
                  {files.length
                    ? "Không tìm thấy CV phù hợp"
                    : "Bạn chưa có CV nào"}
                </strong>
                <p>
                  {files.length
                    ? "Thử một tên tệp hoặc vị trí khác."
                    : "Tạo CV đầu tiên trên Aresa hoặc tải tệp có sẵn từ máy."}
                </p>
              </div>
            )
          )}
        </>
      )}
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
      <a href={cvApi.applicationDownload(application.id)}>
        Tải CV {application.cvFileName ?? ""}
      </a>
    </p>
  ) : (
    <p>CV chưa được đính kèm.</p>
  );
}

export function ApiCv({ mode }: { mode?: string }) {
  const router = useRouter();
  if (mode === "editor")
    return (
      <CvBuilder
        onCancel={() => router.replace("/cv")}
        onSave={async (file) => {
          await cvApi.upload(file);
          router.replace("/cv");
        }}
      />
    );
  return (
    <div className="cv-home">
      <header className="cv-heading">
        <div>
          <h1>CV của tôi</h1>
          <p>Chuẩn bị CV cho từng vị trí và chọn bản phù hợp khi ứng tuyển.</p>
        </div>
        <ButtonLink href="/cv/editor">
          <Plus size={18} /> Tạo CV mới
        </ButtonLink>
      </header>
      <CvPicker />
    </div>
  );
}
