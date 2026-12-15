"use client";

import { useState, type FormEvent } from "react";
import { ArrowLeft, Check } from "lucide-react";
import { useApp } from "@/components/provider";
import { Button } from "@/components/ui";
import { CvUpload } from "./cv-upload";

const sections = [
  ["summary", "Giới thiệu", "Thế mạnh và mục tiêu nghề nghiệp"],
  [
    "experience",
    "Kinh nghiệm và dự án",
    "Vai trò, thời gian và kết quả bạn đạt được",
  ],
  ["skills", "Kỹ năng", "Các kỹ năng phù hợp với vị trí"],
  ["education", "Học vấn và chứng chỉ", "Trường, chuyên ngành, năm tốt nghiệp"],
] as const;

type Draft = Record<
  "name" | "position" | "email" | "phone" | (typeof sections)[number][0],
  string
>;

async function buildCv(data: Draft) {
  const { Document, Packer, Paragraph, TextRun } = await import("docx");
  function line(
    text: string,
    size = 22,
    color = "334155",
    bold = false,
    before = 0,
  ) {
    return new Paragraph({
      spacing: { before, after: 80, line: 305 },
      keepNext: bold,
      children: [new TextRun({ text, font: "Arial", size, color, bold })],
    });
  }
  const document = new Document({
    creator: data.name,
    title: data.position,
    sections: [
      {
        properties: {
          page: {
            margin: { top: 1050, bottom: 1050, left: 1150, right: 1150 },
          },
        },
        children: [
          line(data.name, 44, "112540", true),
          line(data.position, 28, "075CB1", true),
          line([data.email, data.phone].filter(Boolean).join("   |   "), 20),
          ...sections.flatMap(([key, label]) =>
            data[key]
              ? [
                  line(label.toUpperCase(), 22, "075CB1", true, 280),
                  ...data[key].split("\n").map((text) => line(text)),
                ]
              : [],
          ),
        ],
      },
    ],
  });
  const name = [data.position, data.name]
    .map((value) => value.replace(/[\\/:*?"<>|]/g, "-"))
    .join(" - ");
  return new File([await Packer.toBlob(document)], "CV - " + name + ".docx", {
    type: "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
  });
}

export function CvBuilder({
  onSave,
  onCancel,
}: {
  onSave: (file: File) => Promise<void>;
  onCancel: () => void;
}) {
  const { data } = useApp();
  const [draft, setDraft] = useState<Draft>({
    name: data.session?.name ?? "",
    email: data.session?.email ?? "",
    position: "",
    phone: "",
    summary: "",
    experience: "",
    skills: "",
    education: "",
  });
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [uploading, setUploading] = useState(false);
  function bind(key: keyof Draft) {
    return {
      value: draft[key],
      onChange: (
        e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>,
      ) => {
        setError("");
        setDraft({ ...draft, [key]: e.target.value });
      },
    };
  }
  async function save(e: FormEvent) {
    e.preventDefault();
    if (busy || uploading) return;
    const clean = { ...draft };
    for (const key of Object.keys(clean) as (keyof Draft)[])
      clean[key] = clean[key].trim();
    if (
      !clean.position ||
      !clean.name ||
      !clean.email ||
      !sections.some(([key]) => clean[key])
    ) {
      setError("Điền vị trí, họ tên, email và ít nhất một mục nội dung CV.");
      return;
    }
    if (
      clean.phone &&
      (!/^\+?[\d ().-]+$/.test(clean.phone) ||
        clean.phone.replace(/\D/g, "").length < 7)
    ) {
      setError("Kiểm tra lại số điện thoại liên hệ.");
      return;
    }
    setBusy(true);
    setError("");
    try {
      await onSave(await buildCv(clean));
    } catch (cause) {
      setError(
        cause instanceof Error
          ? cause.message
          : "Không thể tạo CV. Vui lòng thử lại.",
      );
      setBusy(false);
    }
  }
  return (
    <div className="cv-builder">
      <header className="cv-heading">
        <h1>Tạo CV mới</h1>
        <Button
          type="button"
          variant="ghost"
          onClick={onCancel}
          disabled={busy || uploading}
        >
          <ArrowLeft size={16} /> CV của tôi
        </Button>
      </header>
      <CvUpload
        disabled={busy || uploading}
        uploading={uploading}
        onUploading={setUploading}
      />
      <div className="cv-divider">Hoặc soạn CV trên Aresa</div>
      <div className="cv-columns">
        <form onSubmit={save} className="cv-sheet">
          <fieldset disabled={busy || uploading}>
            <label>
              Vị trí ứng tuyển
              <input
                required
                maxLength={90}
                placeholder="Ví dụ: Data Scientist"
                {...bind("position")}
              />
            </label>
            <label>
              Họ và tên
              <input
                required
                autoComplete="name"
                maxLength={100}
                {...bind("name")}
              />
            </label>
            <label>
              Email
              <input
                required
                type="email"
                autoComplete="email"
                maxLength={254}
                {...bind("email")}
              />
            </label>
            <label>
              Số điện thoại
              <input
                type="tel"
                autoComplete="tel"
                maxLength={24}
                {...bind("phone")}
              />
            </label>
            {sections.map(([key, label, hint]) => (
              <label key={key}>
                {label}
                <textarea
                  rows={key === "experience" ? 5 : 2}
                  placeholder={hint}
                  maxLength={4000}
                  {...bind(key)}
                />
              </label>
            ))}
            {error && <p role="alert">{error}</p>}
            <Button type="submit">
              <Check size={17} />
              {busy ? "Đang lưu…" : "Lưu CV"}
            </Button>
          </fieldset>
        </form>
        <aside className="cv-preview" aria-label="Xem trước CV">
          <div className="cv-heading">
            <strong>Xem trước nội dung</strong>
            <span>DOCX</span>
          </div>
          <article className="cv-paper">
            <h2>{draft.name || "Họ và tên"}</h2>
            <strong>{draft.position || "Vị trí ứng tuyển"}</strong>
            <p>{[draft.email, draft.phone].filter(Boolean).join("   |   ")}</p>
            {sections.map(
              ([key, label]) =>
                draft[key].trim() && (
                  <section key={key}>
                    <h3>{label}</h3>
                    <p>{draft[key]}</p>
                  </section>
                ),
            )}
          </article>
        </aside>
      </div>
    </div>
  );
}
