import { initialData } from "@/lib/seed";
import { candidateOwnsApplication } from "@/lib/application-ownership";
import { addLocalDemoAccounts } from "@/lib/local-demo-accounts";
import { apiMode } from "./backend-api";
import { createBackendService } from "./backend-service";
import { extraNetworkDemoPeople } from "@/lib/network-demo-people";
import { feedDemoPosts, legacyPostMediaRecord } from "@/lib/feed-demo-posts";
import { canManageCompanyPost, getPostCompanySlug } from "@/lib/post-ownership";
import { getApplicationDetailsError } from "@/lib/application-details";
import { deadlineExpired, deadlineISO, deadlineTime } from "@/lib/job-deadline";
import {
  getInterviewInvitationError,
  noticeBelongsToSession,
} from "@/lib/interview-invitation";
import {
  getVerificationInfoError,
  normalizeVerificationInfo,
} from "@/lib/verification-info";
import {
  getCompanyVerification,
  isCompanyApproved,
  isCompanyRequest,
} from "@/lib/company-verification";
import {
  companyOwnsApplication,
  companyOwnsConversation,
  companyOwnsJob,
  getCompanyAccountSlug,
  getCompanyProfile,
  getJobCompanySlug,
} from "@/lib/company-workspaces";
import type {
  ApplicationDetails,
  Company,
  CompanyVerificationInfo,
  DemoData,
  Role,
  Job,
  Profile,
  Post,
  InterviewInvitationInput,
} from "@/types";

const KEY = "aresa.frontend.v1";
const clone = <T>(value: T): T => structuredClone(value);
const uid = () => crypto.randomUUID();
const date = () => new Date().toLocaleDateString("vi-VN");
function closeExpiredJobs(data: DemoData): boolean {
  let changed = false;
  for (const job of data.jobs) {
    if (
      ["Đang tuyển", "Tạm dừng"].includes(job.status) &&
      deadlineExpired(job.deadline)
    ) {
      job.status = "Đã đóng";
      changed = true;
    }
  }
  return changed;
}

function closedOwnedJob(data: DemoData, id: string): Job {
  requireApprovedCompany(data);
  const job = data.jobs.find(
    (item) => item.id === id && companyOwnsJob(data.company, item),
  );
  if (!job || job.status === "Đã xóa")
    throw new Error("Không tìm thấy tin tuyển dụng của doanh nghiệp.");
  if (job.status !== "Đã đóng")
    throw new Error("Chỉ thao tác này với tin đã đóng hoặc hết hạn.");
  return job;
}
export class AuthenticationRequiredError extends Error {
  constructor() {
    super("Đăng nhập để tiếp tục thao tác này.");
    this.name = "AuthenticationRequiredError";
  }
}

export class VerificationRequiredError extends Error {
  constructor() {
    super(
      "Doanh nghiệp cần được duyệt xác minh trước khi sử dụng tính năng này. Hãy hoàn thiện thông tin và gửi hồ sơ xác minh.",
    );
    this.name = "VerificationRequiredError";
  }
}

export function requireApprovedCompany(data: DemoData): void {
  if (!data.session) throw new AuthenticationRequiredError();
  if (data.session.role !== "company")
    throw new Error("Bạn cần quyền quản trị doanh nghiệp.");
  if (!isCompanyApproved(data)) throw new VerificationRequiredError();
}

function rememberActiveCompany(data: DemoData): void {
  data.companyProfiles ??= [];
  const index = data.companyProfiles.findIndex(
    (company) => company.slug === data.company.slug,
  );
  if (index < 0) data.companyProfiles.push(clone(data.company));
  else data.companyProfiles[index] = clone(data.company);
}

// Add identifiers to the original one-company demo without discarding its
// profile, approvals, recruitment records or conversations.
function ensureCompanyWorkspaces(data: DemoData): boolean {
  let changed = false;
  if (!Array.isArray(data.companyProfiles)) {
    data.companyProfiles = [];
    changed = true;
  }
  if (
    !data.companyProfiles.some((company) => company.slug === data.company.slug)
  ) {
    data.companyProfiles.push(clone(data.company));
    changed = true;
  }
  if (!getCompanyProfile(data, "lumi")) {
    data.companyProfiles.push(clone(initialData.company));
    changed = true;
  }
  for (const account of data.accounts) {
    if (account.role === "Quản trị doanh nghiệp" && !account.companySlug) {
      account.companySlug = "lumi";
      changed = true;
    }
  }
  for (const job of data.jobs) {
    if (!job.companySlug && job.owned) {
      job.companySlug = "lumi";
      changed = true;
    }
  }
  for (const application of data.applications) {
    const job = data.jobs.find((item) => item.id === application.jobId);
    if (!application.companySlug && job && getJobCompanySlug(job)) {
      application.companySlug = getJobCompanySlug(job);
      changed = true;
    }
  }
  for (const conversation of data.conversations) {
    if (!conversation.companySlug && conversation.business) {
      conversation.companySlug = "lumi";
      changed = true;
    }
  }
  for (const request of data.requests) {
    if (request.companySlug) continue;
    const company =
      request.id === "req1" && request.kind === "Xác minh"
        ? getCompanyProfile(data, "lumi")
        : [data.company, ...data.companyProfiles].find(
            (profile) =>
              profile.name.trim().toLowerCase() ===
              request.company.trim().toLowerCase(),
          );
    if (company) {
      request.companySlug = company.slug;
      changed = true;
    }
  }
  return changed;
}

function selectCompanyWorkspace(data: DemoData, slug: string): void {
  rememberActiveCompany(data);
  const company = getCompanyProfile(data, slug);
  if (!company)
    throw new Error("Không tìm thấy hồ sơ doanh nghiệp của tài khoản.");
  data.company = clone(company);
}

function restoreCompanyWorkspace(data: DemoData): boolean {
  if (!data.session) return false;
  const changed = ensureCompanyWorkspaces(data);
  const account = data.accounts.find(
    (item) => item.email.toLowerCase() === data.session!.email.toLowerCase(),
  );
  const slug =
    data.session.role === "member"
      ? "lumi"
      : data.session.role === "company"
        ? (account && getCompanyAccountSlug(account)) || "lumi"
        : data.company.slug;
  if (slug === data.company.slug) return changed;
  selectCompanyWorkspace(data, slug);
  return true;
}

// The latest review is authoritative for each stored company. Read-only guest
// visits do not rewrite saved data.
function synchronizeCompanyVerification(data: DemoData): boolean {
  if (!data.session) return false;
  let changed = false;
  for (const company of [data.company, ...(data.companyProfiles ?? [])]) {
    const approved = isCompanyApproved({ company, requests: data.requests });
    if (company.verified !== approved) {
      company.verified = approved;
      changed = true;
    }
  }
  return changed;
}

function revokeInactiveSession(data: DemoData): boolean {
  const account = data.accounts.find(
    (item) =>
      item.email.trim().toLowerCase() ===
      data.session?.email.trim().toLowerCase(),
  );
  if (
    !data.session ||
    !account ||
    !["Đã khóa", "Đã xóa"].includes(account.status)
  )
    return false;
  data.session = null;
  return true;
}

// A member's editable profile is the display identity throughout the demo.
// Older saved data updated the session name but left the account name stale.
function synchronizeMemberIdentity(data: DemoData): boolean {
  if (data.session?.role !== "member") return false;
  const email = data.session.email.trim().toLowerCase();
  const account = data.accounts.find(
    (item) =>
      item.role === "Thành viên" && item.email.trim().toLowerCase() === email,
  );
  if (!account) return false;
  const name = data.profile.name.trim() || account.name;
  const changed =
    data.profile.name !== name ||
    data.session.name !== name ||
    account.name !== name;
  data.profile.name = name;
  data.session.name = name;
  account.name = name;
  return changed;
}

// Upgrade older member previews once, retaining every saved relation and follow.
function addMissingNetworkDemoPeople(data: DemoData): boolean {
  if (data.session?.role !== "member" || !Array.isArray(data.people))
    return false;
  const ids = new Set(data.people.map((person) => person.id));
  const missing = extraNetworkDemoPeople.filter(
    (person) => !ids.has(person.id),
  );
  data.people.push(...clone(missing));
  return missing.length > 0;
}

// A versioned upgrade keeps user posts and interactions, and does not restore
// demo posts removed later through moderation or other authenticated actions.
function upgradeDemoFeed(data: DemoData): boolean {
  if (
    !data.session ||
    (data.demoFeedVersion ?? 0) >= 1 ||
    !Array.isArray(data.posts)
  )
    return false;
  const ids = new Set(data.posts.map((post) => post.id));
  const missing = feedDemoPosts.filter((post) => !ids.has(post.id));
  const demoIds = new Set([
    ...feedDemoPosts.map((post) => post.id),
    ...Object.keys(legacyPostMediaRecord),
  ]);
  const firstDemo = data.posts.findIndex(
    (post) => !post.own && demoIds.has(post.id),
  );
  data.posts.splice(
    firstDemo < 0 ? data.posts.length : firstDemo,
    0,
    ...clone(missing),
  );
  for (const post of data.posts) {
    const media = legacyPostMediaRecord[post.id];
    const seed = media && initialData.posts.find((item) => item.id === post.id);
    if (
      seed &&
      !post.own &&
      post.author === seed.author &&
      post.content === seed.content
    ) {
      if (!post.image && !post.images?.length) Object.assign(post, media);
      post.authorType ??= seed.authorType;
    }
  }
  data.demoFeedVersion = 1;
  return true;
}

function validCompanyImageSource(src: string): boolean {
  if (
    /^\/(?:demo|landing)\/[\w/.-]+\.(?:jpe?g|png|webp)$/i.test(src) &&
    !src.split("/").includes("..")
  )
    return true;
  const match =
    /^data:image\/(png|jpeg|webp);base64,([A-Za-z0-9+/]+={0,2})$/.exec(src);
  if (!match || match[2].length % 4 !== 0) return false;
  try {
    const bytes = atob(match[2]);
    return match[1] === "png"
      ? bytes.startsWith("\x89PNG\r\n\x1a\n")
      : match[1] === "jpeg"
        ? bytes.startsWith("\xff\xd8\xff")
        : bytes.startsWith("RIFF") && bytes.slice(8, 12) === "WEBP";
  } catch {
    return false;
  }
}

function persist(
  data: DemoData,
  change: (data: DemoData) => void,
  requirePersistence = false,
  persistenceError = "Chưa thể lưu bài viết. Hãy kiểm tra quyền lưu dữ liệu của trình duyệt hoặc giảm dung lượng ảnh rồi thử lại.",
): DemoData {
  ensureCompanyWorkspaces(data);
  change(data);
  revokeInactiveSession(data);
  closeExpiredJobs(data);
  addMissingNetworkDemoPeople(data);
  upgradeDemoFeed(data);
  synchronizeMemberIdentity(data);
  synchronizeCompanyVerification(data);
  rememberActiveCompany(data);
  try {
    localStorage.setItem(KEY, JSON.stringify(data));
  } catch {
    if (requirePersistence) throw new Error(persistenceError);
    /* Private mode / storage limit: keep this session usable. */
  }
  memory = clone(data);
  return data;
}
// For local demo accounts only. Production authentication must happen on the server.
const digest = async (value: string) =>
  Array.from(
    new Uint8Array(
      await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value)),
    ),
  )
    .map((x) => x.toString(16).padStart(2, "0"))
    .join("");

/** Frontend-only adapter. Replace these methods with HTTP calls when services are ready. */
const localService = {
  read(): DemoData {
    if (typeof window === "undefined") return clone(initialData);
    try {
      const raw = localStorage.getItem(KEY);
      if (raw) {
        const data = JSON.parse(raw) as DemoData;
        if (
          data.profile &&
          Array.isArray(data.jobs) &&
          data.settings &&
          data.company &&
          Array.isArray(data.audit)
        ) {
          // Add the new company demo without replacing any saved user changes.
          if (!data.jobs.some((job) => job.id === "j-mb-demo")) {
            const demoJob = initialData.jobs.find(
              (job) => job.id === "j-mb-demo",
            );
            if (demoJob) data.jobs.unshift(clone(demoJob));
          }
          let refreshedJobCopy = false;
          const previousMbCopy = {
            title: "Frontend Developer (React) · Tin mẫu",
            description:
              "Tin tuyển dụng minh họa giao diện Aresa, không phải thông báo tuyển dụng chính thức của MB Bank. Nội dung công việc, địa điểm và hình thức làm việc bên dưới chỉ là dữ liệu mẫu.",
            requirements:
              "Dữ liệu mẫu: kinh nghiệm React, TypeScript và xây dựng giao diện web dễ sử dụng.",
            benefits:
              "Nội dung minh họa cho phần quyền lợi, chưa có thông tin tuyển dụng được xác thực.",
            criteria: "Dữ liệu mẫu: React, TypeScript, Next.js",
          };
          for (const job of data.jobs) {
            const seed = initialData.jobs.find((item) => item.id === job.id);
            if (seed) {
              job.postedAt ??= seed.postedAt;
              job.featured ??= seed.featured;
              if (job.id === "j-mb-demo") {
                for (const field of Object.keys(
                  previousMbCopy,
                ) as (keyof typeof previousMbCopy)[]) {
                  if (job[field] === previousMbCopy[field]) {
                    job[field] = seed[field];
                    refreshedJobCopy = true;
                  }
                }
              }
            }
          }
          const addedDemoAccounts = addLocalDemoAccounts(data);
          const revokedSession = revokeInactiveSession(data);
          const expiredJobs = closeExpiredJobs(data);
          const restoredWorkspace = restoreCompanyWorkspace(data);
          const addedPeople = addMissingNetworkDemoPeople(data);
          const upgradedFeed = upgradeDemoFeed(data);
          // Repair an existing signed-in member without resetting their profile.
          const repairedIdentity = synchronizeMemberIdentity(data);
          const repairedVerification = synchronizeCompanyVerification(data);
          if (
            addedDemoAccounts ||
            revokedSession ||
            expiredJobs ||
            addedPeople ||
            upgradedFeed ||
            repairedIdentity ||
            repairedVerification ||
            restoredWorkspace ||
            refreshedJobCopy
          )
            return persist(data, () => {});
          return data;
        }
      }
    } catch {
      /* Unavailable browser storage: use an in-memory preview. */
    }
    const data = clone(memory ?? initialData);
    revokeInactiveSession(data);
    closeExpiredJobs(data);
    return data;
  },
  async update(
    change: (data: DemoData) => void,
    options?: { requirePersistence?: boolean; persistenceError?: string },
  ): Promise<DemoData> {
    const data = this.read();
    if (!data.session) throw new AuthenticationRequiredError();
    if (data.session.role === "company") requireApprovedCompany(data);
    const protectReview = data.session.role !== "admin";
    const protectedState = JSON.stringify({
      requests: data.requests,
      slug: data.company.slug,
      verified: data.company.verified,
      companyProfiles: data.companyProfiles,
      session: data.session,
      accounts: data.accounts,
    });
    const foreignCompanyState =
      data.session.role === "company"
        ? JSON.stringify({
            jobs: data.jobs.filter((job) => !companyOwnsJob(data.company, job)),
            applications: data.applications.filter(
              (application) =>
                !companyOwnsApplication(data.company, application, data.jobs),
            ),
            conversations: data.conversations.filter(
              (conversation) =>
                !companyOwnsConversation(data.company, conversation),
            ),
            posts: data.posts.filter(
              (post) => getPostCompanySlug(post) !== data.company.slug,
            ),
            profile: data.profile,
            people: data.people,
          })
        : undefined;
    return persist(
      data,
      (current) => {
        change(current);
        if (
          protectReview &&
          protectedState !==
            JSON.stringify({
              requests: current.requests,
              slug: current.company.slug,
              verified: current.company.verified,
              companyProfiles: current.companyProfiles,
              session: current.session,
              accounts: current.accounts,
            })
        )
          throw new Error(
            "Không thể thay đổi quyền tài khoản hoặc kết quả xác minh qua thao tác này.",
          );
        if (
          foreignCompanyState !== undefined &&
          foreignCompanyState !==
            JSON.stringify({
              jobs: current.jobs.filter(
                (job) => !companyOwnsJob(current.company, job),
              ),
              applications: current.applications.filter(
                (application) =>
                  !companyOwnsApplication(
                    current.company,
                    application,
                    current.jobs,
                  ),
              ),
              conversations: current.conversations.filter(
                (conversation) =>
                  !companyOwnsConversation(current.company, conversation),
              ),
              posts: current.posts.filter(
                (post) => getPostCompanySlug(post) !== current.company.slug,
              ),
              profile: current.profile,
              people: current.people,
            })
        )
          throw new Error(
            "Bạn chỉ có thể thay đổi dữ liệu thuộc doanh nghiệp của mình.",
          );
      },
      options?.requirePersistence,
      options?.persistenceError,
    );
  },
  async reset() {
    memory = clone(initialData);
    try {
      localStorage.removeItem(KEY);
    } catch {}
    return clone(initialData);
  },
  async login(email: string, password: string, entry?: "admin") {
    const passwordDigest = await digest(password);
    return persist(this.read(), (data) => {
      const user = data.accounts.find(
        (a) => a.email.toLowerCase() === email.trim().toLowerCase(),
      );
      if (
        !user ||
        !!user.googleSub ||
        (user.passwordDigest
          ? user.passwordDigest !== passwordDigest
          : password !== "Aresa123!")
      )
        throw new Error(
          "Email hoặc mật khẩu chưa đúng. Tài khoản có sẵn dùng Aresa123!.",
        );
      if (user.status === "Đã khóa")
        throw new Error("Tài khoản này đang bị khóa.");
      if (user.status === "Đã xóa") throw new Error("Tài khoản này đã bị xóa.");
      const role: Role =
        user.role === "Quản trị hệ thống"
          ? "admin"
          : user.role === "Quản trị doanh nghiệp"
            ? "company"
            : "member";
      if (entry === "admin" && role !== "admin")
        throw new Error("Tài khoản này không có quyền quản trị hệ thống.");
      if (role === "admin" && entry !== "admin")
        throw new Error("Vui lòng đăng nhập tài khoản quản trị tại /admin.");
      if (role === "member") data.profile.name = user.name;
      if (role === "company")
        selectCompanyWorkspace(data, getCompanyAccountSlug(user) || "lumi");
      if (role === "member") selectCompanyWorkspace(data, "lumi");
      data.session = { name: user.name, email: user.email, role };
    });
  },
  async loginWithGoogle(credential: string) {
    const response = await fetch("/api/auth/google", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ credential }),
      signal: AbortSignal.timeout(20000),
    });
    const result = await response.json();
    if (!response.ok)
      throw new Error(result.error || "Đăng nhập Google chưa thành công.");
    const identity = result.user as {
      sub: string;
      email: string;
      name: string;
    };
    if (!identity?.sub || !identity.email || !identity.name)
      throw new Error("Thông tin Google chưa hợp lệ.");
    // The server verified the Google identity; this adapter still creates a local demo session.
    // Never link accounts or grant company/admin roles merely because emails match.
    return persist(this.read(), (data) => {
      let account = data.accounts.find(
        (item) => item.googleSub === identity.sub,
      );
      if (account?.status === "Đã khóa")
        throw new Error("Tài khoản này đang bị khóa.");
      if (account?.status === "Đã xóa")
        throw new Error("Tài khoản này đã bị xóa.");
      if (
        data.accounts.some(
          (item) =>
            item.email.toLowerCase() === identity.email.toLowerCase() &&
            item.id !== account?.id,
        )
      ) {
        throw new Error(
          "Email này đã có tài khoản. Hãy đăng nhập bằng phương thức đã đăng ký.",
        );
      }
      if (!account) {
        account = {
          id: uid(),
          name: identity.name,
          email: identity.email,
          googleSub: identity.sub,
          role: "Thành viên",
          status: "Đang hoạt động",
          joined: date(),
        };
        data.accounts.push(account);
      }
      // Keep a display name edited in Aresa on subsequent Google sign-ins.
      account.email = identity.email;
      data.session = {
        name: account.name,
        email: account.email,
        role: "member",
      };
      data.profile.name = account.name;
      selectCompanyWorkspace(data, "lumi");
      data.settings.verified = true;
    });
  },
  async register(
    name: string,
    email: string,
    password: string,
    options?: { role: "member" | "company"; companyName?: string },
  ) {
    const passwordDigest = await digest(password);
    const role = options?.role === "company" ? "company" : "member";
    const companyName = options?.companyName?.trim();
    if (role === "company" && !companyName)
      throw new Error("Hãy nhập tên doanh nghiệp để tạo hồ sơ nhà tuyển dụng.");
    return persist(
      this.read(),
      (data) => {
        if (
          data.accounts.some(
            (a) => a.email.toLowerCase() === email.trim().toLowerCase(),
          )
        )
          throw new Error("Email này đã có tài khoản.");
        let companySlug: string | undefined;
        if (role === "company") {
          rememberActiveCompany(data);
          const base =
            companyName!
              .normalize("NFD")
              .replace(/[\u0300-\u036f]/g, "")
              .replace(/[đĐ]/g, "d")
              .toLowerCase()
              .replace(/[^a-z0-9]+/g, "-")
              .replace(/^-|-$/g, "")
              .slice(0, 48) || "doanh-nghiep";
          do {
            companySlug = `${base}-${uid().slice(0, 8)}`;
          } while (getCompanyProfile(data, companySlug));
          data.company = {
            name: companyName!,
            slug: companySlug,
            industry: "",
            size: "",
            location: "",
            website: "",
            about: "",
            verified: false,
            following: false,
            admins: [
              {
                id: uid(),
                name: name.trim(),
                email: email.trim(),
                role: "Quản trị viên chính",
                status: "Đang hoạt động",
              },
            ],
            chatbot: false,
            botSources: [],
            handoffRule: "",
          };
        } else selectCompanyWorkspace(data, "lumi");
        data.accounts.push({
          id: uid(),
          name: name.trim(),
          email: email.trim(),
          role: role === "company" ? "Quản trị doanh nghiệp" : "Thành viên",
          ...(companySlug ? { companySlug } : {}),
          status: "Đang hoạt động",
          joined: date(),
          passwordDigest,
        });
        if (role === "member") data.profile.name = name.trim();
        data.session = { name: name.trim(), email: email.trim(), role };
        if (role === "member") data.settings.verified = false;
      },
      role === "company",
      "Chưa thể tạo tài khoản doanh nghiệp. Hãy kiểm tra quyền lưu dữ liệu của trình duyệt rồi thử lại.",
    );
  },
  async logout() {
    return persist(this.read(), (data) => {
      data.session = null;
    });
  },
  saveProfile(profile: Partial<Profile>) {
    return this.update((data) => {
      Object.assign(data.profile, profile);
    });
  },
  async saveCompanyProfile(company: Company): Promise<DemoData> {
    const data = this.read();
    if (!data.session) throw new AuthenticationRequiredError();
    if (data.session.role !== "company")
      throw new Error("Bạn cần quyền quản trị doanh nghiệp.");
    const fields = [
      "name",
      "industry",
      "size",
      "location",
      "website",
      "about",
    ] as const;
    const basic = {} as Pick<Company, (typeof fields)[number]>;
    for (const key of fields) {
      if (typeof company[key] !== "string")
        throw new Error("Thông tin doanh nghiệp chưa hợp lệ.");
      basic[key] = company[key].trim();
    }
    if (
      [
        basic.name,
        basic.industry,
        basic.size,
        basic.location,
        basic.about,
      ].some((value) => !value)
    )
      throw new Error(
        "Hãy bổ sung tên, lĩnh vực, quy mô, địa chỉ và giới thiệu doanh nghiệp.",
      );
    if (basic.website) {
      try {
        if (!["https:", "http:"].includes(new URL(basic.website).protocol))
          throw new Error();
      } catch {
        throw new Error("Website cần là đường dẫn http hoặc https hợp lệ.");
      }
    }
    const approved = isCompanyApproved(data);
    return persist(
      data,
      (current) => {
        const slug = current.company.slug;
        const companyRequests = current.requests.filter((request) =>
          isCompanyRequest(request, current.company),
        );
        // Only editable profile fields come from the form. Preserve the current
        // approval, stable slug, administrators and member-follow state.
        Object.assign(current.company, basic);
        if (approved) {
          if (typeof company.chatbot === "boolean")
            current.company.chatbot = company.chatbot;
          if (
            Array.isArray(company.botSources) &&
            company.botSources.every((source) => typeof source === "string")
          )
            current.company.botSources = [...company.botSources];
          if (typeof company.handoffRule === "string")
            current.company.handoffRule = company.handoffRule;
        }
        for (const post of current.posts) {
          if (getPostCompanySlug(post) !== slug) continue;
          post.companySlug = slug;
          post.author = basic.name;
          post.headline = `${basic.industry} · ${basic.location}`;
        }
        for (const job of current.jobs) {
          if (companyOwnsJob(current.company, job)) {
            job.company = basic.name;
            job.companySlug = slug;
          }
        }
        for (const application of current.applications) {
          if (
            companyOwnsApplication(current.company, application, current.jobs)
          ) {
            application.company = basic.name;
            application.companySlug = slug;
          }
        }
        for (const request of companyRequests) {
          request.company = basic.name;
          request.companySlug = slug;
        }
      },
      true,
      "Chưa thể lưu thông tin doanh nghiệp. Hãy kiểm tra quyền lưu dữ liệu của trình duyệt rồi thử lại.",
    );
  },
  async submitCompanyVerification(
    info: CompanyVerificationInfo,
    evidence: string,
  ): Promise<DemoData> {
    const data = this.read();
    if (!data.session) throw new AuthenticationRequiredError();
    if (data.session.role !== "company")
      throw new Error("Bạn cần quyền quản trị doanh nghiệp.");
    const verification = getCompanyVerification(data);
    if (verification.status === "approved")
      throw new Error("Doanh nghiệp đã được duyệt xác minh.");
    if (verification.status === "pending")
      throw new Error(
        "Hồ sơ xác minh đang chờ xét duyệt. Bạn không cần gửi lại.",
      );
    if (!data.company.slug?.trim() || !data.company.name?.trim())
      throw new Error("Không tìm thấy hồ sơ doanh nghiệp để xác minh.");
    const infoError = getVerificationInfoError(info);
    if (infoError) throw new Error(infoError);
    const businessInfo = normalizeVerificationInfo(info);
    if (
      typeof evidence !== "string" ||
      !evidence.trim() ||
      evidence.trim().length > 255 ||
      /[\\/]/.test(evidence) ||
      !/\.(?:pdf|docx)$/i.test(evidence.trim())
    )
      throw new Error(
        "Hãy chọn giấy đăng ký doanh nghiệp định dạng PDF hoặc DOCX.",
      );
    return persist(
      data,
      (current) => {
        current.requests.unshift({
          id: uid(),
          company: current.company.name,
          companySlug: current.company.slug,
          sender: current.session!.name,
          senderEmail: current.session!.email,
          businessInfo: clone(businessInfo),
          kind: "Xác minh",
          tax: businessInfo.taxId,
          date: date(),
          status: "Chờ xét duyệt",
          evidence: evidence.trim(),
        });
        current.company.verified = false;
      },
      true,
      "Chưa thể gửi hồ sơ xác minh. Hãy kiểm tra quyền lưu dữ liệu của trình duyệt rồi thử lại.",
    );
  },
  saveJob(id: string) {
    return this.update((data) => {
      const job = data.jobs.find((j) => j.id === id);
      if (job) job.saved = !job.saved;
    });
  },
  createPost(
    content: string,
    audience: string,
    image?: string,
    editId?: string,
  ) {
    return this.update((data) => {
      if (data.session?.role !== "member")
        throw new Error("Hãy đăng bài trong khu vực dành cho doanh nghiệp.");
      if (!content.trim())
        throw new Error("Hãy viết một vài dòng trước khi đăng.");
      if (editId) {
        const post = data.posts.find(
          (p) => p.id === editId && p.own && p.authorType !== "company",
        );
        if (!post) throw new Error("Bạn không thể sửa bài viết này.");
        post.content = content;
        post.audience = audience;
        if (image) post.image = image;
      } else
        data.posts.unshift({
          id: uid(),
          author: data.session?.name ?? data.profile.name,
          authorType: "person",
          headline: data.profile.headline,
          initials: "MA",
          color: "blue",
          content,
          audience,
          image,
          time: "Vừa xong",
          likes: 0,
          liked: false,
          saved: false,
          own: true,
          comments: [],
        });
      data.drafts.post = "";
    });
  },
  async saveCompanyPost(
    content: string,
    images: NonNullable<Post["images"]> = [],
    editId?: string,
  ) {
    const data = this.read();
    requireApprovedCompany(data);
    return persist(
      data,
      (current) => {
        if (current.session?.role !== "company")
          throw new Error(
            "Chỉ nhà tuyển dụng mới có thể đăng bài cho doanh nghiệp.",
          );
        if (
          typeof current.company.slug !== "string" ||
          !current.company.slug.trim()
        )
          throw new Error(
            "Thông tin doanh nghiệp chưa hợp lệ. Vui lòng cập nhật trang doanh nghiệp.",
          );
        const text = content.trim();
        if (!text || text.length > 5000)
          throw new Error("Nội dung bài viết cần từ 1 đến 5.000 ký tự.");
        if (!Array.isArray(images) || images.length > 4)
          throw new Error("Mỗi bài viết được đính kèm tối đa 4 ảnh.");
        const photos = images.map((image, index) => {
          if (
            !image ||
            typeof image.src !== "string" ||
            !validCompanyImageSource(image.src)
          ) {
            throw new Error(
              "Ảnh chưa hợp lệ. Hãy chọn ảnh PNG, JPG hoặc WEBP.",
            );
          }
          return {
            src: image.src,
            alt:
              (typeof image.alt === "string"
                ? image.alt.trim().slice(0, 180)
                : "") ||
              `Ảnh ${index + 1} trong bài viết của ${current.company.name}`,
          };
        });
        if (
          photos.reduce((total, image) => total + image.src.length, 0) >
          2 * 1024 * 1024
        )
          throw new Error(
            "Tổng dung lượng ảnh quá lớn. Hãy giảm số ảnh rồi thử lại.",
          );
        const media = {
          image: photos[0]?.src,
          imageAlt: photos[0]?.alt,
          images: photos,
        };
        if (editId) {
          const post = current.posts.find((post) => post.id === editId);
          if (!post || !canManageCompanyPost(current, post))
            throw new Error("Bạn không có quyền chỉnh sửa bài viết này.");
          Object.assign(post, {
            content: text,
            author: current.company.name,
            authorType: "company",
            companySlug: current.company.slug,
            headline: `${current.company.industry} · ${current.company.location}`,
            audience: "Công khai",
            own: false,
            ...media,
          });
        } else {
          current.posts.unshift({
            id: uid(),
            author: current.company.name,
            authorType: "company",
            companySlug: current.company.slug,
            headline: `${current.company.industry} · ${current.company.location}`,
            initials: current.company.name
              .split(" ")
              .slice(0, 2)
              .map((part) => part[0])
              .join(""),
            color: "blue",
            content: text,
            audience: "Công khai",
            ...media,
            time: "Vừa xong",
            likes: 0,
            liked: false,
            saved: false,
            comments: [],
          });
        }
      },
      true,
    );
  },
  async deleteCompanyPost(id: string) {
    const data = this.read();
    requireApprovedCompany(data);
    return persist(
      data,
      (current) => {
        const post = current.posts.find((post) => post.id === id);
        if (!post || !canManageCompanyPost(current, post))
          throw new Error("Bạn không có quyền xóa bài viết này.");
        current.posts = current.posts.filter((post) => post.id !== id);
      },
      true,
    );
  },
  postAction(id: string, action: "like" | "save" | "delete" | "hide") {
    return this.update((data) => {
      const post = data.posts.find((p) => p.id === id);
      if (!post) return;
      if (action === "like") {
        post.liked = !post.liked;
        post.likes += post.liked ? 1 : -1;
      }
      if (action === "save") post.saved = !post.saved;
      if (
        action === "delete" &&
        (data.session?.role !== "member" ||
          !post.own ||
          post.authorType === "company")
      )
        throw new Error("Bạn chỉ có thể xóa bài của mình.");
      if (action === "delete" || action === "hide")
        data.posts = data.posts.filter((p) => p.id !== id);
    });
  },
  comment(id: string, content: string) {
    return this.update((data) => {
      if (!content.trim()) return;
      data.posts
        .find((p) => p.id === id)
        ?.comments.push({
          id: uid(),
          author: data.session?.name ?? data.profile.name,
          content: content.trim(),
        });
    });
  },
  connect(id: string, action: "send" | "accept" | "remove" | "follow") {
    return this.update((data) => {
      const person = data.people.find((p) => p.id === id);
      if (!person) return;
      if (action === "follow") person.followed = !person.followed;
      else
        person.relation =
          action === "accept"
            ? "connected"
            : action === "send"
              ? "sent"
              : "suggested";
    });
  },
  apply(
    jobId: string,
    cv: string,
    answers: string[],
    details: ApplicationDetails,
  ) {
    return this.update((data) => {
      const job = data.jobs.find((j) => j.id === jobId);
      if (data.session?.role !== "member")
        throw new Error("Chỉ tài khoản ứng viên được ứng tuyển.");
      if (!job || job.status !== "Đang tuyển" || deadlineExpired(job.deadline))
        throw new Error("Tin này đã dừng nhận hồ sơ.");
      if (
        data.applications.some(
          (a) => a.jobId === jobId && candidateOwnsApplication(data.session, a),
        )
      )
        throw new Error("Bạn đã ứng tuyển công việc này.");
      if (!cv || job.questions.some((_, i) => !answers[i]?.trim()))
        throw new Error("Hãy bổ sung CV và trả lời đủ câu hỏi.");
      const detailsError = getApplicationDetailsError(details);
      if (detailsError) throw new Error(detailsError);
      const snapshot: ApplicationDetails = {
        fullName: details.fullName.trim(),
        phone: details.phone.trim(),
        preferredLocations: details.preferredLocations.map((location) =>
          location.trim(),
        ),
        experience: details.experience.trim(),
        noForeignLanguages: details.noForeignLanguages,
        languages: details.noForeignLanguages
          ? []
          : details.languages.map((entry) => ({
              language: entry.language.trim(),
              level: entry.level.trim(),
            })),
        coverLetter: details.coverLetter.trim(),
        consent: details.consent,
      };
      data.applications.unshift({
        id: uid(),
        companySlug: getJobCompanySlug(job),
        jobId,
        jobTitle: job.title,
        company: job.company,
        name: snapshot.fullName,
        headline: data.profile.headline,
        email: data.session?.email ?? "",
        stage: "Mới",
        score: job.match,
        date: date(),
        cv,
        answers,
        details: snapshot,
        notes: [],
        assignee: "Chưa phân công",
        mine: true,
        history: [`${date()} · Đã nộp hồ sơ`],
      });
      data.notifications.unshift({
        id: uid(),
        title: "Đã lưu hồ sơ ứng tuyển",
        recipientEmail: data.session.email.trim().toLowerCase(),
        content: `${job.title} tại ${job.company}`,
        time: "Vừa xong",
        read: false,
        href: "/applications",
        type: "job",
      });
    });
  },
  sendMessage(id: string, content: string) {
    return this.update((data) => {
      const thread = data.conversations.find((c) => c.id === id);
      if (!thread || !content.trim()) return;
      if (
        data.session?.role === "company" &&
        !companyOwnsConversation(data.company, thread)
      )
        throw new Error(
          "Bạn chỉ có thể nhắn trong hộp thư của doanh nghiệp mình.",
        );
      if (data.session?.role === "member" && thread.business)
        throw new Error("Cuộc trò chuyện này thuộc hộp thư doanh nghiệp.");
      if (thread.request)
        throw new Error("Hãy chấp nhận yêu cầu trước khi trả lời.");
      thread.messages.push({
        id: uid(),
        content: content.trim(),
        own: true,
        time: new Date().toLocaleTimeString("vi-VN", {
          hour: "2-digit",
          minute: "2-digit",
        }),
      });
    });
  },
  upsertJob(job: Job) {
    return this.update((data) => {
      if (data.session?.role !== "company")
        throw new Error("Bạn cần quyền quản trị doanh nghiệp.");
      if (!job.title.trim())
        throw new Error("Vui lòng nhập chức danh tuyển dụng.");
      deadlineISO(job.deadline);
      const index = data.jobs.findIndex((j) => j.id === job.id);
      if (index >= 0 && !companyOwnsJob(data.company, data.jobs[index]))
        throw new Error(
          "Bạn không có quyền chỉnh sửa tin tuyển dụng của doanh nghiệp khác.",
        );
      if (index >= 0 && ["Đã đóng", "Đã xóa"].includes(data.jobs[index].status))
        throw new Error(
          "Tin đã đóng. Hãy dùng Gia hạn thời gian hoặc Đăng tuyển lại.",
        );
      const postedAt =
        (index >= 0 ? data.jobs[index].postedAt : undefined) ??
        (job.status === "Đang tuyển" ? new Date().toISOString() : undefined);
      const ownedJob = {
        ...job,
        title: job.title.trim(),
        company: data.company.name,
        companySlug: data.company.slug,
        postedAt,
        owned: true,
      };
      if (index >= 0) data.jobs[index] = ownedJob;
      else data.jobs.unshift({ ...ownedJob, id: uid() });
    });
  },
  renewJob(id: string, deadline: string) {
    return this.update((data) => {
      const job = closedOwnedJob(data, id);
      if (Date.parse(deadlineISO(deadline)) <= deadlineTime(job.deadline))
        throw new Error("Hạn mới phải sau hạn tuyển dụng cũ.");
      job.deadline = deadline;
      job.status = "Đang tuyển";
    });
  },
  repostJob(id: string, deadline: string) {
    return this.update((data) => {
      const job = closedOwnedJob(data, id);
      deadlineISO(deadline);
      data.jobs.unshift({
        ...clone(job),
        id: uid(),
        deadline,
        status: "Đang tuyển",
        saved: false,
        postedAt: new Date().toISOString(),
      });
    });
  },
  deleteJob(id: string) {
    return this.update((data) => {
      closedOwnedJob(data, id).status = "Đã xóa";
    });
  },
  updateApplication(
    id: string,
    stage: string,
    assignee: string,
    note?: string,
  ) {
    return this.update((data) => {
      if (data.session?.role !== "company")
        throw new Error("Bạn cần quyền quản trị doanh nghiệp.");
      const item = data.applications.find((a) => a.id === id);
      if (!item) return;
      if (!companyOwnsApplication(data.company, item, data.jobs))
        throw new Error(
          "Bạn không có quyền thay đổi hồ sơ ứng viên của doanh nghiệp khác.",
        );
      if (stage !== item.stage) item.history.push(`${date()} · ${stage}`);
      item.stage = stage;
      item.assignee = assignee;
      if (note?.trim()) item.notes.push(note.trim());
    });
  },
  sendInterviewInvitation(
    applicationId: string,
    input: InterviewInvitationInput,
  ) {
    return this.update(
      (data) => {
        requireApprovedCompany(data);
        const application = data.applications.find(
          (item) => item.id === applicationId,
        );
        if (
          !application ||
          !companyOwnsApplication(data.company, application, data.jobs)
        )
          throw new Error(
            "Không tìm thấy hồ sơ ứng viên thuộc doanh nghiệp của bạn.",
          );
        if (!["Mới", "Đang xem xét", "Phỏng vấn"].includes(application.stage))
          throw new Error(
            "Hồ sơ đã có kết quả cuối cùng hoặc đã rút, không thể gửi thư mời phỏng vấn.",
          );
        const recipientEmail = application.email.trim().toLowerCase();
        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(recipientEmail))
          throw new Error("Hồ sơ chưa có địa chỉ email ứng viên hợp lệ.");
        const invalid = getInterviewInvitationError(input);
        if (invalid) throw new Error(invalid);
        const invitation = {
          subject: input.subject.trim(),
          startsAt: new Date(input.startsAt).toISOString(),
          format: input.format,
          location: input.format === "onsite" ? input.location.trim() : "",
          meetingUrl: input.format === "online" ? input.meetingUrl.trim() : "",
          contact: input.contact.trim(),
          message: input.message.trim(),
          attachment: {
            name: input.attachment.name.trim(),
            mimeType: input.attachment.mimeType,
            size: input.attachment.size,
            dataUrl: input.attachment.dataUrl,
          },
          applicationId: application.id,
          jobId: application.jobId,
          jobTitle: application.jobTitle,
          company: data.company.name,
          candidateName: application.name,
          sentAt: new Date().toISOString(),
        };
        if (application.stage !== "Phỏng vấn") {
          application.stage = "Phỏng vấn";
          application.history.push(`${date()} · Phỏng vấn`);
        }
        const notificationId = uid();
        data.notifications.unshift({
          id: notificationId,
          title: invitation.subject,
          content: `${invitation.company} mời bạn phỏng vấn vị trí ${invitation.jobTitle}.`,
          time: "Vừa xong",
          read: false,
          href: `/notifications?invitation=${notificationId}`,
          type: "job",
          recipientEmail,
          interviewInvitation: invitation,
        });
        application.history.push(
          `${date()} · Đã gửi thư mời phỏng vấn tới ${recipientEmail}`,
        );
      },
      {
        requirePersistence: true,
        persistenceError:
          "Chưa thể lưu thư mời phỏng vấn. Hãy kiểm tra dung lượng lưu trữ của trình duyệt rồi thử lại.",
      },
    );
  },
  notificationAction(id: string, action: "read" | "remove" | "read-all") {
    return this.update((data) => {
      const belongs = (notice: DemoData["notifications"][number]) =>
        noticeBelongsToSession(notice, data.session);
      if (action === "read-all") {
        data.notifications.filter(belongs).forEach((notice) => {
          notice.read = true;
        });
        return;
      }
      const notice = data.notifications.find(
        (item) => item.id === id && belongs(item),
      );
      if (!notice)
        throw new Error("Không tìm thấy thông báo của tài khoản này.");
      if (action === "read") notice.read = true;
      else
        data.notifications = data.notifications.filter(
          (item) => item.id !== notice.id,
        );
    });
  },
  moderate(
    kind: "account" | "report" | "request",
    id: string,
    decision: string,
    reason: string,
  ) {
    return this.update(
      (data) => {
        if (data.session?.role !== "admin")
          throw new Error("Bạn cần quyền quản trị hệ thống.");
        if (
          ["Đã khóa", "Đã gỡ", "Đã từ chối"].includes(decision) &&
          !reason.trim()
        )
          throw new Error("Vui lòng nhập lý do xử lý.");
        if (kind === "account") {
          const item = data.accounts.find((a) => a.id === id);
          if (!item || item.status === "Đã xóa")
            throw new Error("Không tìm thấy tài khoản cần xử lý.");
          if (
            item.role === "Quản trị hệ thống" ||
            item.email.toLowerCase() === data.session.email.toLowerCase()
          )
            throw new Error("Không thể xử lý tài khoản quản trị hệ thống.");
          if (!["Đã khóa", "Đang hoạt động", "Đã xóa"].includes(decision))
            throw new Error("Thao tác tài khoản không hợp lệ.");
          if (!reason.trim()) throw new Error("Vui lòng nhập lý do xử lý.");
          // Keep a tombstone so seed migrations cannot recreate deleted accounts.
          item.status = decision;
          item.reason = reason.trim();
        }
        if (kind === "report") {
          const item = data.reports.find((a) => a.id === id);
          if (item) {
            if (item.status !== "Chờ xử lý")
              throw new Error("Báo cáo đã được xử lý.");
            item.status = decision;
            item.resolution = reason;
            if (decision === "Đã gỡ" && item.targetId) {
              if (item.type === "Bài viết")
                data.posts = data.posts.filter((p) => p.id !== item.targetId);
              if (item.type === "Tin tuyển dụng") {
                const job = data.jobs.find((j) => j.id === item.targetId);
                if (job) job.status = "Đã đóng";
              }
            }
          }
        }
        if (kind === "request") {
          if (!["Đã phê duyệt", "Đã từ chối"].includes(decision))
            throw new Error("Kết quả xét duyệt chưa hợp lệ.");
          const item = data.requests.find((a) => a.id === id);
          if (!item) throw new Error("Không tìm thấy yêu cầu cần xét duyệt.");
          if (item.status !== "Chờ xét duyệt")
            throw new Error("Yêu cầu đã được xử lý.");
          const requestCompany = item.companySlug
            ? getCompanyProfile(data, item.companySlug)
            : [data.company, ...(data.companyProfiles ?? [])].find((company) =>
                isCompanyRequest(item, company),
              );
          if (item.kind === "Xác minh") {
            const latest = requestCompany
              ? getCompanyVerification({
                  company: requestCompany,
                  requests: data.requests,
                }).request
              : data.requests.find(
                  (candidate) =>
                    candidate.kind === "Xác minh" &&
                    (candidate.companySlug && item.companySlug
                      ? candidate.companySlug === item.companySlug
                      : candidate.company.trim().toLowerCase() ===
                        item.company.trim().toLowerCase()),
                );
            if (latest?.id !== item.id)
              throw new Error(
                "Doanh nghiệp đã gửi hồ sơ xác minh mới hơn. Hãy xét duyệt hồ sơ mới nhất.",
              );
          }
          item.status = decision;
          item.reason = reason.trim();
          item.reviewedAt = new Date().toISOString();
          item.reviewedBy = data.session.email;
          if (requestCompany && item.kind === "Xác minh")
            requestCompany.verified = decision === "Đã phê duyệt";
        }
        data.audit.unshift(
          `${date()} · ${decision} · ${id}${reason ? ` · ${reason}` : ""}`,
        );
      },
      kind === "request" || kind === "account"
        ? {
            requirePersistence: true,
            persistenceError:
              kind === "account"
                ? "Chưa thể lưu thay đổi tài khoản. Hãy kiểm tra quyền lưu dữ liệu của trình duyệt rồi thử lại."
                : "Chưa thể lưu kết quả xét duyệt. Hãy kiểm tra quyền lưu dữ liệu của trình duyệt rồi thử lại.",
          }
        : undefined,
    );
  },
};
let memory: DemoData | null = null;

export type LocalService = typeof localService;
export const service: LocalService = apiMode
  ? createBackendService(localService)
  : localService;

export function validateFile(
  file: File,
  kind: "cv" | "image" | "document" = "cv",
) {
  const max = kind === "image" ? 2 : kind === "document" ? 10 : 5;
  const ext = file.name.split(".").pop()?.toLowerCase();
  const allowed =
    kind === "image"
      ? ["png", "jpg", "jpeg", "webp"]
      : kind === "document"
        ? ["pdf", "docx", "txt"]
        : ["pdf", "docx"];
  if (!ext || !allowed.includes(ext))
    throw new Error(`Định dạng hỗ trợ: ${allowed.join(", ")}.`);
  if (file.size > max * 1024 * 1024)
    throw new Error(`Dung lượng tối đa ${max} MB.`);
}
export function downloadText(
  name: string,
  content: string,
  mime = "text/plain;charset=utf-8",
) {
  const url = URL.createObjectURL(new Blob([content], { type: mime }));
  const a = document.createElement("a");
  a.href = url;
  a.download = name;
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
