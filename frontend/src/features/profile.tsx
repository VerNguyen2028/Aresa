"use client";
import { useEffect, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { FileText, Upload, Download, Trash2 } from "lucide-react";
import {
  Avatar,
  Button,
  ButtonLink,
  Card,
  Empty,
  Field,
  FormActions,
  Modal,
  PageHeading,
  Select,
  Tabs,
  TextArea,
  Toggle,
} from "@/components/ui";
import { useApp } from "@/components/provider";
import { service, validateFile } from "@/services/aresa-service";
import { CandidateProfile } from "./candidate-profile";
import { apiMode, envoyUrl, getCurrentAccountId } from "@/services/backend-api";
import { loadBackendProfile } from "@/services/backend-service";
import { mediaApi } from "@/services/media-api";
import { profileApi } from "@/services/profile-api";

export default function Profile({ mode }: { mode?: string }) {
  if (!apiMode) return <ProfileScreen mode={mode} />;
  if (mode === "preferences")
    return <Empty title="Mong muốn nghề nghiệp chưa được kết nối" />;
  return <BackendProfile mode={mode} />;
}

function BackendProfile({ mode }: { mode?: string }) {
  const { run, data } = useApp();
  const identity = data.session?.email;
  const [status, setStatus] = useState<"loading" | "ready" | "error">(
    "loading",
  );
  const [retry, setRetry] = useState(0);
  useEffect(() => {
    let active = true;
    setStatus("loading");
    void run(loadBackendProfile()).then((ok) => {
      if (active) setStatus(ok ? "ready" : "error");
    });
    return () => {
      active = false;
    };
  }, [identity, retry, run]);

  if (status === "loading") return <p role="status">Đang tải hồ sơ cá nhân…</p>;
  if (status === "error")
    return (
      <Empty
        title="Chưa tải được hồ sơ"
        description="Bạn có thể tải lại thông tin để tiếp tục."
        action={
          <Button onClick={() => setRetry((attempt) => attempt + 1)}>
            Thử lại
          </Button>
        }
      />
    );
  return <ProfileScreen mode={mode} />;
}

function ProfileScreen({ mode }: { mode?: string }) {
  const { data, run, busy, toast } = useApp();
  const router = useRouter();
  const [profile, setProfile] = useState({ ...data.profile });
  const [skills, setSkills] = useState(data.profile.skills.join(", "));
  const [uploadingAvatar, setUploadingAvatar] = useState(false);
  const [avatarRevision, setAvatarRevision] = useState(0);
  const accountId = getCurrentAccountId();
  const portraitUrl =
    apiMode && accountId
      ? `${envoyUrl(`/svc/pro/api/v1/candidate-directory/${encodeURIComponent(accountId)}/portrait`)}?v=${avatarRevision}`
      : undefined;
  const edit = (key: string, value: string | boolean) =>
    setProfile((p) => ({ ...p, [key]: value }));
  if (mode === "edit" || mode === "preferences")
    return (
      <div className="form-width">
        <PageHeading
          title={mode === "edit" ? "Chỉnh sửa hồ sơ" : "Mong muốn nghề nghiệp"}
          description="Giúp những cơ hội phù hợp tìm đến bạn."
          back={mode === "edit" ? "/profile" : "/jobs"}
        />
        <Card>
          <form
            onSubmit={async (e) => {
              e.preventDefault();
              if (
                await run(
                  service.saveProfile({
                    ...profile,
                    skills: skills
                      .split(",")
                      .map((s) => s.trim())
                      .filter(Boolean),
                  }),
                  "Đã lưu hồ sơ",
                )
              )
                router.push(mode === "edit" ? "/profile" : "/jobs");
            }}
            className="stack"
          >
            {mode === "edit" ? (
              <>
                <div className="row gap-sm wrap">
                  <Avatar name={profile.name} src={portraitUrl} size="lg" />
                  {apiMode ? (
                    <div className="stack-sm">
                      <label className="btn btn-secondary" style={{ width: "fit-content", cursor: "pointer" }}>
                        <Upload size={15} aria-hidden="true" />{" "}
                        {uploadingAvatar ? "Đang tải ảnh…" : "Tải ảnh đại diện mới"}
                        <input
                          type="file"
                          accept="image/jpeg,image/png,image/webp,image/gif"
                          hidden
                          disabled={busy || uploadingAvatar}
                          onChange={async (e) => {
                            const file = e.target.files?.[0];
                            e.target.value = "";
                            if (!file) return;
                            setUploadingAvatar(true);
                            try {
                              const uploaded = await mediaApi.upload(file, "PROFILE_PHOTO");
                              await profileApi.updateAvatar(uploaded.fileId);
                              setAvatarRevision((value) => value + 1);
                              toast("Đã cập nhật ảnh đại diện.");
                            } catch (err) {
                              toast(err instanceof Error ? err.message : "Không thể tải ảnh đại diện.", true);
                            } finally {
                              setUploadingAvatar(false);
                            }
                          }}
                        />
                      </label>
                      <span className="small muted">Hỗ trợ PNG, JPG, WEBP tối đa 8 MB</span>
                    </div>
                  ) : (
                    <p className="small muted">Ảnh đại diện của bạn</p>
                  )}
                </div>
                <div className="form-grid">
                  <Field
                    label="Họ và tên"
                    value={profile.name}
                    onChange={(e) => edit("name", e.target.value)}
                    required
                    maxLength={apiMode ? 100 : 80}
                  />
                  <Field
                    label="Chức danh"
                    value={profile.headline}
                    onChange={(e) => edit("headline", e.target.value)}
                    required={!apiMode}
                    maxLength={apiMode ? 220 : 120}
                  />
                  <Field
                    label="Địa điểm"
                    value={profile.location}
                    onChange={(e) => edit("location", e.target.value)}
                    maxLength={apiMode ? 255 : undefined}
                  />
                  {!apiMode && (
                    <Field
                      label="Công ty hiện tại"
                      value={profile.company}
                      onChange={(e) => edit("company", e.target.value)}
                    />
                  )}
                </div>
                {!apiMode && (
                  <>
                    <TextArea
                      label="Giới thiệu"
                      value={profile.about}
                      onChange={(e) => edit("about", e.target.value)}
                      maxLength={2000}
                    />
                    <TextArea
                      label="Kinh nghiệm làm việc"
                      value={profile.experience}
                      onChange={(e) => edit("experience", e.target.value)}
                      maxLength={3000}
                    />
                    <Field
                      label="Học vấn"
                      value={profile.school}
                      onChange={(e) => edit("school", e.target.value)}
                    />
                    <Field
                      label="Chứng chỉ"
                      value={profile.certificate}
                      onChange={(e) => edit("certificate", e.target.value)}
                    />
                    <Field
                      label="Kỹ năng"
                      value={skills}
                      onChange={(e) => setSkills(e.target.value)}
                      hint="Phân cách các kỹ năng bằng dấu phẩy."
                    />
                  </>
                )}
              </>
            ) : (
              <>
                <Toggle
                  label="Sẵn sàng cho cơ hội mới"
                  description="Cho phép nhà tuyển dụng biết bạn đang tìm việc."
                  checked={profile.openToWork}
                  onChange={(v) => edit("openToWork", v)}
                />
                <Field
                  label="Vị trí mong muốn"
                  required
                  value={profile.desiredRole}
                  onChange={(e) => edit("desiredRole", e.target.value)}
                />
                <div className="form-grid">
                  <Field
                    label="Mức lương mong muốn"
                    value={profile.salary}
                    onChange={(e) => edit("salary", e.target.value)}
                  />
                  <Select
                    label="Hình thức làm việc"
                    options={["Hybrid", "Remote", "Onsite"]}
                    value={profile.workMode}
                    onChange={(e) => edit("workMode", e.target.value)}
                  />
                </div>
                <Select
                  label="Ai có thể thấy trạng thái tìm việc?"
                  options={[
                    "Nhà tuyển dụng",
                    "Tất cả mọi người",
                    "Chỉ mình tôi",
                  ]}
                  value={profile.visibility}
                  onChange={(e) => edit("visibility", e.target.value)}
                />
              </>
            )}
            <FormActions>
              <ButtonLink variant="secondary" href="/profile">
                Hủy
              </ButtonLink>
              <Button type="submit" disabled={busy}>
                Lưu thay đổi
              </Button>
            </FormActions>
          </form>
        </Card>
      </div>
    );
  return <CandidateProfile />;
}
export function Settings() {
  const { data, run } = useApp();
  const params = useSearchParams();
  const [tab, setTab] = useState(params.get("tab") ?? "Tài khoản");
  const set = (k: string, v: string | boolean) =>
    run(
      service.update((d) => {
        d.settings[k] = v;
      }),
      "Đã lưu cài đặt",
    );
  return (
    <div className="form-width">
      <PageHeading
        title="Cài đặt"
        description="Quản lý tài khoản theo cách phù hợp với bạn."
      />
      <Tabs
        items={["Tài khoản", "Thông báo", "Quyền riêng tư"]}
        value={tab}
        onChange={setTab}
      />
      <Card>
        {tab === "Tài khoản" ? (
          <div className="stack">
            <div>
              <h3>Thông tin đăng nhập</h3>
              <p className="muted small space-top">{data.session?.email}</p>
            </div>
            <ButtonLink variant="secondary" href="/reset-password">
              Xem luồng đổi mật khẩu
            </ButtonLink>
          </div>
        ) : tab === "Thông báo" ? (
          <>
            {[
              {
                k: "email",
                l: "Thông báo qua email",
                d: "Lưu tùy chọn nhận email khi kết nối backend.",
              },
              {
                k: "jobs",
                l: "Cơ hội việc làm",
                d: "Việc làm mới và tiến trình ứng tuyển.",
              },
              {
                k: "messages",
                l: "Tin nhắn",
                d: "Khi có cuộc trò chuyện mới.",
              },
              {
                k: "network",
                l: "Kết nối",
                d: "Lời mời và cập nhật từ mạng lưới.",
              },
            ].map((x) => (
              <Toggle
                key={x.k}
                label={x.l}
                description={x.d}
                checked={!!data.settings[x.k]}
                onChange={(v) => set(x.k, v)}
              />
            ))}
          </>
        ) : (
          <div className="stack">
            <Select
              label="Ai có thể xem hồ sơ?"
              options={["Công khai", "Kết nối", "Chỉ mình tôi"]}
              value={String(data.settings.visibility)}
              onChange={(e) => set("visibility", e.target.value)}
            />
            <Toggle
              label="Hiển thị đã đọc tin nhắn"
              checked={!!data.settings.readReceipts}
              onChange={(v) => set("readReceipts", v)}
            />
            <Toggle
              label="Chia sẻ cập nhật hồ sơ"
              description="Thông báo cho mạng lưới khi bạn thay đổi thông tin nghề nghiệp."
              checked={!!data.settings.profileUpdates}
              onChange={(v) => set("profileUpdates", v)}
            />
            <Select
              label="Ngôn ngữ"
              options={["Tiếng Việt"]}
              value="Tiếng Việt"
            />
            <p className="small muted">
              Các tùy chọn được lưu để tích hợp dịch vụ backend sau.
            </p>
          </div>
        )}
      </Card>
    </div>
  );
}
export function CV({ mode }: { mode?: string }) {
  const { data, run, toast } = useApp();
  const [text, setText] = useState(data.drafts.cv);
  const [remove, setRemove] = useState(false);
  const cv = data.profile.cv;
  const paper = (
    <div className="paper">
      <h2>{data.profile.name}</h2>
      <p className="blue">{data.profile.headline}</p>
      <p className="muted small">
        {data.profile.location} · {data.session?.email}
      </p>
      <h3>Giới thiệu</h3>
      <p>{text}</p>
      <h3>Kinh nghiệm</h3>
      <p>{data.profile.experience}</p>
      <h3>Học vấn</h3>
      <p>{data.profile.school}</p>
      <h3>Kỹ năng</h3>
      <p>{data.profile.skills.join(" · ")}</p>
      <h3>Chứng chỉ</h3>
      <p>{data.profile.certificate}</p>
    </div>
  );
  if (mode === "editor")
    return (
      <>
        <PageHeading
          title="Biên tập CV"
          description="Một CV gọn gàng, thể hiện đúng thế mạnh của bạn."
          back="/cv"
          action={
            <Button variant="secondary" onClick={() => window.print()}>
              <Download size={15} />
              In / Lưu PDF
            </Button>
          }
        />
        <div className="two-columns">
          <Card className="cv-editor-panel">
            <div className="stack">
              <h2>Nội dung CV</h2>
              <p className="small muted">
                CV này được tạo từ hồ sơ Aresa, không chỉnh sửa trực tiếp tệp CV
                đã tải lên.
              </p>
              <TextArea
                label="Tóm tắt chuyên môn"
                rows={9}
                value={text}
                onChange={(e) => setText(e.target.value)}
              />
              <Button
                onClick={() =>
                  run(
                    service.update((d) => {
                      d.drafts.cv = text;
                    }),
                    "Đã lưu nội dung CV",
                  )
                }
              >
                Lưu nội dung
              </Button>
              <ButtonLink href="/profile/edit" variant="secondary">
                Sửa kinh nghiệm và kỹ năng
              </ButtonLink>
            </div>
          </Card>
          {paper}
        </div>
      </>
    );
  return (
    <div className="form-width">
      <PageHeading
        title="CV của tôi"
        description="Chuẩn bị một hồ sơ rõ ràng cho cơ hội tiếp theo."
        action={
          <ButtonLink href="/cv/editor" variant="secondary">
            Tạo CV từ hồ sơ
          </ButtonLink>
        }
      />
      <Card>
        <div className="stack">
          <label className="upload-box">
            <Upload size={28} />
            <strong>Chọn CV từ thiết bị</strong>
            <small>PDF, DOCX · dung lượng tối đa 5 MB</small>
            <span className="upload-trigger">Chọn tệp</span>
            <input
              aria-label="Tải CV"
              type="file"
              accept=".pdf,.docx"
              onChange={(e) => {
                const f = e.target.files?.[0];
                if (!f) return;
                try {
                  validateFile(f);
                  run(
                    service.saveProfile({
                      cv: {
                        name: f.name,
                        size: f.size,
                        updated: new Date().toLocaleDateString("vi-VN"),
                      },
                    }),
                    "Đã lưu thông tin CV",
                  );
                } catch (error) {
                  toast((error as Error).message, true);
                  e.target.value = "";
                }
              }}
            />
          </label>
          <p className="small muted">
            Thông tin CV được lưu trên trình duyệt này. Chưa kết nối dịch vụ lưu
            tệp trên máy chủ.
          </p>
          {cv ? (
            <>
              <div className="file-row">
                <FileText size={29} />
                <div className="grow">
                  <strong className="small">{cv.name}</strong>
                  <p className="small muted">
                    {Math.round(cv.size / 1024)} KB · Cập nhật {cv.updated}
                  </p>
                </div>
                <Button
                  variant="ghost"
                  aria-label="Xóa CV"
                  onClick={() => setRemove(true)}
                >
                  <Trash2 size={16} />
                </Button>
              </div>
              <div className="row wrap">
                <ButtonLink href="/career-preferences" variant="secondary">
                  Mong muốn nghề nghiệp
                </ButtonLink>
              </div>
            </>
          ) : (
            <Empty
              title="Bạn chưa có CV"
              description="Chọn tệp hoặc tạo CV từ hồ sơ Aresa để bắt đầu."
            />
          )}
        </div>
      </Card>
      {remove && (
        <Modal title="Xóa CV khỏi hồ sơ?" onClose={() => setRemove(false)}>
          <p className="muted">
            Thông tin CV trong các hồ sơ đã ứng tuyển vẫn được giữ lại.
          </p>
          <FormActions>
            <Button variant="secondary" onClick={() => setRemove(false)}>
              Hủy
            </Button>
            <Button
              variant="danger"
              onClick={async () => {
                if (await run(service.saveProfile({ cv: null }), "Đã xóa CV"))
                  setRemove(false);
              }}
            >
              Xóa CV
            </Button>
          </FormActions>
        </Modal>
      )}
    </div>
  );
}
