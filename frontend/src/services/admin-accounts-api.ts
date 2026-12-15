import { jsonRequest } from "./backend-api";
import type { Account } from "@/types";

type IamAccount = {
  id: string;
  email: string | null;
  displayName: string | null;
  joinedAt: string;
  status: "ACTIVE" | "LOCKED" | "INACTIVE";
  type: "MEMBER" | "COMPANY";
  reason: string | null;
  version: number;
};

export type ManagedAccount = Account & { version: number };
export type AccountPage = { items: ManagedAccount[]; hasNext: boolean };

const path = "/api/iam/admin/accounts";
const statuses = {
  "Tất cả": "",
  "Đang hoạt động": "ACTIVE",
  "Đã khóa": "LOCKED",
  "Ngừng hoạt động": "INACTIVE",
};
const statusLabels = {
  ACTIVE: "Đang hoạt động",
  LOCKED: "Đã khóa",
  INACTIVE: "Ngừng hoạt động",
};

function display(account: IamAccount): ManagedAccount {
  return {
    id: account.id,
    name: account.displayName || account.email || account.id,
    email: account.email ?? "",
    role: account.type === "COMPANY" ? "Quản trị doanh nghiệp" : "Thành viên",
    status: statusLabels[account.status],
    joined: new Date(account.joinedAt).toLocaleDateString("vi-VN"),
    reason: account.reason ?? undefined,
    version: account.version,
  };
}

export const adminAccountsApi = {
  summary: (signal: AbortSignal) =>
    jsonRequest<{ members: number; companies: number; locked: number }>(`${path}?summary=1`, { signal }),
  async list(
    group: string,
    status: string,
    q: string,
    page: number,
    signal: AbortSignal,
  ): Promise<AccountPage> {
    const params = new URLSearchParams({
      type: group === "Quản trị doanh nghiệp" ? "COMPANY" : "MEMBER",
      status: statuses[status as keyof typeof statuses] ?? "",
      q: q.trim(),
      page: String(page),
    });
    const result = await jsonRequest<{ items: IamAccount[]; hasNext: boolean }>(
      `${path}?${params}`,
      { signal },
    );
    return { items: result.items.map(display), hasNext: result.hasNext };
  },
  async detail(id: string, signal: AbortSignal) {
    return display(
      await jsonRequest<IamAccount>(`${path}?id=${encodeURIComponent(id)}`, {
        signal,
      }),
    );
  },
  decide(account: ManagedAccount, decision: string, reason: string) {
    const action =
      decision === "Đã xóa"
        ? "DELETE"
        : decision === "Đã khóa"
          ? "LOCK"
          : "UNLOCK";
    return jsonRequest<void>(`${path}?id=${encodeURIComponent(account.id)}`, {
      method: "PATCH",
      body: JSON.stringify({
        action,
        version: account.version,
        reason: reason.trim(),
      }),
    });
  },
};
