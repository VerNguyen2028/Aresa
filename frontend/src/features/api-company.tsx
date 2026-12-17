"use client";

import { useCallback, useEffect, useRef, useState, type FormEvent } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { ArrowRight, Download, Eye } from "lucide-react";
import { AdminIdentity, AdminStatus } from "@/components/admin-display";
import { useApp } from "@/components/provider";
import { demoCompanyCover, companyLogoUrl } from "@/lib/company-logo";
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
import { ApiError } from "@/services/backend-api";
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
  REJECTED: "Đã từ chối xác minh",
  DEACTIVATED: "Đã ngừng hoạt động",
};
const verificationStatuses = {
  PENDING: "Đang chờ xét duyệt",
  APPROVED: "Đã được duyệt",
  REJECTED: "Đã từ chối",
};
const errorText = (error: unknown) =>
  error instanceof Error
    ? error.message
    : "Chưa thể tải dữ liệu. Vui lòng thử lại.";
const displayDate = (value: string | null) =>
  value ? new Date(value).toLocaleString("vi-VN") : "—";

export function useOrgResource<T>(load: (signal: AbortSignal) => Promise<T>) {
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
    reload: useCallback(() => setRevision((current) => current + 1), []),
  };
}

export function ResourceStatus({
  loading,
  error,
  reload,
}: {
  loading: boolean;
  error: string;
  reload: () => void;
}) {
  if (loading) return <p role="status">Đang tải dữ liệu…</p>;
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
  const [selection, setSelection] = useState({ requested, chosen: requested });
  const chosen = selection.requested === requested ? selection.chosen : requested;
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
  const choose = (id: string) => setSelection({ requested, chosen: id });
  return { ...resource, page, setPage, choose };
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
        {!record && (
          <p>Kiểm tra thông tin trang. Bước tiếp theo là nhập mã số thuế, tải giấy đăng ký và gửi hồ sơ xét duyệt.</p>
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
        <p className="muted small">
          Ảnh đại diện và ảnh bìa hiện tại được giữ nguyên. Dịch vụ tải ảnh chưa
          được kết nối.
        </p>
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
                : "Lưu và tiếp tục xác minh"}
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
  const router = useRouter();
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
                router.push(`/company/verification?companyId=${encodeURIComponent(result.company.companyId)}`);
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
                {record.company.canRecruit && (
                  <ButtonLink href={`/company/jobs?companyId=${record.company.companyId}`} variant="secondary">
                    Quản lý tuyển dụng
                  </ButtonLink>
                )}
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

function documentId(evidence: OrgVerification["evidence"]) {
  const file = Array.isArray(evidence) ? evidence[0] : evidence;
  if (!file || typeof file !== "object" || !("storage" in file) || !("fileId" in file)) return;
  return file.storage === "org" && typeof file.fileId === "string" && isOrgId(file.fileId) ? file.fileId : undefined;
}

function VerificationDocuments({
  companyId,
  evidence,
  onViewed,
}: {
  companyId: string;
  evidence: OrgVerification["evidence"];
  onViewed?: (id: string) => void;
}) {
  const id = documentId(evidence);
  const [resource, setResource] = useState<{ url: string; type: string }>();
  const [visible, setVisible] = useState(false);
  const preview = visible && resource;
  const [failure, setFailure] = useState("");
  const [loading, setLoading] = useState<"view" | "save">();
  const download = useRef<AbortController | null>(null);
  useEffect(() => () => download.current?.abort(), []);
  useEffect(() => () => {
    if (resource) URL.revokeObjectURL(resource.url);
  }, [resource]);

  async function openDocument(action: "view" | "save") {
    if (!id || loading) return;
    const controller = new AbortController();
    download.current = controller;
    setLoading(action);
    setFailure("");
    try {
      let current = resource;
      if (!current) {
        const response = await fetch(`/api/services/org/companies/${companyId}/verification/documents/${id}`, {
          cache: "no-store",
          signal: AbortSignal.any([controller.signal, AbortSignal.timeout(15000)]),
        });
        if (!response.ok) throw new Error("Không thể tải giấy tờ xác minh.");
        const file = await response.blob();
        if (!file.size || !["application/pdf", "image/jpeg", "image/png"].includes(file.type))
          throw new Error("Nội dung giấy tờ không hợp lệ.");
        if (controller.signal.aborted) return;
        current = { url: URL.createObjectURL(file), type: file.type };
        setResource(current);
      }
      if (action === "view") {
        setVisible(true);
        return;
      }
      const ext = current.type === "image/jpeg" ? "jpg" : current.type.split("/")[1];
      const original = documents[0]?.fileName ?? documents[0]?.name;
      const safe = typeof original === "string" ? original.trim().replace(/[\\/:*?"<>|]/g, "_") : "";
      const suffix = safe.split(".").pop()?.toLowerCase();
      const link = document.createElement("a");
      link.href = current.url;
      link.download = safe.includes(".") && (suffix === ext || (ext === "jpg" && suffix === "jpeg"))
        ? safe : "giay-dang-ky-" + id + "." + ext;
      document.body.append(link);
      link.click();
      link.remove();
    } catch (error) {
      if (!controller.signal.aborted) setFailure(errorText(error));
    } finally {
      if (!controller.signal.aborted) setLoading(undefined);
    }
  }
  const documents = (Array.isArray(evidence) ? evidence : [evidence]).filter(
    (value): value is Record<string, unknown> =>
      !!value && typeof value === "object" && !Array.isArray(value),
  );
  const text = (value: unknown) =>
    typeof value === "string" && value.trim() ? value : "Chưa cung cấp";
  return (
    <section className="stack-sm verification-document" aria-label="Giấy tờ xác minh đã gửi">
      <h3>Giấy chứng nhận đăng ký doanh nghiệp</h3>
      {documents.length > 0 ? (
        documents.map((document, index) => (
          <dl className="info-list" key={index}>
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
        ))
      ) : (
        <p className="muted small">Chưa có thông tin tài liệu để hiển thị.</p>
      )}
      {id ? (
        <>
          <div className="document-actions">
            {!preview && <Button type="button" variant="secondary" onClick={() => openDocument("view")} disabled={!!loading}>
              <Eye size={17}/>{loading === "view" ? "Đang mở…" : "Xem giấy tờ"}
            </Button>}
            <Button type="button" variant="secondary" onClick={() => openDocument("save")} disabled={!!loading}>
              <Download size={17}/>{loading === "save" ? "Đang tải…" : "Tải về"}
            </Button>
          </div>
          {preview && (preview.type.startsWith("image/") ? (
            <img className="verification-preview" src={preview.url} alt="Giấy đăng ký doanh nghiệp"
              onLoad={() => onViewed?.(id)} onError={() => setFailure("Không thể hiển thị ảnh giấy tờ.")} />
          ) : (
            <iframe className="verification-preview verification-pdf" src={preview.url}
              title="Giấy đăng ký doanh nghiệp PDF" onLoad={() => onViewed?.(id)} />
          ))}
          {preview && <a href={preview.url} target="_blank" rel="noopener noreferrer">Mở ở tab mới</a>}
          {failure && <p role="alert">{failure}</p>}
        </>
      ) : <p className="muted small">Hồ sơ cũ chưa có nội dung giấy tờ. Có thể yêu cầu doanh nghiệp tải lên khi gửi lại.</p>}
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
  const [document, setDocument] = useState<File>();
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [retry, setRetry] = useState<{ fingerprint: string; file: File; key: string }>();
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
    if (!document || !document.size || document.size > 5 * 1024 * 1024) {
      setError("Vui lòng chọn giấy tờ PDF, PNG hoặc JPEG, tối đa 5 MB.");
      return;
    }
    const businessInfo = { ...normalizeVerificationInfo(information) };
    const fingerprint = JSON.stringify(businessInfo);
    const key = retry?.fingerprint === fingerprint && retry.file === document ? retry.key : crypto.randomUUID();
    setRetry({ fingerprint, file: document, key });
    setSaving(true);
    setError("");
    try {
      await orgApi.submitVerification(record.company.companyId, {
        companyVersion: record.version,
        idempotencyKey: key,
        businessInfo,
      }, document);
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
                  Kết quả hồ sơ gần nhất · {verificationStatuses[request.status]} · Gửi lúc{" "}
                  {displayDate(request.submittedAt)}
                </p>
                {request.decisionReason && (
                  <div className="notice-box">
                    <strong>{request.status === "REJECTED" ? "Lý do từ chối xác minh" : "Phản hồi của quản trị viên"}</strong>
                    <p className="pre-line" style={{ overflowWrap: "anywhere" }}>{request.decisionReason}</p>
                  </div>
                )}
                <VerificationInfoDetails
                  info={
                    request.businessInfo as Partial<CompanyVerificationInfo>
                  }
                />
                <VerificationDocuments companyId={record.company.companyId} evidence={request.evidence} />
              </>
            )}
            {record.company.canRecruit ? (
              <>
                <p>
                  Doanh nghiệp đã được duyệt và có thể sử dụng các chức năng nghiệp vụ.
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
                <Field
                  label="Giấy chứng nhận đăng ký doanh nghiệp"
                  hint="PDF, PNG hoặc JPEG. Tối đa 5 MB."
                  type="file"
                  accept=".pdf,.png,.jpg,.jpeg"
                  required
                  disabled={saving}
                  onChange={(event) => setDocument(event.target.files?.[0])}
                />
                <p className="muted small">
                  Các chức năng nghiệp vụ sẽ mở sau khi quản trị viên phê duyệt hồ sơ.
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
  const { reload } = state;
  const awaitingReview = record?.company.status === "PENDING";
  useEffect(() => {
    if (!awaitingReview) return;
    window.addEventListener("focus", reload);
    return () => window.removeEventListener("focus", reload);
  }, [awaitingReview, reload]);
  return (
    <div className="stack">
      <PageHeading
        title="Xác minh doanh nghiệp"
        description="Theo dõi trạng thái hồ sơ và gửi thông tin xác minh."
        action={awaitingReview && <Button variant="secondary" onClick={reload} disabled={state.loading}>Cập nhật trạng thái</Button>}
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
  const [viewedDocument, setViewedDocument] = useState<string>();
  const [rejecting, setRejecting] = useState(false);
  const [documentChecked, setDocumentChecked] = useState(false);
  const [saving, setSaving] = useState(false);
  const [stale, setStale] = useState(false);
  const [error, setError] = useState("");
  async function decide(approved: boolean) {
    const review = state.value;
    if (saving || stale || !review?.request || (approved ? !viewedDocument || !documentChecked : !reason.trim())) return;
    setSaving(true);
    setError("");
    try {
      await orgApi.decide(id, {
        companyVersion: review.company.version,
        verificationVersion: review.request.version,
        approved,
        reason: approved ? "" : reason.trim(),
        reviewedDocumentId: approved ? viewedDocument : undefined,
      });
      toast(
        approved
          ? "Đã duyệt xác minh doanh nghiệp."
          : "Đã từ chối xác minh doanh nghiệp.",
      );
      onDecided();
    } catch (failure) {
      setError(errorText(failure));
      setStale(failure instanceof ApiError && failure.status === 409);
    } finally {
      setSaving(false);
    }
  }
  return (
    <Modal
      className="verification-review"
      title="Xét duyệt xác minh doanh nghiệp"
      onClose={() => !saving && onClose()}
    >
      <div className="stack">
        <ResourceStatus {...state} />
        {!state.loading &&
          !state.error &&
          (state.value?.request ? (
            <div className="review-layout">
              <div className="review-company stack-sm">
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
              </div>
              <div className="review-actions stack">
              <VerificationDocuments key={documentId(state.value.request.evidence)} companyId={id} evidence={state.value.request.evidence} onViewed={setViewedDocument} />
              {state.value.request.status === "PENDING" &&
              state.value.company.company.status === "PENDING" ? (
                rejecting ? (
                  <>
                    <TextArea
                      label="Lý do từ chối xác minh"
                      placeholder="Nêu rõ lý do để doanh nghiệp có thể chỉnh sửa và gửi lại hồ sơ."
                      value={reason}
                      onChange={(event) => setReason(event.target.value)}
                      maxLength={2000}
                      required
                      autoFocus
                      disabled={saving || stale}
                    />
                    <p className="muted">Doanh nghiệp sẽ nhận được lý do này trong mục Thông báo.</p>
                    <FormActions>
                      <Button variant="secondary" disabled={saving} onClick={() => {
                        setRejecting(false);
                        setReason("");
                        if (!stale) setError("");
                      }}>Hủy</Button>
                      <Button variant="danger" onClick={() => decide(false)} disabled={saving || stale || !reason.trim()}>
                        {saving ? "Đang xử lý…" : "Xác nhận từ chối"}
                      </Button>
                    </FormActions>
                  </>
                ) : (
                  <>
                    <label className="row">
                      <input type="checkbox" disabled={!viewedDocument || saving}
                        checked={documentChecked} onChange={(event) => setDocumentChecked(event.target.checked)} />
                      Đã đối chiếu giấy tờ với thông tin doanh nghiệp
                    </label>
                    <FormActions>
                      <Button variant="danger" onClick={() => {
                        setRejecting(true);
                        setError("");
                      }} disabled={saving || stale}>
                        Từ chối xác minh
                      </Button>
                      <Button onClick={() => decide(true)} disabled={saving || stale || !viewedDocument || !documentChecked}>
                        Phê duyệt doanh nghiệp
                      </Button>
                    </FormActions>
                  </>
                )
              ) : (
                <div>
                  {state.value.request.reviewedAt && <p>Xét duyệt lúc {displayDate(state.value.request.reviewedAt)}</p>}
                  {state.value.request.decisionReason && (
                    <>
                      <strong>{state.value.request.status === "REJECTED" ? "Lý do từ chối xác minh" : "Lý do xét duyệt"}</strong>
                      <p className="pre-line" style={{ overflowWrap: "anywhere" }}>{state.value.request.decisionReason}</p>
                    </>
                  )}
                </div>
              )}
              {error && <p role="alert">{error}</p>}
              {stale && <Button variant="secondary" onClick={() => {
                setViewedDocument(undefined);
                setDocumentChecked(false);
                setRejecting(false);
                setReason("");
                setStale(false);
                setError("");
                state.reload();
              }}>Tải lại hồ sơ</Button>}
              </div>
            </div>
          ) : (
            <Empty title="Không tìm thấy hồ sơ xác minh" />
          ))}
      </div>
    </Modal>
  );
}

export function ApiOrganizationAdmin() {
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
  const { reload } = state;
  const lastPage = Math.max(0, (state.value?.totalPages ?? 1) - 1);
  useEffect(() => {
    if (!state.loading && !state.error && page > lastPage) setPage(lastPage);
  }, [state.loading, state.error, page, lastPage]);
  useEffect(() => {
    if (selected) return;
    window.addEventListener("focus", reload);
    return () => window.removeEventListener("focus", reload);
  }, [selected, reload]);
  return (
    <div className="admin-verifications stack">
      <PageHeading
        title="Yêu cầu xác minh doanh nghiệp"
        description="Kiểm tra hồ sơ và quyết định quyền tuyển dụng của doanh nghiệp."
        action={<Button variant="secondary" onClick={reload} disabled={state.loading}>Làm mới danh sách</Button>}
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
          <option value="REJECTED">Đã từ chối</option>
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
                description={status === "PENDING" ? "Hồ sơ mới xuất hiện sau khi doanh nghiệp gửi đủ thông tin và giấy tờ." : "Chưa có quyết định nào thuộc trạng thái đã chọn."}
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
