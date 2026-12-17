"use client";

import { useState, type FormEvent } from "react";
import { Button, Field, FormActions, Modal, TextArea } from "@/components/ui";
import { profileApi, type OwnProfileDetails } from "@/services/profile-api";

export type ProfileSection = "about" | "experience" | "education" | "skills";

const titles: Record<ProfileSection, string> = {
  about: "Chỉnh sửa giới thiệu",
  experience: "Kinh nghiệm làm việc",
  education: "Học vấn",
  skills: "Kỹ năng",
};

export function ProfileSectionEditor({
  section,
  about,
  details,
  saveAbout,
  onSaved,
  onClose,
}: {
  section: ProfileSection;
  about: string;
  details: OwnProfileDetails;
  saveAbout: (about: string) => Promise<void>;
  onSaved: () => void;
  onClose: () => void;
}) {
  const [selectedId, setSelectedId] = useState("");
  const [confirmId, setConfirmId] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const job = details.experience.find((entry) => entry.id === selectedId);
  const school = details.education.find((entry) => entry.id === selectedId);
  const [current, setCurrent] = useState(false);
  const entries = section === "experience"
    ? details.experience.map((entry) => ({ id: entry.id, label: [entry.title, entry.company].filter(Boolean).join(" · ") }))
    : section === "education"
      ? details.education.map((entry) => ({ id: entry.id, label: [entry.school, entry.degree].filter(Boolean).join(" · ") }))
      : [];

  async function commit(update: () => Promise<unknown>) {
    setBusy(true);
    setError("");
    try {
      await update();
      onSaved();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Chưa lưu được. Vui lòng thử lại.");
    } finally {
      setBusy(false);
    }
  }

  function chooseEntry(id: string) {
    setSelectedId(id);
    setConfirmId("");
    setError("");
    setCurrent(details.experience.find((entry) => entry.id === id)?.current ?? false);
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const value = (key: string) => String(form.get(key) ?? "").trim();
    const optional = (key: string) => value(key) || null;
    if (section === "about") {
      void commit(() => saveAbout(value("about")));
    } else if (section === "experience") {
      const title = value("title");
      const startDate = optional("startDate");
      const endDate = current ? null : optional("endDate");
      if (!title) return setError("Vui lòng nhập chức danh.");
      if (startDate && endDate && endDate < startDate)
        return setError("Ngày kết thúc phải sau hoặc trùng ngày bắt đầu.");
      void commit(() => profileApi.saveExperience({
        id: job?.id, title, company: optional("company"), startDate, endDate, current,
        description: optional("description"),
      }));
    } else if (section === "education") {
      const name = value("school");
      const startYear = value("startYear") ? Number(value("startYear")) : null;
      const endYear = value("endYear") ? Number(value("endYear")) : null;
      if (!name) return setError("Vui lòng nhập tên trường.");
      if (startYear !== null && endYear !== null && endYear < startYear)
        return setError("Năm kết thúc phải sau hoặc trùng năm bắt đầu.");
      void commit(() => profileApi.saveEducation({
        id: school?.id, school: name, degree: optional("degree"), major: optional("major"),
        startYear, endYear, description: optional("description"),
      }));
    } else {
      const name = value("skill");
      if (!name) return setError("Vui lòng nhập tên kỹ năng.");
      void commit(() => profileApi.addSkill(name));
    }
  }

  const collection = section === "experience" ? "experiences" : section === "education" ? "education" : "skills";
  const remove = (id: string) => void commit(() => profileApi.removeEntry(collection, id));
  const close = () => { if (!busy) onClose(); };

  return (
    <Modal title={titles[section]} onClose={close}>
      <form className="stack" key={selectedId} onSubmit={submit}>
        <fieldset disabled={busy} className="stack" style={{ border: 0, padding: 0, margin: 0, minWidth: 0 }}>
          {entries.length > 0 && (
            <label className="field">
              <span>Mục cần chỉnh sửa</span>
              <select value={selectedId} onChange={(event) => chooseEntry(event.target.value)}>
                <option value="">Thêm mục mới</option>
                {entries.map((entry) => <option key={entry.id} value={entry.id}>{entry.label}</option>)}
              </select>
            </label>
          )}
          {section === "about" && <TextArea label="Giới thiệu" name="about" defaultValue={about} maxLength={2000} />}
          {section === "experience" && (
            <>
              <Field label="Chức danh" name="title" defaultValue={job?.title} maxLength={255} required />
              <Field label="Công ty" name="company" defaultValue={job?.company ?? ""} maxLength={255} />
              <div className="form-grid">
                <Field label="Ngày bắt đầu" name="startDate" type="date" defaultValue={job?.startDate ?? ""} />
                <Field label="Ngày kết thúc" name="endDate" type="date" defaultValue={job?.endDate ?? ""} disabled={current} />
              </div>
              <label className="row">
                <input type="checkbox" checked={current} onChange={(event) => setCurrent(event.target.checked)} />
                Tôi đang làm việc tại đây
              </label>
              <TextArea label="Mô tả công việc" name="description" defaultValue={job?.description ?? ""} maxLength={2000} />
            </>
          )}
          {section === "education" && (
            <>
              <Field label="Tên trường" name="school" defaultValue={school?.school} maxLength={255} required />
              <div className="form-grid">
                <Field label="Bằng cấp" name="degree" defaultValue={school?.degree ?? ""} maxLength={255} />
                <Field label="Ngành học" name="major" defaultValue={school?.major ?? ""} maxLength={255} />
                <Field label="Năm bắt đầu" name="startYear" type="number" min={1900} max={2200} defaultValue={school?.startYear ?? ""} />
                <Field label="Năm kết thúc" name="endYear" type="number" min={1900} max={2200} defaultValue={school?.endYear ?? ""} />
              </div>
              <TextArea label="Mô tả học vấn" name="description" defaultValue={school?.description ?? ""} maxLength={3000} />
            </>
          )}
          {section === "skills" && (
            <>
              {details.skills.map((skill) => (
                <div className="row row-between" key={skill.id}>
                  <span>{skill.name}</span>
                  <Button type="button" variant="secondary" onClick={() => setConfirmId(skill.id)}>Xóa {skill.name}</Button>
                </div>
              ))}
              <Field label="Tên kỹ năng mới" name="skill" maxLength={255} required />
            </>
          )}
        </fieldset>
        {error && <p role="alert">{error}</p>}
        {confirmId ? (
          <>
            <p role="status">Bạn muốn xóa mục này khỏi hồ sơ?</p>
            <FormActions>
              <Button type="button" variant="secondary" disabled={busy} onClick={() => setConfirmId("")}>Giữ lại</Button>
              <Button type="button" variant="danger" disabled={busy} onClick={() => remove(confirmId)}>Xác nhận xóa</Button>
            </FormActions>
          </>
        ) : (
          <FormActions>
            {selectedId && <Button type="button" variant="secondary" disabled={busy} onClick={() => setConfirmId(selectedId)}>Xóa mục</Button>}
            <Button type="button" variant="secondary" disabled={busy} onClick={close}>Hủy</Button>
            <Button type="submit" disabled={busy}>{busy ? "Đang lưu…" : section === "skills" ? "Thêm kỹ năng" : "Lưu thay đổi"}</Button>
          </FormActions>
        )}
      </form>
    </Modal>
  );
}
