import { initialData } from "@/lib/seed";
import {
  jsonRequest,
  setCachedCsrfToken,
  setCurrentAccountId,
} from "./backend-api";
import type { DemoData, Role } from "@/types";
import { profileApi, type OwnProfile } from "./profile-api";
import type { LocalService } from "./aresa-service";

type Identity = { id: string; name: string; email: string; roles: Role[] };
type IamSessionResponse = {
  authenticated?: boolean;
  locked?: boolean;
  subject?: string | null;
  appUserId?: string | null;
  email?: string | null;
  name?: string | null;
  preferredUsername?: string | null;
  roles?: unknown;
  appRoles?: unknown;
  csrfToken?: string | null;
};

function mapRoles(raw: unknown): Role[] {
  if (!Array.isArray(raw)) return ["member"];
  const mapped: Role[] = [];
  for (const item of raw) {
    if (typeof item !== "string") continue;
    const normalized = item.replace(/^ROLE_/i, "").trim().toUpperCase();
    const role: Role | null =
      normalized === "ADMIN"
        ? "admin"
        : normalized === "COMPANY" || normalized === "EMPLOYER"
          ? "company"
          : normalized === "USER" || normalized === "MEMBER"
            ? "member"
            : null;
    if (role && !mapped.includes(role)) mapped.push(role);
  }
  return mapped.length > 0 ? mapped : ["member"];
}

function emptyData(): DemoData {
  const data = structuredClone(initialData);
  data.session = null;
  data.profile = {
    name: "",
    headline: "",
    location: "",
    about: "",
    school: "",
    company: "",
    skills: [],
    experience: "",
    certificate: "",
    cv: null,
    openToWork: false,
    desiredRole: "",
    salary: "",
    workMode: "",
    visibility: "",
  };
  data.company = {
    name: "",
    slug: "",
    industry: "",
    size: "",
    location: "",
    website: "",
    about: "",
    verified: false,
    following: false,
    admins: [],
    chatbot: false,
    botSources: [],
    handoffRule: "",
  };
  data.posts = [];
  data.jobs = [];
  data.applications = [];
  data.people = [];
  data.conversations = [];
  data.notifications = [];
  data.companyProfiles = [];
  data.reports = [];
  data.requests = [];
  data.accounts = [];
  data.audit = [];
  data.settings = {};
  data.drafts = { post: "", cv: "" };
  return data;
}

let state = emptyData();
let profileVersion = -1;

function receiveProfile(profile: OwnProfile | null) {
  profileVersion = profile?.version ?? -1;
  state.profile.name = profile?.displayName ?? state.session?.name ?? "";
  state.profile.headline = profile?.headline ?? "";
  state.profile.location = profile?.location ?? "";
  return structuredClone(state);
}

export async function loadBackendProfile() {
  const current = state;
  const profile = await profileApi.get();
  return state === current ? receiveProfile(profile) : structuredClone(state);
}

function receive(user: Identity | null): DemoData {
  state = emptyData();
  profileVersion = -1;
  if (user) {
    const roles = mapRoles(user.roles);
    const role = roles.includes("admin")
      ? "admin"
      : roles.includes("company")
        ? "company"
        : "member";
    state.session = { name: user.name, email: user.email, role };
    state.profile.name = user.name;
    setCurrentAccountId(user.id);
  } else {
    setCurrentAccountId(null);
  }
  return structuredClone(state);
}

async function refreshCsrfFromSession(): Promise<void> {
  try {
    const session = await jsonRequest<IamSessionResponse>("/api/session");
    if (session.csrfToken) {
      setCachedCsrfToken(session.csrfToken);
    }
  } catch {
    // Non-fatal: browser cookie XSRF-TOKEN remains usable if present.
  }
}

export async function initializeBackend() {
  const session = await jsonRequest<IamSessionResponse>("/api/session");
  setCachedCsrfToken(session.csrfToken ?? null);
  if (!session.authenticated) {
    return receive(null);
  }
  const email = session.email?.trim() || "";
  const name =
    session.name?.trim() ||
    session.preferredUsername?.trim() ||
    email.split("@")[0] ||
    "Aresa";
  return receive({
    id: session.appUserId || session.subject || "",
    name,
    email,
    roles: mapRoles(session.appRoles ?? session.roles),
  });
}

export function createBackendService(local: LocalService): LocalService {
  const unavailable = async (): Promise<DemoData> => {
    throw new Error("Chức năng này chưa có API trong các service đã kết nối.");
  };
  return {
    ...local,
    read: () =>
      typeof window === "undefined" ? emptyData() : structuredClone(state),
    update: unavailable,
    reset: unavailable,
    async login(email, password, entry) {
      const response = await jsonRequest<{
        user: { id: string; name: string; email: string; roles: unknown };
      }>("/svc/iam/api/v1/auth/login", {
        method: "POST",
        body: JSON.stringify({
          email: email.trim(),
          password,
          ...(entry ? { entry } : {}),
        }),
      });
      await refreshCsrfFromSession();
      return receive({
        id: response.user.id,
        name: response.user.name,
        email: response.user.email,
        roles: mapRoles(response.user.roles),
      });
    },
    loginWithGoogle: async () => {
      throw new Error("Vui lòng sử dụng nút Tiếp tục với Google để đăng nhập.");
    },
    register: async () => {
      throw new Error(
        "Đăng ký trực tiếp bằng email và mật khẩu hiện chưa mở. Vui lòng nhấn 'Tiếp tục với Google' bên dưới để tạo tài khoản.",
      );
    },
    async logout() {
      await jsonRequest("/api/logout", { method: "POST", body: "{}" });
      setCachedCsrfToken(null);
      return receive(null);
    },
    async saveProfile(profile) {
      const current = state;
      const saved = await profileApi.save({
        displayName: profile.name?.trim() ?? "",
        headline: profile.headline?.trim() || null,
        location: profile.location?.trim() || null,
        expectedVersion: profileVersion,
      });
      return state === current ? receiveProfile(saved) : structuredClone(state);
    },
    saveCompanyProfile: unavailable,
    submitCompanyVerification: unavailable,
    saveJob: unavailable,
    createPost: unavailable,
    saveCompanyPost: unavailable,
    deleteCompanyPost: unavailable,
    postAction: unavailable,
    comment: unavailable,
    connect: unavailable,
    apply: unavailable,
    sendMessage: unavailable,
    upsertJob: unavailable,
    renewJob: unavailable,
    repostJob: unavailable,
    deleteJob: unavailable,
    updateApplication: unavailable,
    sendInterviewInvitation: unavailable,
    notificationAction: unavailable,
    moderate: unavailable,
  };
}
