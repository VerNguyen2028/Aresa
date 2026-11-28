# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: chat-completion.spec.ts >> chat history persists across independent browser sessions of the same member
- Location: tests\integration-gaps\chat-completion.spec.ts:19:5

# Error details

```
Error: Tin đã gửi phải có trong lịch sử của cùng tài khoản ở phiên trình duyệt độc lập sau khi tải lại.

expect(locator).toBeVisible() failed

Locator: locator('.chat-messages').getByText('Kiểm thử đồng bộ tin nhắn 1793783050231-3', { exact: true })
Expected: visible
Timeout: 5000ms
Error: element(s) not found

Call log:
  - Tin đã gửi phải có trong lịch sử của cùng tài khoản ở phiên trình duyệt độc lập sau khi tải lại. locator('.chat-messages').getByText('Kiểm thử đồng bộ tin nhắn 1793783050231-3', { exact: true }) with timeout 5000ms
  - waiting for locator('.chat-messages').getByText('Kiểm thử đồng bộ tin nhắn 1793783050231-3', { exact: true })

```

```yaml
- alert
- link "Chuyển đến nội dung chính":
  - /url: "#main-content"
- banner:
  - link "Aresa — về bảng tin":
    - /url: /feed
    - text: a aresa.
  - img
  - textbox "Tìm công việc, kỹ năng":
    - /placeholder: Tìm kiếm trên Aresa
  - navigation "Điều hướng chính":
    - link "Bảng tin":
      - /url: /feed
    - link "Mạng lưới":
      - /url: /network
    - link "Việc làm":
      - /url: /jobs
    - link "Tin nhắn":
      - /url: /messages
    - link "Thông báo":
      - /url: /notifications
  - button "Mở menu tài khoản":
    - img
- main:
  - heading "Tin nhắn" [level=1]
  - paragraph: Những cuộc trò chuyện mở ra cơ hội mới.
  - complementary:
    - img
    - textbox "Tìm cuộc trò chuyện"
    - tablist:
      - tab "Hộp thư" [selected]
      - tab "Yêu cầu"
      - tab "Lưu trữ"
    - button "Trần Mai Tuyệt quá. Bạn có thể trao đổi vào chiều thứ Năm tuần này không?":
      - strong: Trần Mai
      - paragraph: Tuyệt quá. Bạn có thể trao đổi vào chiều thứ Năm tuần này không?
    - button "Lê Quốc Bảo Bài chia sẻ hôm qua hữu ích lắm, cảm ơn bạn nhé!":
      - strong: Lê Quốc Bảo
      - paragraph: Bài chia sẻ hôm qua hữu ích lắm, cảm ơn bạn nhé!
  - strong: Trần Mai
  - paragraph: Talent Partner · Lumi Technology
  - button "Tùy chọn cuộc trò chuyện":
    - img
  - paragraph: Cuộc trò chuyện mẫu · Không gửi ra bên ngoài
  - text: Chào Minh Anh! Mình là Mai từ Lumi. Mình thấy kinh nghiệm của bạn rất phù hợp với vị trí Frontend Developer. 09:15 Chào Mai, cảm ơn bạn đã liên hệ. Mình rất muốn tìm hiểu thêm về công việc! 09:20
  - button "Thu hồi tin nhắn": ↶
  - text: Tuyệt quá. Bạn có thể trao đổi vào chiều thứ Năm tuần này không? 09:22
  - textbox "Nội dung tin nhắn":
    - /placeholder: Viết tin nhắn…
  - button "Gửi tin nhắn" [disabled]:
    - img
```

# Test source

```ts
  1  | import { expect, test, type Page } from "@playwright/test";
  2  | 
  3  | const check = expect.configure({ timeout: 5_000 });
  4  | 
  5  | async function openMemberChat(page: Page) {
  6  |   await page.goto("/login");
  7  |   await page.getByRole("button", { name: "Thành viên", exact: true }).click();
  8  |   await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  9  |   await check(
  10 |     page.getByRole("button", { name: "Mở menu tài khoản" }),
  11 |   ).toBeVisible();
  12 |   await page.goto("/messages?id=m1");
  13 |   await check(page.locator(".chat-header")).toContainText("Trần Mai");
  14 |   await check(
  15 |     page.getByLabel("Nội dung tin nhắn", { exact: true }),
  16 |   ).toBeVisible();
  17 | }
  18 | 
  19 | test(
  20 |   "chat history persists across independent browser sessions of the same member",
  21 |   { tag: "@production-acceptance" },
  22 |   async ({ browser, page: sender, baseURL }, testInfo) => {
  23 |     test.setTimeout(30_000);
  24 |     const independentContext = await browser.newContext({ baseURL });
  25 |     try {
  26 |       const receiver = await independentContext.newPage();
  27 |       await openMemberChat(sender);
  28 |       await openMemberChat(receiver);
  29 |       const content = `Kiểm thử đồng bộ tin nhắn ${Date.now()}-${testInfo.workerIndex}`;
  30 | 
  31 |       await sender
  32 |         .getByLabel("Nội dung tin nhắn", { exact: true })
  33 |         .fill(content);
  34 |       await sender
  35 |         .getByRole("button", { name: "Gửi tin nhắn", exact: true })
  36 |         .click();
  37 |       await check(
  38 |         sender.locator(".chat-messages").getByText(content, { exact: true }),
  39 |       ).toBeVisible();
  40 | 
  41 |       await sender.reload();
  42 |       await check(
  43 |         sender.locator(".chat-messages").getByText(content, { exact: true }),
  44 |       ).toBeVisible();
  45 |       await testInfo.attach("sent-message", {
  46 |         body: Buffer.from(
  47 |           JSON.stringify({
  48 |             account: "member@aresa.demo",
  49 |             threadId: "m1",
  50 |             content,
  51 |           }),
  52 |         ),
  53 |         contentType: "application/json",
  54 |       });
  55 | 
  56 |       await receiver.reload();
  57 |       await check(receiver.locator(".chat-header")).toContainText("Trần Mai");
  58 |       try {
  59 |         await check(
  60 |           receiver
  61 |             .locator(".chat-messages")
  62 |             .getByText(content, { exact: true }),
  63 |           "Tin đã gửi phải có trong lịch sử của cùng tài khoản ở phiên trình duyệt độc lập sau khi tải lại.",
> 64 |         ).toBeVisible();
     |           ^ Error: Tin đã gửi phải có trong lịch sử của cùng tài khoản ở phiên trình duyệt độc lập sau khi tải lại.
  65 |       } catch (error) {
  66 |         await testInfo.attach("independent-session-chat", {
  67 |           body: await receiver.screenshot(),
  68 |           contentType: "image/png",
  69 |         });
  70 |         throw error;
  71 |       }
  72 |     } finally {
  73 |       await independentContext.close();
  74 |     }
  75 |   },
  76 | );
  77 | 
```