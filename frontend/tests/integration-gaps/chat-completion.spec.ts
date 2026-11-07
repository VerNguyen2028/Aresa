import { fillTestCredentials } from "../helpers/login";
import { expect, test, type Page } from "@playwright/test";

const check = expect.configure({ timeout: 5_000 });

async function openMemberChat(page: Page) {
  await page.goto("/login");
  await fillTestCredentials(page, "Thành viên");
  await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  await check(
    page.getByRole("button", { name: "Mở menu tài khoản" }),
  ).toBeVisible();
  await page.goto("/messages?id=m1");
  await check(page.locator(".chat-header")).toContainText("Trần Mai");
  await check(
    page.getByLabel("Nội dung tin nhắn", { exact: true }),
  ).toBeVisible();
}

test(
  "chat history persists across independent browser sessions of the same member",
  { tag: "@production-acceptance" },
  async ({ browser, page: sender, baseURL }, testInfo) => {
    test.setTimeout(30_000);
    const independentContext = await browser.newContext({ baseURL });
    try {
      const receiver = await independentContext.newPage();
      await openMemberChat(sender);
      await openMemberChat(receiver);
      const content = `Kiểm thử đồng bộ tin nhắn ${Date.now()}-${testInfo.workerIndex}`;

      await sender
        .getByLabel("Nội dung tin nhắn", { exact: true })
        .fill(content);
      await sender
        .getByRole("button", { name: "Gửi tin nhắn", exact: true })
        .click();
      await check(
        sender.locator(".chat-messages").getByText(content, { exact: true }),
      ).toBeVisible();

      await sender.reload();
      await check(
        sender.locator(".chat-messages").getByText(content, { exact: true }),
      ).toBeVisible();
      await testInfo.attach("sent-message", {
        body: Buffer.from(
          JSON.stringify({
            account: "member@aresa.demo",
            threadId: "m1",
            content,
          }),
        ),
        contentType: "application/json",
      });

      await receiver.reload();
      await check(receiver.locator(".chat-header")).toContainText("Trần Mai");
      try {
        await check(
          receiver
            .locator(".chat-messages")
            .getByText(content, { exact: true }),
          "Tin đã gửi phải có trong lịch sử của cùng tài khoản ở phiên trình duyệt độc lập sau khi tải lại.",
        ).toBeVisible();
      } catch (error) {
        await testInfo.attach("independent-session-chat", {
          body: await receiver.screenshot(),
          contentType: "image/png",
        });
        throw error;
      }
    } finally {
      await independentContext.close();
    }
  },
);
