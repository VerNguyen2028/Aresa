import { initialData } from "@/lib/seed";
import { jsonRequest } from "./backend-api";
import type { DemoData, Role } from "@/types";
import { profileApi, type OwnProfile } from "./profile-api";
import type { LocalService } from "./aresa-service";

type Identity = { id: string; name: string; email: string; emailVerified: boolean; roles: Role[] };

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
  state.profile.about = profile?.about ?? "";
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
    const role = user.roles.includes("admin")
      ? "admin"
      : user.roles.includes("company")
        ? "company"
        : "member";
    state.session = { name: user.name, email: user.email, role, accountId: user.id };
    state.settings.verified = user.emailVerified;
    state.profile.name = user.name;
  }
  return structuredClone(state);
}

export async function initializeBackend() {
  const response = await jsonRequest<{ user: Identity | null }>(
    "/api/auth/backend",
  );
  return receive(response.user);
}

export function createBackendService(local: LocalService): LocalService {
  const unavailable = async (): Promise<DemoData> => {
    throw new Error("Chức năng này chưa có API trong ba service đã kết nối.");
  };
  return {
    ...local,
    read: () =>
      typeof window === "undefined" ? emptyData() : structuredClone(state),
    update: unavailable,
    reset: unavailable,
    async login(email, password, entry) {
      const response = await jsonRequest<{ user: Identity }>(
        "/api/auth/backend",
        {
          method: "POST",
          body: JSON.stringify({
            email: email.trim(),
            password,
            ...(entry ? { entry } : {}),
          }),
        },
      );
      return receive(response.user);
    },
    loginWithGoogle: async () => {
      throw new Error(
        "Đăng nhập Google chưa được kết nối với dịch vụ tài khoản.",
      );
    },
    async register(name, email, password, options) {
      const response = await jsonRequest<{ user: Identity }>(
        "/api/auth/backend",
        {
          method: "PUT",
          body: JSON.stringify({
            name: name.trim(),
            email: email.trim(),
            password,
            role: options?.role === "company" ? "company" : "member",
          }),
        },
      );
      return receive(response.user);
    },
    async logout() {
      await jsonRequest("/api/auth/backend", { method: "DELETE" });
      return receive(null);
    },
    async saveProfile(profile) {
      const current = state;
      const saved = await profileApi.save({
        displayName: profile.name?.trim() ?? "",
        headline: profile.headline?.trim() || null,
        location: profile.location?.trim() || null,
        ...(typeof profile.about === "string" && profile.about !== current.profile.about
          ? { about: profile.about.trim() }
          : {}),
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
