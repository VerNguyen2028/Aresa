import { expect, test } from "@playwright/test";
import { initialData } from "../src/lib/seed";
import {
  service,
  VerificationRequiredError,
} from "../src/services/aresa-service";
import type { DemoData, Role } from "../src/types";
import { verificationInfo } from "./helpers/verification";

const storageKey = "aresa.frontend.v1";

async function withDemoStorage(
  check: (fixture: {
    read: () => DemoData;
    write: (data: DemoData) => void;
    role: (role: "company" | "admin") => void;
  }) => Promise<void>,
) {
  const windowDescriptor = Object.getOwnPropertyDescriptor(
    globalThis,
    "window",
  );
  const storageDescriptor = Object.getOwnPropertyDescriptor(
    globalThis,
    "localStorage",
  );
  const entries = new Map<string, string>();
  const storage: Storage = {
    get length() {
      return entries.size;
    },
    getItem: (key) => entries.get(key) ?? null,
    setItem: (key, value) => {
      entries.set(key, String(value));
    },
    removeItem: (key) => {
      entries.delete(key);
    },
    clear: () => {
      entries.clear();
    },
    key: (index) => [...entries.keys()][index] ?? null,
  };
  const write = (data: DemoData) =>
    storage.setItem(storageKey, JSON.stringify(data));
  const read = (): DemoData => JSON.parse(storage.getItem(storageKey)!);
  const role = (nextRole: Exclude<Role, "member">) => {
    const data = read();
    data.session =
      nextRole === "company"
        ? { name: "Trần Mai", email: "company@aresa.demo", role: "company" }
        : { name: "Quản trị viên", email: "admin@aresa.demo", role: "admin" };
    write(data);
  };
  try {
    Object.defineProperty(globalThis, "window", {
      value: {},
      configurable: true,
    });
    Object.defineProperty(globalThis, "localStorage", {
      value: storage,
      configurable: true,
    });
    write(structuredClone(initialData));
    role("company");
    service.read();
    await check({ read, write, role });
  } finally {
    await service.reset();
    if (windowDescriptor)
      Object.defineProperty(globalThis, "window", windowDescriptor);
    else Reflect.deleteProperty(globalThis, "window");
    if (storageDescriptor)
      Object.defineProperty(globalThis, "localStorage", storageDescriptor);
    else Reflect.deleteProperty(globalThis, "localStorage");
  }
}

test("pending employer service calls cannot mutate business data or grant their own approval", async () => {
  await withDemoStorage(async ({ read, role }) => {
    const before = read();
    const job = before.jobs.find((item) => item.owned)!;
    const thread = before.conversations.find((item) => item.business)!;
    const attempts = [
      () =>
        service.saveCompanyPost("Nội dung cần được xác minh trước khi đăng."),
      () => service.upsertJob({ ...job, title: "Tin chưa được phép đăng" }),
      () =>
        service.updateApplication(
          "a3",
          "Phỏng vấn",
          "Trần Mai",
          "Ghi chú chưa được phép lưu",
        ),
      () => service.sendMessage(thread.id, "Tin nhắn chưa được phép gửi"),
      () =>
        service.update((data) => {
          data.company.chatbot = !data.company.chatbot;
        }),
    ];
    for (const attempt of attempts) {
      await expect(attempt()).rejects.toBeInstanceOf(VerificationRequiredError);
    }
    const denied = read();
    expect(denied.posts).toEqual(before.posts);
    expect(denied.jobs).toEqual(before.jobs);
    expect(denied.applications).toEqual(before.applications);
    expect(denied.conversations).toEqual(before.conversations);
    expect(denied.company).toEqual(before.company);

    await service.saveCompanyProfile({
      ...before.company,
      verified: true,
      slug: "self-approved",
      admins: [],
      location: "Hải Châu, Đà Nẵng",
    });
    const edited = read();
    expect(edited.company).toMatchObject({
      verified: false,
      slug: before.company.slug,
      admins: before.company.admins,
      location: "Hải Châu, Đà Nẵng",
    });
    expect(edited.requests.map(({ id, status }) => ({ id, status }))).toEqual(
      before.requests.map(({ id, status }) => ({ id, status })),
    );
    await expect(
      service.saveCompanyPost("Vẫn chưa được phép đăng sau khi sửa hồ sơ."),
    ).rejects.toBeInstanceOf(VerificationRequiredError);

    role("admin");
    await service.moderate(
      "request",
      "req2",
      "Đã phê duyệt",
      "Xử lý yêu cầu của Orbit Labs.",
    );
    expect(
      read().requests.find((request) => request.id === "req2")?.status,
    ).toBe("Đã phê duyệt");
    expect(read().company.verified).toBe(false);
    role("company");
    await expect(
      service.saveCompanyPost("Duyệt công ty khác không mở quyền của Lumi."),
    ).rejects.toBeInstanceOf(VerificationRequiredError);
  });
});

test("only the latest employer verification approval unlocks service writes", async () => {
  await withDemoStorage(async ({ read, write, role }) => {
    role("admin");
    await service.moderate(
      "request",
      "req1",
      "Đã phê duyệt",
      "Giấy đăng ký doanh nghiệp hợp lệ.",
    );
    role("company");
    const before = read();
    await service.saveCompanyPost("Bài viết sau khi doanh nghiệp được duyệt.");
    const job = before.jobs.find((item) => item.owned)!;
    await service.upsertJob({ ...job, title: "Vị trí được phép cập nhật" });
    await service.updateApplication(
      "a3",
      "Phỏng vấn",
      "Trần Mai",
      "Mời phỏng vấn sau xác minh.",
    );
    const thread = before.conversations.find(
      (item) => item.business && !item.request,
    )!;
    await service.sendMessage(
      thread.id,
      "Lời mời trao đổi sau khi được duyệt.",
    );
    const approved = read();
    expect(approved.posts[0].content).toBe(
      "Bài viết sau khi doanh nghiệp được duyệt.",
    );
    expect(approved.jobs.find((item) => item.id === job.id)?.title).toBe(
      "Vị trí được phép cập nhật",
    );
    expect(approved.applications.find((item) => item.id === "a3")?.stage).toBe(
      "Phỏng vấn",
    );
    expect(
      approved.conversations
        .find((item) => item.id === thread.id)
        ?.messages.at(-1)?.content,
    ).toBe("Lời mời trao đổi sau khi được duyệt.");
    await expect(
      service.moderate("request", "req2", "Đã phê duyệt", "Tự phê duyệt"),
    ).rejects.toThrow("Bạn cần quyền quản trị hệ thống.");

    const older = approved.requests.find((request) => request.id === "req1")!;
    older.status = "Chờ xét duyệt";
    approved.requests.unshift({
      ...older,
      id: "latest-verification",
      evidence: "dang-ky-moi.pdf",
      status: "Chờ xét duyệt",
    });
    approved.company.verified = true;
    write(approved);
    await expect(
      service.saveCompanyPost("Cờ xác minh cũ không được mở khóa hồ sơ mới."),
    ).rejects.toBeInstanceOf(VerificationRequiredError);
    expect(read().company.verified).toBe(false);
    role("admin");
    await expect(
      service.moderate("request", "req1", "Đã phê duyệt", "Duyệt hồ sơ cũ"),
    ).rejects.toThrow("Hãy xét duyệt hồ sơ mới nhất.");
    expect(
      read().requests.find((request) => request.id === "latest-verification")
        ?.status,
    ).toBe("Chờ xét duyệt");
    role("company");
    await expect(
      service.saveCompanyPost("Hồ sơ mới vẫn phải được duyệt."),
    ).rejects.toBeInstanceOf(VerificationRequiredError);
    await expect(
      service.moderate(
        "request",
        "latest-verification",
        "Đã phê duyệt",
        "Không phải admin",
      ),
    ).rejects.toThrow();
    expect(
      read().requests.find((request) => request.id === "latest-verification")
        ?.status,
    ).toBe("Chờ xét duyệt");
  });
});

test("a failed review save keeps the request pending and a retry stores one decision", async () => {
  for (const decision of ["Đã phê duyệt", "Đã từ chối"] as const) {
    await withDemoStorage(async ({ read, role }) => {
      role("admin");
      const before = read();
      const originalSetItem = localStorage.setItem;
      localStorage.setItem = () => {
        throw new Error("Simulated browser storage failure");
      };
      try {
        await expect(
          service.moderate(
            "request",
            "req1",
            decision,
            "Đã kiểm tra giấy đăng ký doanh nghiệp.",
          ),
        ).rejects.toThrow("Chưa thể lưu kết quả xét duyệt.");
        expect(read().requests).toEqual(before.requests);
        expect(read().company.verified).toBe(false);
        expect(read().audit).toEqual(before.audit);
      } finally {
        localStorage.setItem = originalSetItem;
      }

      const stillPending = service.read();
      expect(
        stillPending.requests.find((request) => request.id === "req1")?.status,
      ).toBe("Chờ xét duyệt");
      expect(stillPending.company.verified).toBe(false);
      await service.moderate(
        "request",
        "req1",
        decision,
        "Đã kiểm tra giấy đăng ký doanh nghiệp.",
      );
      const saved = read();
      expect(
        saved.requests.find((request) => request.id === "req1")?.status,
      ).toBe(decision);
      expect(saved.company.verified).toBe(decision === "Đã phê duyệt");
      expect(saved.audit).toHaveLength(before.audit.length + 1);
      expect(saved.audit[0]).toContain(`${decision} · req1`);
    });
  }
});

test("verification submission rejects missing or invalid fields without storing a request", async () => {
  await withDemoStorage(async ({ read, write }) => {
    const data = read();
    data.requests = data.requests.filter(
      (request) =>
        request.companySlug !== "lumi" && request.company !== data.company.name,
    );
    data.company.verified = false;
    write(data);
    const before = service.read();
    const invalid = [
      { legalName: " " },
      { registeredAddress: "" },
      { province: "" },
      { industry: "" },
      { contactEmail: "khong-phai-email" },
      { contactPhone: "abc" },
      { contactPhone: "123" },
      { taxId: "123" },
      { website: "javascript:alert(1)" },
      { logoFileName: "../logo.png" },
    ];
    for (const value of invalid) {
      await expect(
        service.submitCompanyVerification(
          { ...verificationInfo, ...value },
          "dang-ky.pdf",
        ),
      ).rejects.toThrow();
      expect(read().requests).toEqual(before.requests);
      expect(read().company.verified).toBe(false);
    }
  });
});

test("verification snapshots do not change with the caller object or current company profile and optional fields may stay empty", async () => {
  await withDemoStorage(async ({ read, write }) => {
    const data = read();
    data.requests = data.requests.filter(
      (request) =>
        request.companySlug !== "lumi" && request.company !== data.company.name,
    );
    data.company = { ...data.company, verified: false, size: "", about: "" };
    write(data);
    const info = {
      ...verificationInfo,
      companySize: "",
      website: "",
      description: "",
    };
    const submitted = await service.submitCompanyVerification(
      info,
      "dang-ky.pdf",
    );
    const request = submitted.requests.find(
      (item) => item.companySlug === "lumi",
    )!;
    expect(request).toMatchObject({
      businessInfo: info,
      senderEmail: "company@aresa.demo",
    });
    const snapshot = structuredClone(request.businessInfo);
    info.registeredAddress = "Địa chỉ đã sửa trên đối tượng gọi";
    request.businessInfo!.contactPhone = "0123456789";
    await service.saveCompanyProfile({
      ...service.read().company,
      location: "Địa chỉ công ty sau ngày nộp",
      industry: "Ngành nghề đã cập nhật",
      size: verificationInfo.companySize,
      about: verificationInfo.description,
    });
    expect(
      service.read().requests.find((item) => item.id === request.id)
        ?.businessInfo,
    ).toEqual(snapshot);
  });
});
