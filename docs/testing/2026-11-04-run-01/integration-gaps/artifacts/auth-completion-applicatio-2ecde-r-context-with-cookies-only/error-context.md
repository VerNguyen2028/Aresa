# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: auth-completion.spec.ts >> application session survives a new browser context with cookies only
- Location: tests\integration-gaps\auth-completion.spec.ts:98:5

# Error details

```
Error: Phiên ứng dụng phải khôi phục bằng cookie, không sao chép localStorage

expect(locator).toBeVisible() failed

Locator: getByRole('button', { name: 'Mở menu tài khoản', exact: true })
Expected: visible
Timeout: 5000ms
Error: element(s) not found

Call log:
  - Phiên ứng dụng phải khôi phục bằng cookie, không sao chép localStorage getByRole('button', { name: 'Mở menu tài khoản', exact: true }) with timeout 5000ms
  - waiting for getByRole('button', { name: 'Mở menu tài khoản', exact: true })

```

```yaml
- alert
- link "Chuyển đến nội dung chính":
  - /url: "#main-content"
- banner:
  - link "Aresa — trang giới thiệu":
    - /url: /
    - text: a aresa.
  - navigation "Khám phá Aresa":
    - link "Việc làm":
      - /url: /login?next=%2Fjobs
    - link "Chuyên môn":
      - /url: "#categories"
    - link "CV & kết nối":
      - /url: "#career-tools"
  - link "Đăng tuyển":
    - /url: /login?next=%2Fcompany%2Fjobs
  - link "Đăng nhập":
    - /url: /login?next=%2Ffeed
  - link "Đăng ký":
    - /url: /register?next=%2Ffeed
- main:
  - region "Tìm đúng việc. Đi xa cùng nhau.":
    - img "Ba đồng nghiệp cùng làm việc bên máy tính xách tay trong văn phòng sáng"
    - heading "Tìm đúng việc. Đi xa cùng nhau." [level=1]
    - paragraph: Một công việc bạn yêu thích. Những người cùng chí hướng. Bước tiếp theo trong sự nghiệp bắt đầu từ Aresa.
    - group "Bạn muốn làm gì?":
      - button "Tôi muốn tìm việc" [pressed]
      - button "Tôi muốn tuyển dụng"
    - form "Tìm việc làm":
      - textbox "Từ khóa công việc":
        - /placeholder: Vị trí, kỹ năng hoặc công ty...
      - combobox "Địa điểm làm việc":
        - option "Mọi địa điểm" [selected]
        - option "Hà Nội"
        - option "Đà Nẵng"
        - option "TP. Hồ Chí Minh"
      - button "Tìm kiếm"
    - text: "Thử tìm:"
    - button "React"
    - button "UI/UX"
    - button "Java"
    - paragraph: Cơ hội phù hợp đang chờ bạn. Đăng nhập để khám phá.
  - region "Thị trường việc làm hôm nay":
    - heading "Thị trường việc làm hôm nay" [level=2]
    - time: 04/11/2026
    - text: Dữ liệu minh hoạ
    - complementary "Việc làm mới nhất":
      - heading "Việc làm mới nhất" [level=3]
      - link "Frontend Developer (React) MB Bank Hà Nội":
        - /url: /login?next=%2Fjobs%2Fdetail%3Fid%3Dj-mb-demo
        - strong: Frontend Developer (React)
        - text: MB Bank Hà Nội
      - link "Frontend Developer Lumi Technology Đà Nẵng":
        - /url: /login?next=%2Fjobs%2Fdetail%3Fid%3Dj1
        - strong: Frontend Developer
        - text: Lumi Technology Đà Nẵng
      - link "UI/UX Designer Mono Studio TP. Hồ Chí Minh":
        - /url: /login?next=%2Fjobs%2Fdetail%3Fid%3Dj2
        - strong: UI/UX Designer
        - text: Mono Studio TP. Hồ Chí Minh
    - article:
      - text: Việc làm mới 24h gần nhất
      - strong: "662"
    - article:
      - text: Việc làm đang tuyển
      - strong: "41.524"
    - article:
      - text: Công ty đang tuyển
      - strong: "14.937"
    - article:
      - heading "Cơ hội việc làm trong 31 ngày" [level=3]
      - group "Cơ hội việc làm trong 31 ngày": 49.000 47.000 45.000 43.000 41.000 05-10 15-10 25-10 04-11
      - paragraph:
        - text: Ngày 04-11
        - strong: 41.524 cơ hội
    - article:
      - heading "Nhu cầu tuyển dụng" [level=3]
      - combobox "Thống kê nhu cầu tuyển dụng theo":
        - option "Ngành nghề" [selected]
        - option "Địa điểm"
      - list "Nhu cầu theo ngành nghề":
        - listitem:
          - text: Công nghệ thông tin
          - strong: "10.480"
        - listitem:
          - text: Kinh doanh / Bán hàng
          - strong: "6.970"
        - listitem:
          - text: Marketing / Truyền thông
          - strong: "5.800"
        - listitem:
          - text: Kế toán / Tài chính
          - strong: "5.680"
        - listitem:
          - text: Thiết kế / Sáng tạo
          - strong: "5.120"
  - region "Tìm hướng đi của bạn.":
    - heading "Tìm hướng đi của bạn." [level=2]
    - paragraph: Khám phá công việc theo chuyên môn và bắt đầu bước tiếp theo trong sự nghiệp.
    - button "Frontend": Frontend Biến ý tưởng thành giao diện
    - button "Backend": Backend Xây dựng nền tảng vững chắc
    - button "Thiết kế UI/UX": Thiết kế UI/UX Tạo trải nghiệm có ý nghĩa
    - button "Fullstack": Fullstack Kết nối toàn bộ sản phẩm
  - region "Cơ hội mới. Bắt đầu từ chính bạn.":
    - heading "Cơ hội mới. Bắt đầu từ chính bạn." [level=2]
    - paragraph: Một hồ sơ chỉn chu, một công việc phù hợp và những kết nối giúp bạn tiến xa hơn.
    - article:
      - img "Sổ kế hoạch và máy tính để chuẩn bị cho bước tiếp theo trong sự nghiệp"
      - heading "Để năng lực của bạn lên tiếng." [level=3]
      - paragraph: Tạo CV và thể hiện kinh nghiệm, kỹ năng theo cách rõ ràng và chuyên nghiệp.
      - link "Tạo CV":
        - /url: /login?next=%2Fcv
    - article:
      - img "Người phụ nữ làm việc trên máy tính xách tay cạnh cửa sổ"
      - heading "Bước tiếp trên con đường bạn chọn." [level=3]
      - paragraph: Khám phá công việc theo kỹ năng, địa điểm và định hướng nghề nghiệp của bạn.
      - link "Tìm việc làm":
        - /url: /login?next=%2Fjobs
    - article:
      - img "Nhóm đồng nghiệp trao đổi với nhau bên máy tính xách tay"
      - heading "Gặp gỡ hôm nay. Mở lối ngày mai." [level=3]
      - paragraph: Chia sẻ kinh nghiệm, học hỏi và kết nối với những người cùng chí hướng.
      - link "Khám phá mạng lưới":
        - /url: /login?next=%2Fnetwork
  - region "Đúng người. Cùng tiến xa.":
    - heading "Đúng người. Cùng tiến xa." [level=2]
    - paragraph: Kết nối với nhân tài phù hợp. Đăng tin tuyển dụng và quản lý ứng viên cùng Aresa.
    - link "Dành cho nhà tuyển dụng":
      - /url: /login?next=%2Fcompany%2Fjobs
    - link "Đăng ký tài khoản doanh nghiệp":
      - /url: /register?role=company
- contentinfo:
  - link "Aresa - Trang chủ":
    - /url: /
    - text: aresa.
  - paragraph: Kết nối đúng người. Mở lối cho sự nghiệp.
  - link "Giới thiệu Aresa":
    - /url: "#about"
  - navigation "Khám phá việc làm":
    - heading "Khám phá" [level=2]
    - link "Việc làm":
      - /url: /login?next=%2Fjobs
    - link "Chuyên môn":
      - /url: "#categories"
    - link "Công cụ sự nghiệp":
      - /url: "#career-tools"
  - navigation "Dành cho ứng viên":
    - heading "Ứng viên" [level=2]
    - link "Tạo CV":
      - /url: /login?next=%2Fcv
    - link "Mạng lưới nghề nghiệp":
      - /url: /login?next=%2Fnetwork
    - link "Tạo tài khoản":
      - /url: /register
  - navigation "Dành cho doanh nghiệp":
    - heading "Nhà tuyển dụng" [level=2]
    - link "Đăng tin tuyển dụng":
      - /url: /login?next=%2Fcompany%2Fjobs
    - link "Đăng ký doanh nghiệp":
      - /url: /register?role=company
    - link "Đăng nhập":
      - /url: /login?next=%2Fcompany%2Fjobs
  - text: Aresa · Kết nối để tiến xa
  - paragraph: Phiên bản trải nghiệm Aresa.
```

# Test source

```ts
  21  |   });
  22  |   if (await menu.isVisible()) {
  23  |     await menu.click();
  24  |     await page.getByRole("button", { name: "Đăng xuất", exact: true }).click();
  25  |   }
  26  | }
  27  | 
  28  | async function saveResetPassword(page: Page, password: string) {
  29  |   await page.getByLabel(/^Mật khẩu/).fill(password);
  30  |   await page.getByLabel("Nhập lại mật khẩu").fill(password);
  31  |   await page.getByRole("button", { name: /^Lưu mật khẩu/ }).click();
  32  |   await page.getByRole("link", { name: "Về đăng nhập", exact: true }).click();
  33  | }
  34  | 
  35  | test("password change updates credentials and rejects the old password", async ({
  36  |   page,
  37  | }) => {
  38  |   test.setTimeout(30000);
  39  |   const changedPassword = "ChangedPassword2026!";
  40  |   await login(page);
  41  |   await expect(page).toHaveURL(/\/feed$/, { timeout: 5000 });
  42  |   await page.goto("/settings");
  43  |   await page
  44  |     .getByRole("link", { name: "Xem luồng đổi mật khẩu", exact: true })
  45  |     .click();
  46  |   await saveResetPassword(page, changedPassword);
  47  |   await logoutIfSignedIn(page);
  48  | 
  49  |   await login(page, originalPassword);
  50  |   await expect
  51  |     .soft(
  52  |       page
  53  |         .getByRole("alert")
  54  |         .filter({ hasText: /Email hoặc mật khẩu chưa đúng/ }),
  55  |       "Mật khẩu cũ phải bị từ chối sau khi đổi mật khẩu",
  56  |     )
  57  |     .toBeVisible({ timeout: 5000 });
  58  | 
  59  |   await logoutIfSignedIn(page);
  60  |   await login(page, changedPassword);
  61  |   await expect(page, "Mật khẩu mới phải đăng nhập được sau khi đổi").toHaveURL(
  62  |     /\/feed$/,
  63  |     { timeout: 5000 },
  64  |   );
  65  | });
  66  | 
  67  | test("password reset updates credentials for the requested account", async ({
  68  |   page,
  69  | }) => {
  70  |   test.setTimeout(30000);
  71  |   const resetPassword = "ResetPassword2026!";
  72  |   await page.goto("/forgot-password");
  73  |   await page.getByRole("textbox", { name: /^Email/ }).fill(email);
  74  |   await page.getByRole("button", { name: "Tiếp tục", exact: true }).click();
  75  |   await page
  76  |     .getByRole("link", { name: "Tiếp tục xem trước", exact: true })
  77  |     .click();
  78  |   await saveResetPassword(page, resetPassword);
  79  | 
  80  |   await login(page, resetPassword);
  81  |   await expect
  82  |     .soft(
  83  |       page,
  84  |       "Hoàn tất luồng khôi phục phải đăng nhập được bằng mật khẩu mới",
  85  |     )
  86  |     .toHaveURL(/\/feed$/, { timeout: 5000 });
  87  | 
  88  |   await logoutIfSignedIn(page);
  89  |   await login(page, originalPassword);
  90  |   await expect(
  91  |     page
  92  |       .getByRole("alert")
  93  |       .filter({ hasText: /Email hoặc mật khẩu chưa đúng/ }),
  94  |     "Mật khẩu cũ phải hết hiệu lực sau khi khôi phục",
  95  |   ).toBeVisible({ timeout: 5000 });
  96  | });
  97  | 
  98  | test("application session survives a new browser context with cookies only", async ({
  99  |   page,
  100 |   context,
  101 |   browser,
  102 | }) => {
  103 |   test.setTimeout(30000);
  104 |   await login(page);
  105 |   await expect(
  106 |     page.getByRole("button", { name: "Mở menu tài khoản", exact: true }),
  107 |   ).toBeVisible({ timeout: 5000 });
  108 | 
  109 |   const restoredContext = await browser.newContext();
  110 |   try {
  111 |     await restoredContext.addCookies(await context.cookies());
  112 |     expect((await restoredContext.storageState()).origins).toEqual([]);
  113 |     const restoredPage = await restoredContext.newPage();
  114 |     await restoredPage.goto("/feed");
  115 |     await expect(
  116 |       restoredPage.getByRole("button", {
  117 |         name: "Mở menu tài khoản",
  118 |         exact: true,
  119 |       }),
  120 |       "Phiên ứng dụng phải khôi phục bằng cookie, không sao chép localStorage",
> 121 |     ).toBeVisible({ timeout: 5000 });
      |       ^ Error: Phiên ứng dụng phải khôi phục bằng cookie, không sao chép localStorage
  122 |     await expect(restoredPage).toHaveURL(/\/feed$/, { timeout: 5000 });
  123 |   } finally {
  124 |     await restoredContext.close();
  125 |   }
  126 | });
  127 | 
```