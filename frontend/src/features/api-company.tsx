"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { useSearchParams } from "next/navigation";
import { ArrowRight } from "lucide-react";
import { AdminIdentity, AdminStatus } from "@/components/admin-display";
import { useApp } from "@/components/provider";
import { demoCompanyCover, companyLogoUrl } from "@/lib/company-logo";
import { envoyUrl } from "@/services/backend-api";
import { mediaApi } from "@/services/media-api";
import {
  Avatar,
  Badge,
  Button,
  ButtonLink,
  Card,
  Empty,
  Field,
  FormActions,
  Modal,
  PageHeading,
  TextArea,
} from "@/components/ui";
import {
  orgApi,
  isOrgId,
  type ManagedOrgCompany,
  type OrgCompany,
  type OrgProfile,
  type OrgVerification,
} from "@/services/org-api";
import type { CompanyVerificationInfo } from "@/types";
import {
  emptyVerificationInfo,
  getVerificationInfoError,
  normalizeVerificationInfo,
} from "@/lib/verification-info";
import {
  VerificationInfoDetails,
  VerificationInfoFields,
} from "./verification-info";

const companyStatuses = {
  UNVERIFIED: "Chưa xác minh",
  PENDING: "Đang chờ xét duyệt",
  VERIFIED: "Đã xác minh",
  REJECTED: "Cần bổ sung",
  DEACTIVATED: "Đã ngừng hoạt động",
};
const verificationStatuses = {
  PENDING: "Đang chờ xét duyệt",
  APPROVED: "Đã được duyệt",
  REJECTED: "Cần bổ sung",
};
const errorText = (error: unknown) =>
  error instanceof Error
    ? error.message
    : "Chưa thể tải dữ liệu. Vui lòng thử lại.";
const displayDate = (value: string | null) =>
  value ? new Date(value).toLocaleString("vi-VN") : "—";

function useOrgResource<T>(load: (signal: AbortSignal) => Promise<T>) {
  const [value, setValue] = useState<T>();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [revision, setRevision] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError("");
    load(controller.signal)
      .then((result) => {
        if (!controller.signal.aborted) setValue(result);
      })
      .catch((reason: unknown) => {
        if (!controller.signal.aborted) setError(errorText(reason));
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [load, revision]);
  return {
    value,
    loading,
    error,
    reload: () => setRevision((current) => current + 1),
  };
}

function ResourceStatus({
  loading,
  error,
  reload,
}: {
  loading: boolean;
  error: string;
  reload: () => void;
}) {
  if (loading) return <p role="status">Đang tải thông tin doanh nghiệp…</p>;
  return error ? (
    <div className="stack-sm">
      <p role="alert">{error}</p>
      <Button variant="secondary" onClick={reload}>
        Thử lại
      </Button>
    </div>
  ) : null;
}

function Pager({
  page,
  totalPages,
  total,
  onPage,
}: {
  page: number;
  totalPages: number;
  total: number;
  onPage: (page: number) => void;
}) {
  if (totalPages <= 1) return <p className="muted small">{total} kết quả</p>;
  return (
    <div className="between wrap">
      <p className="muted small">
        {total} kết quả
        {totalPages > 0 ? ` · Trang ${page + 1}/${totalPages}` : ""}
      </p>
      <div className="row">
        <Button
          variant="secondary"
          disabled={page === 0}
          onClick={() => onPage(page - 1)}
        >
          Trang trước
        </Button>
        <Button
          variant="secondary"
          disabled={page + 1 >= totalPages}
          onClick={() => onPage(page + 1)}
        >
          Trang sau
        </Button>
      </div>
    </div>
  );
}

export function useManagedCompany() {
  const params = useSearchParams();
  const requested = params.get("companyId") ?? params.get("id") ?? "";
  const [page, setPage] = useState(0);
  const [chosen, setChosen] = useState(requested);
  const load = useCallback(
    async (signal: AbortSignal) => {
      const list = await orgApi.managed(page, signal);
      const id = chosen || list.items[0]?.company.companyId;
      const company = id ? await orgApi.manage(id, signal) : null;
      return { list, company };
    },
    [page, chosen],
  );
  const resource = useOrgResource(load);
  return { ...resource, page, setPage, choose: setChosen };
}

export function ManagedPicker({
  state,
}: {
  state: ReturnType<typeof useManagedCompany>;
}) {
  const { value, page, setPage, choose } = state;
  if (!value?.list.items.length) return null;
  return (
    <div className="stack-sm">
      <label className="field">
        <span>Doanh nghiệp đang quản lý</span>
        <select
          value={value.company?.company.companyId ?? ""}
          onChange={(event) => choose(event.target.value)}
        >
          {value.company &&
            !value.list.items.some(
              (item) =>
                item.company.companyId === value.company?.company.companyId,
            ) && (
              <option value={value.company.company.companyId}>
                {value.company.company.name}
              </option>
            )}
          {value.list.items.map((item) => (
            <option key={item.company.companyId} value={item.company.companyId}>
              {item.company.name}
            </option>
          ))}
        </select>
      </label>
      {value.list.totalPages > 1 && (
        <Pager
          page={page}
          totalPages={value.list.totalPages}
          total={value.list.total}
          onPage={(next) => {
            choose("");
            setPage(next);
          }}
        />
      )}
    </div>
  );
}

function Unavailable({ title }: { title: string }) {
  return (
    <>
      <PageHeading title={title} />
      <Card>
        <Empty
          title="Tính năng chưa được kết nối"
          description="Chức năng này chưa có dịch vụ xử lý. Thông tin sẽ không được lưu dưới dạng thao tác thành công."
        />
      </Card>
    </>
  );
}

function CompanyPublic() {
  const params = useSearchParams();
  const id = params.get("companyId") ?? params.get("id");
  const [page, setPage] = useState(0);
  const load = useCallback(
    async (signal: AbortSignal) =>
      id
        ? { company: await orgApi.get(id, signal), list: null }
        : { company: null, list: await orgApi.list(page, signal) },
    [id, page],
  );
  const state = useOrgResource(load);
  const company = state.value?.company;
  return (
    <div className="stack">
      <PageHeading
        title={company?.name ?? "Khám phá doanh nghiệp"}
        description="Thông tin từ các trang doanh nghiệp đã được xác minh."
      />
      <ResourceStatus {...state} />
      {!state.loading &&
        !state.error &&
        (company ? (
          <CompanySummary company={company} />
        ) : (
          <>
            <Card>
              {state.value?.list?.items.length ? (
                <div className="stack">
                  {state.value.list.items.map((item) => (
                    <div key={item.companyId} className="between wrap">
                      <div className="row">
                        <Avatar name={item.name} src={companyLogoUrl(item.logoFileId)} square />
                        <div>
                          <h2>{item.name}</h2>
                          <p className="muted">
                            {[item.industry, item.location]
                              .filter(Boolean)
                              .join(" · ")}
                          </p>
                        </div>
                      </div>
                      <ButtonLink
                        href={`/companies/lumi?companyId=${encodeURIComponent(item.companyId)}`}
                        variant="secondary"
                      >
                        Xem doanh nghiệp
                      </ButtonLink>
                    </div>
                  ))}
                </div>
              ) : (
                <Empty
                  title="Chưa có doanh nghiệp được xác minh"
                  description="Các doanh nghiệp đã được duyệt sẽ xuất hiện tại đây."
                />
              )}
            </Card>
            {state.value?.list && (
              <Pager
                page={page}
                totalPages={state.value.list.totalPages}
                total={state.value.list.total}
                onPage={setPage}
              />
            )}
          </>
        ))}
    </div>
  );
}

function CompanySummary({ company }: { company: OrgCompany }) {
  const cover = demoCompanyCover(company.coverFileId);
  return (
    <Card>
      <div className="stack">
        {cover && (
          <img
            className="company-profile-cover"
            src={cover}
            alt={"Ảnh bìa " + company.name}
            width={1400}
            height={400}
          />
        )}
        <div className="row">
          <Avatar name={company.name} src={companyLogoUrl(company.logoFileId)} square size="lg" />
          <div>
            <h2>{company.name}</h2>
            <Badge tone={company.verified ? "green" : "amber"}>
              {companyStatuses[company.status]}
            </Badge>
          </div>
        </div>
        <p className="pre-line">
          {company.description || "Chưa có giới thiệu."}
        </p>
        <dl className="info-list">
          <div>
            <dt>Lĩnh vực</dt>
            <dd>{company.industry || "—"}</dd>
          </div>
          <div>
            <dt>Địa chỉ</dt>
            <dd>{company.location || "—"}</dd>
          </div>
          <div>
            <dt>Website</dt>
            <dd>
              {company.website && /^https?:\/\//i.test(company.website) ? (
                <a
                  href={company.website}
                  target="_blank"
                  rel="noopener noreferrer"
                >
                  {company.website}
                </a>
              ) : (
                "—"
              )}
            </dd>
          </div>
        </dl>
      </div>
    </Card>
  );
}

function profileOf(record?: ManagedOrgCompany): OrgProfile {
  const company = record?.company;
  return {
    slug: company?.slug ?? "",
    name: company?.name ?? "",
    description: company?.description ?? null,
    industry: company?.industry ?? null,
    location: company?.location ?? null,
    logoFileId: company?.logoFileId ?? null,
    coverFileId: company?.coverFileId ?? null,
    contactEmail: record?.contactEmail ?? null,
    contactPhone: record?.contactPhone ?? null,
    website: company?.website ?? null,
    followEnabled: company?.followEnabled ?? true,
    messagingEnabled: company?.messagingEnabled ?? true,
  };
}

const signupCookie = "aresa_company_signup";
const signupCookiePath = "/company/settings";

function companySignupDraft(email: string): Partial<OrgProfile> | undefined {
  if (typeof document === "undefined" || !email) return;
  const value = document.cookie.split(/;\s*/).find((entry) => entry.startsWith(signupCookie + "="));
  if (!value) return;
  try {
    const encoded = value.slice(signupCookie.length + 1);
    const bytes = Uint8Array.from(atob(encoded), (character) => character.charCodeAt(0));
    const draft = JSON.parse(new TextDecoder().decode(bytes));
    if (!draft || typeof draft.email !== "string" ||
        draft.email.toLowerCase() !== email.toLowerCase() ||
        typeof draft.name !== "string" || !draft.name.trim()) return;
    const name = draft.name.trim().slice(0, 200);
    const slug = name.toLowerCase().normalize("NFD").replace(/\p{M}/gu, "")
      .replace(/đ/g, "d").replace(/[^a-z0-9]+/g, "-").slice(0, 80).replace(/^-|-$/g, "");
    return {
      name,
      slug,
      contactEmail: email,
      industry: typeof draft.industry === "string" ? draft.industry.trim().slice(0, 200) || null : null,
      location: typeof draft.location === "string" ? draft.location.trim().slice(0, 200) || null : null,
      contactPhone: typeof draft.contactPhone === "string" ? draft.contactPhone.trim().slice(0, 40) || null : null,
    };
  } catch {
    // An expired or malformed draft just leaves the ordinary create form empty.
  }
}

function CompanyEditor({
  record,
  initialName = "",
  signupEmail = "",
  onSaved,
  onCancel,
}: {
  record?: ManagedOrgCompany;
  initialName?: string;
  signupEmail?: string;
  onSaved: (company: ManagedOrgCompany) => void;
  onCancel?: () => void;
}) {
  const { toast } = useApp();
  const [signupDraft] = useState(() => record ? undefined : companySignupDraft(signupEmail));
  const [profile, setProfile] = useState(() => ({
    ...profileOf(record),
    name: record?.company.name ?? initialName,
    ...signupDraft,
  }));
  const [saving, setSaving] = useState(false);
  const [uploadingLogo, setUploadingLogo] = useState(false);
  const [error, setError] = useState("");
  const [deactivating, setDeactivating] = useState(false);
  const [reason, setReason] = useState("");
  const blocked =
    record?.company.status === "PENDING" ||
    record?.company.status === "DEACTIVATED";
  const set = (key: keyof OrgProfile, value: string) =>
    setProfile((current) => ({
      ...current,
      [key]: key === "name" || key === "slug" ? value : value || null,
    }));
  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSaving(true);
    setError("");
    try {
      const request = {
        ...profile,
        name: profile.name.trim(),
        slug: profile.slug.trim(),
      };
      const result = record
        ? await orgApi.update(record.company.companyId, record.version, request)
        : await orgApi.create(request);
      if (signupDraft) {
        document.cookie = signupCookie + "=; Path=" + signupCookiePath + "; Max-Age=0";
      }
      toast(
        record
          ? "Đã lưu thông tin doanh nghiệp."
          : "Đã tạo trang doanh nghiệp.",
      );
      onSaved(result);
    } catch (failure) {
      setError(errorText(failure));
    } finally {
      setSaving(false);
    }
  }
  return (
    <Card>
      <form onSubmit={save} className="stack">
        <h2>{record ? "Thông tin doanh nghiệp" : "Tạo trang doanh nghiệp"}</h2>
        {signupDraft && (
          <p>Kiểm tra thông tin đã nhập, sau đó chọn Tạo doanh nghiệp để lưu hồ sơ.</p>
        )}
        {blocked && (
          <p role="status">
            {record?.company.status === "PENDING"
              ? "Hồ sơ đang được xét duyệt. Bạn có thể chỉnh sửa sau khi có kết quả."
              : "Doanh nghiệp đã ngừng hoạt động."}
          </p>
        )}
        {record?.company.verified && (
          <p className="muted">
            Thay đổi hồ sơ sẽ yêu cầu doanh nghiệp xác minh lại.
          </p>
        )}
        <div className="form-grid">
          <Field
            label="Tên doanh nghiệp"
            value={profile.name}
            onChange={(event) => set("name", event.target.value)}
            required
            maxLength={200}
            disabled={saving || blocked}
          />
          <Field
            label="Đường dẫn trang"
            value={profile.slug}
            onChange={(event) => set("slug", event.target.value)}
            pattern="[a-z0-9]+(?:-[a-z0-9]+)*"
            hint="Chữ thường, số và dấu gạch nối."
            required
            maxLength={80}
            disabled={saving || blocked}
          />
          <Field
            label="Lĩnh vực"
            value={profile.industry ?? ""}
            onChange={(event) => set("industry", event.target.value)}
            maxLength={200}
            disabled={saving || blocked}
          />
          <Field
            label="Địa chỉ"
            value={profile.location ?? ""}
            onChange={(event) => set("location", event.target.value)}
            maxLength={200}
            disabled={saving || blocked}
          />
          <Field
            label="Email liên hệ"
            type="email"
            value={profile.contactEmail ?? ""}
            onChange={(event) => set("contactEmail", event.target.value)}
            maxLength={320}
            disabled={saving || blocked}
          />
          <Field
            label="Số điện thoại liên hệ"
            type="tel"
            value={profile.contactPhone ?? ""}
            onChange={(event) => set("contactPhone", event.target.value)}
            maxLength={40}
            disabled={saving || blocked}
          />
        </div>
        <Field
          label="Website"
          type="url"
          value={profile.website ?? ""}
          onChange={(event) => set("website", event.target.value)}
          maxLength={2048}
          disabled={saving || blocked}
        />
        <TextArea
          label="Giới thiệu doanh nghiệp"
          value={profile.description ?? ""}
          onChange={(event) => set("description", event.target.value)}
          maxLength={10000}
          disabled={saving || blocked}
        />
        <div className="row gap-sm wrap">
          <Avatar
            name={profile.name || "Doanh nghiệp"}
            src={companyLogoUrl(profile.logoFileId)}
            square
            size="lg"
          />
          <div className="stack-sm">
            <label className="btn btn-secondary" style={{ width: "fit-content", cursor: "pointer" }}>
              {uploadingLogo ? "Đang tải logo…" : "Tải logo doanh nghiệp"}
              <input
                type="file"
                accept="image/jpeg,image/png,image/webp,image/gif"
                hidden
                disabled={saving || blocked || uploadingLogo}
                onChange={async (event) => {
                  const file = event.target.files?.[0];
                  event.target.value = "";
                  if (!file) return;
                  setUploadingLogo(true);
                  setError("");
                  try {
                    const uploaded = await mediaApi.upload(file, "COMPANY_LOGO");
                    set("logoFileId", uploaded.fileId);
                    toast("Đã tải logo doanh nghiệp lên.");
                  } catch (failure) {
                    setError(errorText(failure));
                  } finally {
                    setUploadingLogo(false);
                  }
                }}
              />
            </label>
            <span className="muted small">
              {profile.logoFileId ? `Logo hiện tại: ${profile.logoFileId}` : "Chọn ảnh PNG, JPG hoặc WEBP làm logo."}
            </span>
          </div>
        </div>
        {error && <p role="alert">{error}</p>}
        <FormActions>
          {onCancel && (
            <Button
              type="button"
              variant="secondary"
              onClick={onCancel}
              disabled={saving}
            >
              Hủy
            </Button>
          )}
          <Button type="submit" disabled={saving || blocked}>
            {saving
              ? "Đang lưu…"
              : record
                ? "Lưu thay đổi"
                : "Tạo doanh nghiệp"}
          </Button>
        </FormActions>
        {record && record.company.status !== "DEACTIVATED" && (
          <Button
            type="button"
            variant="danger"
            onClick={() => setDeactivating(true)}
            disabled={saving}
          >
            Ngừng hoạt động doanh nghiệp
          </Button>
        )}
      </form>
      {deactivating && record && (
        <Modal
          title="Ngừng hoạt động doanh nghiệp"
          onClose={() => !saving && setDeactivating(false)}
        >
          <div className="stack">
            <p>
              Bạn sắp ngừng hoạt động trang{" "}
              <strong>{record.company.name}</strong>. Doanh nghiệp sẽ không thể
              tiếp tục tuyển dụng.
            </p>
            <TextArea
              label="Lý do ngừng hoạt động"
              value={reason}
              onChange={(event) => setReason(event.target.value)}
              required
              maxLength={2000}
            />
            <FormActions>
              <Button
                variant="secondary"
                onClick={() => setDeactivating(false)}
                disabled={saving}
              >
                Hủy
              </Button>
              <Button
                variant="danger"
                disabled={saving || !reason.trim()}
                onClick={async () => {
                  setSaving(true);
                  setError("");
                  try {
                    const result = await orgApi.deactivate(
                      record.company.companyId,
                      record.version,
                      reason.trim(),
                    );
                    setDeactivating(false);
                    onSaved(result);
                    toast("Đã ngừng hoạt động doanh nghiệp.");
                  } catch (failure) {
                    setError(errorText(failure));
                  } finally {
                    setSaving(false);
                  }
                }}
              >
                Xác nhận ngừng hoạt động
              </Button>
            </FormActions>
            {error && <p role="alert">{error}</p>}
          </div>
        </Modal>
      )}
    </Card>
  );
}

function CompanyManaged({ mode }: { mode?: string }) {
  const params = useSearchParams();
  const { data } = useApp();
  const state = useManagedCompany();
  const [creating, setCreating] = useState(false);
  const record = state.value?.company;
  return (
    <div className="stack">
      <PageHeading
        title={
          mode === "preview" ? "Trang doanh nghiệp" : "Thông tin doanh nghiệp"
        }
        action={
          <Button variant="secondary" onClick={() => setCreating(true)}>
            Tạo trang doanh nghiệp
          </Button>
        }
      />
      <ResourceStatus {...state} />
      {!state.loading && !state.error && (
        <>
          <ManagedPicker state={state} />
          {creating || !record ? (
            <CompanyEditor
              initialName={params.get("name") ?? ""}
              signupEmail={!record && data.session?.role === "company" ? data.session.email : undefined}
              onSaved={(result) => {
                setCreating(false);
                state.choose(result.company.companyId);
                state.reload();
              }}
              onCancel={record ? () => setCreating(false) : undefined}
            />
          ) : mode === "preview" ? (
            <>
              <CompanySummary company={record.company} />
              <ButtonLink
                href={`/company/settings?companyId=${record.company.companyId}`}
                variant="secondary"
              >
                Chỉnh sửa thông tin
              </ButtonLink>
            </>
          ) : (
            <>
              <CompanyEditor
                key={`${record.company.companyId}:${record.version}`}
                record={record}
                onSaved={() => state.reload()}
              />
              <div className="row wrap">
                <ButtonLink
                  href={`/company/verification?companyId=${record.company.companyId}`}
                  variant="secondary"
                >
                  Thông tin xác minh
                </ButtonLink>
                <ButtonLink
                  href={`/company/jobs?companyId=${record.company.companyId}`}
                  variant="secondary"
                >
                  Quản lý tuyển dụng
                </ButtonLink>
              </div>
            </>
          )}
        </>
      )}
    </div>
  );
}

export function ApiCompany({ mode }: { mode?: string }) {
  const { data } = useApp();
  if (mode === "team")
    return (
      <>
        <PageHeading title="Tài khoản doanh nghiệp" />
        <Card>
          <dl className="info-list">
            <div>
              <dt>Chủ tài khoản</dt>
              <dd>{data.session?.name || "Chưa cung cấp"}</dd>
            </div>
            <div>
              <dt>Email đăng nhập</dt>
              <dd>{data.session?.email || "Chưa cung cấp"}</dd>
            </div>
          </dl>
          <p className="muted section-gap">
            Doanh nghiệp sử dụng duy nhất tài khoản đã tạo khi đăng ký.
          </p>
        </Card>
      </>
    );
  if (mode === "chatbot") return <Unavailable title="Trợ lý doanh nghiệp" />;
  return mode === "public" ? <CompanyPublic /> : <CompanyManaged mode={mode} />;
}

function VerificationDocuments({
  evidence,
  companyId,
}: {
  evidence: OrgVerification["evidence"];
  companyId?: string;
}) {
  const documents = (Array.isArray(evidence) ? evidence : [evidence]).filter(
    (value): value is Record<string, unknown> =>
      !!value && typeof value === "object" && !Array.isArray(value),
  );
  const text = (value: unknown) =>
    typeof value === "string" && value.trim() ? value : "Chưa cung cấp";
  return (
    <section className="stack-sm" aria-label="Giấy tờ xác minh đã gửi">
      <h3>Giấy chứng nhận đăng ký doanh nghiệp</h3>
      {documents.length > 0 ? (
        documents.map((document, index) => {
          const docId = typeof document.fileId === "string" ? document.fileId.trim() : "";
          const downloadHref = companyId
            ? envoyUrl(`/svc/org/api/v1/admin/verifications/${encodeURIComponent(companyId)}/document`)
            : isOrgId(docId)
              ? envoyUrl(`/svc/med/api/v1/med/files/${encodeURIComponent(docId)}/content`)
              : "";
          return (
            <div className="stack-sm" key={index}>
              <dl className="info-list">
                <div>
                  <dt>Tên tài liệu{documents.length > 1 ? ` ${index + 1}` : ""}</dt>
                  <dd>{text(document.fileName ?? document.name)}</dd>
                </div>
                <div>
                  <dt>Mã tài liệu</dt>
                  <dd>{text(document.fileId)}</dd>
                </div>
                {typeof document.mimeType === "string" && (
                  <div>
                    <dt>Định dạng</dt>
                    <dd>{text(document.mimeType)}</dd>
                  </div>
                )}
              </dl>
              {downloadHref && (
                <a className="btn btn-secondary" href={downloadHref} target="_blank" rel="noreferrer" style={{ width: "fit-content" }}>
                  Mở / Tải tài liệu xác minh
                </a>
              )}
            </div>
          );
        })
      ) : (
        <p className="muted small">Chưa có thông tin tài liệu để hiển thị.</p>
      )}
    </section>
  );
}

function VerificationForm({
  record,
  onSubmitted,
}: {
  record: ManagedOrgCompany;
  onSubmitted: () => void;
}) {
  const { toast } = useApp();
  const state = useOrgResource(
    useCallback(
      (signal: AbortSignal) =>
        orgApi.verification(record.company.companyId, signal),
      [record.company.companyId],
    ),
  );
  const [information, setInformation] = useState<CompanyVerificationInfo>(
    () => ({
      ...emptyVerificationInfo,
      legalName: record.company.name,
      registeredAddress: record.company.location || "",
      industry: record.company.industry || "",
      contactEmail: record.contactEmail || "",
      contactPhone: record.contactPhone || "",
      website: record.company.website || "",
      description: record.company.description || "",
      ...(record.company.logoFileId
        ? { logoFileId: record.company.logoFileId }
        : {}),
    }),
  );
  const [fileId, setFileId] = useState("");
  const [docMeta, setDocMeta] = useState<{ fileName?: string; mimeType?: string }>({});
  const [uploadingDoc, setUploadingDoc] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [retry, setRetry] = useState<{ fingerprint: string; key: string }>();
  const request = state.value;
  const editable =
    record.company.status === "UNVERIFIED" ||
    record.company.status === "REJECTED";
  useEffect(() => {
    if (!request || !editable) return;
    setInformation((current) => {
      const next = { ...current };
      for (const key of Object.keys(
        current,
      ) as (keyof CompanyVerificationInfo)[]) {
        const value = request.businessInfo[key];
        if (typeof value === "string") next[key] = value;
      }
      return next;
    });
  }, [request, editable]);
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const informationError = getVerificationInfoError(information);
    if (informationError) {
      setError(informationError);
      return;
    }
    if (!isOrgId(fileId.trim())) {
      setError("Mã tài liệu xác minh phải là UUID của tệp đã tải lên.");
      return;
    }
    const businessInfo = { ...normalizeVerificationInfo(information) };
    const evidence = [
      {
        fileId: fileId.trim(),
        ...(docMeta.fileName ? { fileName: docMeta.fileName } : {}),
        ...(docMeta.mimeType ? { mimeType: docMeta.mimeType } : {}),
      },
    ];
    const fingerprint = JSON.stringify({ businessInfo, evidence });
    const key =
      retry?.fingerprint === fingerprint ? retry.key : crypto.randomUUID();
    setRetry({ fingerprint, key });
    setSaving(true);
    setError("");
    try {
      await orgApi.submitVerification(record.company.companyId, {
        companyVersion: record.version,
        idempotencyKey: key,
        businessInfo,
        evidence,
      });
      toast("Đã gửi hồ sơ xác minh.");
      state.reload();
      onSubmitted();
    } catch (failure) {
      setError(errorText(failure));
    } finally {
      setSaving(false);
    }
  }
  return (
    <Card>
      <div className="stack">
        <div className="between wrap">
          <h2>{record.company.name}</h2>
          <Badge tone={record.company.verified ? "green" : "amber"}>
            {companyStatuses[record.company.status]}
          </Badge>
        </div>
        <ResourceStatus {...state} />
        {!state.loading && !state.error && (
          <>
            {request && (
              <>
                <p>
                  {verificationStatuses[request.status]} · Gửi lúc{" "}
                  {displayDate(request.submittedAt)}
                </p>
                <VerificationInfoDetails
                  info={
                    request.businessInfo as Partial<CompanyVerificationInfo>
                  }
                />
                <VerificationDocuments evidence={request.evidence} />
                {request.decisionReason && (
                  <p className="pre-line">{request.decisionReason}</p>
                )}
              </>
            )}
            {record.company.canRecruit ? (
              <>
                <p>
                  Doanh nghiệp đã được duyệt và có thể sử dụng công cụ tuyển
                  dụng.
                </p>
                <ButtonLink
                  href={`/company/jobs?companyId=${record.company.companyId}`}
                >
                  Quản lý tuyển dụng
                </ButtonLink>
              </>
            ) : editable ? (
              <form onSubmit={submit} className="stack">
                <VerificationInfoFields
                  value={information}
                  onChange={setInformation}
                  disabled={saving}
                />
                <div className="stack-sm">
                  <label className="btn btn-secondary" style={{ width: "fit-content", cursor: "pointer" }}>
                    {uploadingDoc ? "Đang tải giấy tờ…" : "Tải lên Giấy phép ĐKKD / Tài liệu xác minh"}
                    <input
                      type="file"
                      accept="application/pdf,image/jpeg,image/png,image/webp"
                      hidden
                      disabled={saving || uploadingDoc}
                      onChange={async (event) => {
                        const file = event.target.files?.[0];
                        event.target.value = "";
                        if (!file) return;
                        setUploadingDoc(true);
                        setError("");
                        try {
                          const uploaded = await mediaApi.upload(file, "VERIFICATION_DOC");
                          setFileId(uploaded.fileId);
                          setDocMeta({ fileName: uploaded.fileName, mimeType: uploaded.mimeType });
                          toast("Đã tải lên tài liệu xác minh.");
                        } catch (failure) {
                          setError(errorText(failure));
                        } finally {
                          setUploadingDoc(false);
                        }
                      }}
                    />
                  </label>
                  <Field
                    label="Mã tài liệu xác minh"
                    value={fileId}
                    onChange={(event) => setFileId(event.target.value)}
                    required
                    maxLength={36}
                    hint="Tự động điền sau khi tải tệp lên (hoặc nhập UUID tệp từ MED)."
                    disabled={saving || uploadingDoc}
                  />
                </div>
                <p className="muted small">
                  Hồ sơ được gửi đến quản trị viên xét duyệt. Gửi hồ sơ không tự
                  mở quyền tuyển dụng.
                </p>
                {error && <p role="alert">{error}</p>}
                <FormActions>
                  <Button type="submit" disabled={saving}>
                    {saving ? "Đang gửi…" : "Gửi hồ sơ xác minh"}
                  </Button>
                </FormActions>
              </form>
            ) : (
              <p>
                {record.company.status === "DEACTIVATED"
                  ? "Doanh nghiệp đã ngừng hoạt động."
                  : "Hồ sơ đang được xét duyệt. Các công cụ tuyển dụng sẽ mở sau khi được phê duyệt."}
              </p>
            )}
          </>
        )}
      </div>
    </Card>
  );
}

export function ApiCompanyVerification(_props: { mode?: string }) {
  const state = useManagedCompany();
  const record = state.value?.company;
  return (
    <div className="stack">
      <PageHeading
        title="Xác minh doanh nghiệp"
        description="Theo dõi trạng thái hồ sơ và gửi thông tin xác minh."
      />
      <ResourceStatus {...state} />
      {!state.loading && !state.error && (
        <>
          <ManagedPicker state={state} />
          {record ? (
            <VerificationForm
              key={`${record.company.companyId}:${record.version}`}
              record={record}
              onSubmitted={state.reload}
            />
          ) : (
            <Card>
              <Empty
                title="Bạn chưa có trang doanh nghiệp"
                description="Tạo trang doanh nghiệp trước khi gửi hồ sơ xác minh."
                action={
                  <ButtonLink href="/company/settings">
                    Tạo trang doanh nghiệp
                  </ButtonLink>
                }
              />
            </Card>
          )}
        </>
      )}
    </div>
  );
}

function VerificationReview({
  id,
  onClose,
  onDecided,
}: {
  id: string;
  onClose: () => void;
  onDecided: () => void;
}) {
  const { toast } = useApp();
  const load = useCallback(
    async (signal: AbortSignal) => {
      const [company, request] = await Promise.all([
        orgApi.manage(id, signal),
        orgApi.verification(id, signal),
      ]);
      return { company, request };
    },
    [id],
  );
  const state = useOrgResource(load);
  const [reason, setReason] = useState("");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  async function decide(approved: boolean) {
    const review = state.value;
    if (!review?.request || (!approved && !reason.trim())) return;
    setSaving(true);
    setError("");
    try {
      await orgApi.decide(id, {
        companyVersion: review.company.version,
        verificationVersion: review.request.version,
        approved,
        reason: reason.trim(),
      });
      toast(
        approved
          ? "Đã duyệt xác minh doanh nghiệp."
          : "Đã gửi yêu cầu bổ sung.",
      );
      onDecided();
    } catch (failure) {
      setError(errorText(failure));
    } finally {
      setSaving(false);
    }
  }
  return (
    <Modal
      title="Xét duyệt xác minh doanh nghiệp"
      onClose={() => !saving && onClose()}
    >
      <div className="stack">
        <ResourceStatus {...state} />
        {!state.loading &&
          !state.error &&
          (state.value?.request ? (
            <>
              <h2>{state.value.company.company.name}</h2>
              <p>
                {verificationStatuses[state.value.request.status]} ·{" "}
                {displayDate(state.value.request.submittedAt)}
              </p>
              <dl className="info-list">
                <div>
                  <dt>Mã người gửi</dt>
                  <dd>{state.value.request.requestedByUserId}</dd>
                </div>
              </dl>
              <VerificationInfoDetails
                info={
                  state.value.request
                    .businessInfo as Partial<CompanyVerificationInfo>
                }
              />
              <VerificationDocuments evidence={state.value.request.evidence} companyId={id} />
              {state.value.request.status === "PENDING" &&
              state.value.company.company.status !== "DEACTIVATED" ? (
                <>
                  <TextArea
                    label="Lý do xét duyệt"
                    value={reason}
                    onChange={(event) => setReason(event.target.value)}
                    maxLength={2000}
                    disabled={saving}
                  />
                  <FormActions>
                    <Button
                      variant="secondary"
                      onClick={() => decide(false)}
                      disabled={saving || !reason.trim()}
                    >
                      Yêu cầu bổ sung
                    </Button>
                    <Button onClick={() => decide(true)} disabled={saving}>
                      Phê duyệt doanh nghiệp
                    </Button>
                  </FormActions>
                </>
              ) : (
                <p>Hồ sơ này không còn chờ xét duyệt.</p>
              )}
              {error && <p role="alert">{error}</p>}
            </>
          ) : (
            <Empty title="Không tìm thấy hồ sơ xác minh" />
          ))}
      </div>
    </Modal>
  );
}

export function ApiOrganizationAdmin({ mode }: { mode?: string }) {
  if (mode && !["requests", "request"].includes(mode))
    return <Unavailable title="Quản trị hệ thống" />;
  return <OrganizationQueue />;
}

function OrganizationQueue() {
  const params = useSearchParams();
  const [status, setStatus] = useState<OrgVerification["status"]>("PENDING");
  const [page, setPage] = useState(0);
  const [selected, setSelected] = useState<string | null>(
    params.get("companyId") ?? params.get("id"),
  );
  const state = useOrgResource(
    useCallback(
      (signal: AbortSignal) => orgApi.verifications(status, page, signal),
      [status, page],
    ),
  );
  return (
    <div className="admin-verifications stack">
      <PageHeading
        title="Yêu cầu xác minh doanh nghiệp"
        description="Kiểm tra hồ sơ và quyết định quyền tuyển dụng của doanh nghiệp."
      />
      <label className="field">
        <span>Trạng thái hồ sơ</span>
        <select
          value={status}
          onChange={(event) => {
            setStatus(event.target.value as OrgVerification["status"]);
            setPage(0);
          }}
        >
          <option value="PENDING">Chờ xét duyệt</option>
          <option value="APPROVED">Đã duyệt</option>
          <option value="REJECTED">Cần bổ sung</option>
        </select>
      </label>
      <ResourceStatus {...state} />
      {!state.loading && !state.error && (
        <>
          <Card className="admin-table no-padding">
            {state.value?.items.length ? (
              <div
                className="table-scroll"
                role="region"
                aria-label="Danh sách hồ sơ xác minh"
                tabIndex={0}
              >
                <table className="data-table admin-responsive-table" role="table">
                  <thead role="rowgroup">
                    <tr role="row">
                      <th role="columnheader">Doanh nghiệp</th>
                      <th role="columnheader">Ngày gửi</th>
                      <th role="columnheader">Trạng thái</th>
                      <th role="columnheader">Thao tác</th>
                    </tr>
                  </thead>
                  <tbody role="rowgroup">
                    {state.value.items.map((request) => (
                      <tr key={request.companyId} role="row">
                        <td role="cell" className="admin-account-name">
                          <AdminIdentity
                            name={
                              typeof request.businessInfo.legalName === "string" &&
                              request.businessInfo.legalName.trim()
                                ? request.businessInfo.legalName
                                : "Yêu cầu xác minh"
                            }
                            detail={request.companyId}
                          />
                        </td>
                        <td role="cell" className="admin-account-date">
                          {displayDate(request.submittedAt)}
                        </td>
                        <td role="cell" className="admin-account-status">
                          <AdminStatus
                            value={verificationStatuses[request.status]}
                          />
                        </td>
                        <td role="cell" className="admin-account-actions">
                          <Button
                            variant="ghost"
                            onClick={() => setSelected(request.companyId)}
                          >
                            Xem hồ sơ <ArrowRight size={15} aria-hidden="true" />
                          </Button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <Empty
                title="Không có hồ sơ trong trạng thái này"
                description="Hồ sơ mới sẽ xuất hiện khi doanh nghiệp gửi xác minh."
              />
            )}
          </Card>
          {state.value && (
            <Pager
              page={page}
              totalPages={state.value.totalPages}
              total={state.value.total}
              onPage={setPage}
            />
          )}
        </>
      )}
      {selected && (
        <VerificationReview
          id={selected}
          onClose={() => setSelected(null)}
          onDecided={() => {
            setSelected(null);
            state.reload();
          }}
        />
      )}
    </div>
  );
}
