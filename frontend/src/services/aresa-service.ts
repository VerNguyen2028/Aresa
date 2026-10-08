import { initialData } from "@/lib/seed";
import type { DemoData, Role, Job, Profile } from "@/types";

const KEY = "aresa.frontend.v1";
const clone = <T>(value: T): T => structuredClone(value);
const uid = () => crypto.randomUUID();
const date = () => new Date().toLocaleDateString("vi-VN");
export class AuthenticationRequiredError extends Error {
  constructor() {
    super("Đăng nhập để tiếp tục thao tác này.");
    this.name = "AuthenticationRequiredError";
  }
}

function persist(data: DemoData, change: (data: DemoData) => void): DemoData {
  change(data);
  memory = clone(data);
  try {
    localStorage.setItem(KEY, JSON.stringify(data));
  } catch {
    /* Private mode / storage limit: keep this session usable. */
  }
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
export const service = {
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
          for (const job of data.jobs) {
            const seed = initialData.jobs.find((item) => item.id === job.id);
            if (seed) {
              job.postedAt ??= seed.postedAt;
              job.featured ??= seed.featured;
            }
          }
          return data;
        }
      }
    } catch {
      /* Unavailable browser storage: use an in-memory preview. */
    }
    return clone(memory ?? initialData);
  },
  async update(change: (data: DemoData) => void): Promise<DemoData> {
    const data = this.read();
    if (!data.session) throw new AuthenticationRequiredError();
    return persist(data, change);
  },
  async reset() {
    memory = clone(initialData);
    try {
      localStorage.removeItem(KEY);
    } catch {}
    return clone(initialData);
  },
  async login(email: string, password: string) {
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
      const role: Role =
        user.role === "Quản trị hệ thống"
          ? "admin"
          : user.role === "Quản trị doanh nghiệp"
            ? "company"
            : "member";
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
      account.name = identity.name;
      account.email = identity.email;
      data.session = {
        name: account.name,
        email: account.email,
        role: "member",
      };
      data.profile.name = account.name;
      data.settings.verified = true;
    });
  },
  async register(name: string, email: string, password: string) {
    const passwordDigest = await digest(password);
    return persist(this.read(), (data) => {
      if (
        data.accounts.some((a) => a.email.toLowerCase() === email.toLowerCase())
      )
        throw new Error("Email này đã có hồ sơ trải nghiệm.");
      data.accounts.push({
        id: uid(),
        name,
        email,
        role: "Thành viên",
        status: "Đang hoạt động",
        joined: date(),
        passwordDigest,
      });
      data.profile.name = name;
      data.session = { name, email, role: "member" };
      data.settings.verified = false;
    });
  },
  async logout() {
    return persist(this.read(), (data) => {
      data.session = null;
    });
  },
  saveProfile(profile: Partial<Profile>) {
    return this.update((data) => {
      Object.assign(data.profile, profile);
      if (profile.name && data.session?.role === "member")
        data.session.name = profile.name;
    });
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
      if (!content.trim())
        throw new Error("Hãy viết một vài dòng trước khi đăng.");
      if (editId) {
        const post = data.posts.find((p) => p.id === editId && p.own);
        if (!post) throw new Error("Bạn không thể sửa bài viết này.");
        post.content = content;
        post.audience = audience;
        if (image) post.image = image;
      } else
        data.posts.unshift({
          id: uid(),
          author: data.session?.name ?? data.profile.name,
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
  postAction(id: string, action: "like" | "save" | "delete" | "hide") {
    return this.update((data) => {
      const post = data.posts.find((p) => p.id === id);
      if (!post) return;
      if (action === "like") {
        post.liked = !post.liked;
        post.likes += post.liked ? 1 : -1;
      }
      if (action === "save") post.saved = !post.saved;
      if (action === "delete" && !post.own)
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
  apply(jobId: string, cv: string, answers: string[]) {
    return this.update((data) => {
      const job = data.jobs.find((j) => j.id === jobId);
      if (
        !job ||
        job.status !== "Đang tuyển" ||
        new Date(job.deadline + "T23:59:59") < new Date()
      )
        throw new Error("Tin này đã dừng nhận hồ sơ.");
      if (data.applications.some((a) => a.jobId === jobId && a.mine))
        throw new Error("Bạn đã ứng tuyển công việc này.");
      if (!cv || job.questions.some((_, i) => !answers[i]?.trim()))
        throw new Error("Hãy bổ sung CV và trả lời đủ câu hỏi.");
      data.applications.unshift({
        id: uid(),
        jobId,
        jobTitle: job.title,
        company: job.company,
        name: data.profile.name,
        headline: data.profile.headline,
        email: data.session?.email ?? "",
        stage: "Mới",
        score: job.match,
        date: date(),
        cv,
        answers,
        notes: [],
        assignee: "Chưa phân công",
        mine: true,
        history: [`${date()} · Đã nộp hồ sơ`],
      });
      data.notifications.unshift({
        id: uid(),
        title: "Đã lưu hồ sơ ứng tuyển",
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
      const index = data.jobs.findIndex((j) => j.id === job.id && j.owned);
      const postedAt =
        (index >= 0 ? data.jobs[index].postedAt : undefined) ??
        (job.status === "Đang tuyển" ? new Date().toISOString() : undefined);
      if (index >= 0) data.jobs[index] = { ...job, postedAt };
      else data.jobs.unshift({ ...job, postedAt, id: uid(), owned: true });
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
      const item = data.applications.find(
        (a) => a.id === id && a.company === data.company.name,
      );
      if (!item) return;
      if (stage !== item.stage) item.history.push(`${date()} · ${stage}`);
      item.stage = stage;
      item.assignee = assignee;
      if (note?.trim()) item.notes.push(note.trim());
    });
  },
  moderate(
    kind: "account" | "report" | "request",
    id: string,
    decision: string,
    reason: string,
  ) {
    return this.update((data) => {
      if (data.session?.role !== "admin")
        throw new Error("Bạn cần quyền quản trị hệ thống.");
      if (
        ["Đã khóa", "Đã gỡ", "Đã từ chối"].includes(decision) &&
        !reason.trim()
      )
        throw new Error("Vui lòng nhập lý do xử lý.");
      if (kind === "account") {
        const item = data.accounts.find((a) => a.id === id);
        if (item) {
          if (item.email === data.session.email)
            throw new Error("Không thể khóa tài khoản đang sử dụng.");
          item.status = decision;
          item.reason = reason;
        }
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
        const item = data.requests.find((a) => a.id === id);
        if (item) {
          if (item.status !== "Chờ xét duyệt")
            throw new Error("Yêu cầu đã được xử lý.");
          item.status = decision;
          item.reason = reason;
          if (
            item.company === data.company.name &&
            item.kind === "Xác minh" &&
            decision === "Đã phê duyệt"
          )
            data.company.verified = true;
        }
      }
      data.audit.unshift(
        `${date()} · ${decision} · ${id}${reason ? ` · ${reason}` : ""}`,
      );
    });
  },
};
let memory: DemoData | null = null;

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
