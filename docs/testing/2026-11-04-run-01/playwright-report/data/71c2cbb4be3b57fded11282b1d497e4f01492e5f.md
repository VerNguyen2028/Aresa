# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: guest-browsing.spec.ts >> introduction does not expose persisted profile, social or recruitment data
- Location: tests\guest-browsing.spec.ts:204:5

# Error details

```
Error: expect(locator).toHaveCount(expected) failed

Locator:  getByText('Tin riêng đã đăng không đưa vào quảng cáo', { exact: true })
Expected: 0
Received: 1
Timeout:  10000ms

Call log:
  - Expect "toHaveCount" getByText('Tin riêng đã đăng không đưa vào quảng cáo', { exact: true }) with timeout 10000ms
  - waiting for getByText('Tin riêng đã đăng không đưa vào quảng cáo', { exact: true })
    24 × locator resolved to 1 element
       - unexpected value "1"

```

# Page snapshot

```yaml
- generic [active] [ref=f1e1]:
  - alert [ref=f1e2]
  - generic [ref=f1e3]:
    - link "Chuyển đến nội dung chính" [ref=f1e4] [cursor=pointer]:
      - /url: "#main-content"
    - banner [ref=f1e5]:
      - generic [ref=f1e6]:
        - link "Aresa — trang giới thiệu" [ref=f1e7] [cursor=pointer]:
          - /url: /
          - generic [ref=f1e8]: a
          - generic [ref=f1e10]: aresa.
        - navigation "Khám phá Aresa" [ref=f1e11]:
          - link "Việc làm" [ref=f1e12] [cursor=pointer]:
            - /url: /login?next=%2Fjobs
          - link "Chuyên môn" [ref=f1e13] [cursor=pointer]:
            - /url: "#categories"
          - link "CV & kết nối" [ref=f1e14] [cursor=pointer]:
            - /url: "#career-tools"
        - link "Đăng tuyển" [ref=f1e15] [cursor=pointer]:
          - /url: /login?next=%2Fcompany%2Fjobs
        - generic [ref=f1e16]:
          - link "Đăng nhập" [ref=f1e17] [cursor=pointer]:
            - /url: /login
          - link "Đăng ký" [ref=f1e18] [cursor=pointer]:
            - /url: /register
    - main [ref=f1e19]:
      - region [ref=f1e20]:
        - img "Ba đồng nghiệp cùng làm việc bên máy tính xách tay trong văn phòng sáng" [ref=f1e22]
        - generic [ref=f1e23]:
          - heading "Tìm đúng việc. Đi xa cùng nhau." [level=1] [ref=f1e24]: Tìm đúng việc.Đi xa cùng nhau.
          - paragraph [ref=f1e25]: Một công việc bạn yêu thích. Những người cùng chí hướng. Bước tiếp theo trong sự nghiệp bắt đầu từ Aresa.
          - generic [ref=f1e26]:
            - group "Bạn muốn làm gì?" [ref=f1e27]:
              - button "Tôi muốn tìm việc" [pressed] [ref=f1e28] [cursor=pointer]
              - button "Tôi muốn tuyển dụng" [ref=f1e32] [cursor=pointer]
            - form "Tìm việc làm" [ref=f1e37]:
              - textbox "Từ khóa công việc" [ref=f1e42]:
                - /placeholder: Vị trí, kỹ năng hoặc công ty...
              - combobox "Địa điểm làm việc" [ref=f1e47]:
                - option "Mọi địa điểm" [selected]
                - option "Hà Nội"
                - option "Đà Nẵng"
                - option "TP. Hồ Chí Minh"
              - button "Tìm kiếm" [ref=f1e48] [cursor=pointer]
            - generic "Gợi ý tìm kiếm" [ref=f1e52]:
              - generic [ref=f1e53]: "Thử tìm:"
              - button "React" [ref=f1e54] [cursor=pointer]
              - button "UI/UX" [ref=f1e57] [cursor=pointer]
              - button "Java" [ref=f1e60] [cursor=pointer]
            - paragraph [ref=f1e63]: Cơ hội phù hợp đang chờ bạn. Đăng nhập để khám phá.
      - region [ref=f1e64]:
        - generic [ref=f1e65]:
          - generic [ref=f1e66]:
            - heading "Thị trường việc làm hôm nay" [level=2] [ref=f1e67]
            - time [ref=f1e68]: 04/11/2026
          - generic [ref=f1e69]: Dữ liệu minh hoạ
        - generic [ref=f1e70]:
          - complementary [ref=f1e71]:
            - heading "Việc làm mới nhất" [level=3] [ref=f1e119]
            - link "Tin riêng đã đăng không đưa vào quảng cáo Công ty trong tài khoản Hà Nội" [ref=f1e124] [cursor=pointer]:
              - /url: /login?next=%2Fjobs%2Fdetail%3Fid%3Dcustom-active-job
              - generic [aria-hidden] [ref=f1e125]: tk
              - generic [ref=f1e126]:
                - strong [ref=f1e127]: Tin riêng đã đăng không đưa vào quảng cáo
                - generic [ref=f1e128]: Công ty trong tài khoản
                - generic [ref=f1e129]: Hà Nội
          - generic [ref=f1e130]:
            - generic [ref=f1e131]:
              - article [ref=f1e132]:
                - generic [ref=f1e133]: Việc làm mới 24h gần nhất
                - strong [ref=f1e134]: "662"
              - article [ref=f1e135]:
                - generic [ref=f1e136]: Việc làm đang tuyển
                - strong [ref=f1e137]: "41.524"
              - article [ref=f1e138]:
                - generic [ref=f1e139]: Công ty đang tuyển
                - strong [ref=f1e140]: "14.937"
            - generic [ref=f1e141]:
              - article [ref=f1e142]:
                - heading "Cơ hội việc làm trong 31 ngày" [level=3] [ref=f1e144]
                - group "Cơ hội việc làm trong 31 ngày" [ref=f1e149]:
                  - generic [ref=f1e150]: "49.000"
                  - generic [ref=f1e152]: "47.000"
                  - generic [ref=f1e154]: "45.000"
                  - generic [ref=f1e156]: "43.000"
                  - generic [ref=f1e158]: "41.000"
                  - generic [ref=f1e163]: 05-10
                  - generic [ref=f1e164]: 15-10
                  - generic [ref=f1e165]: 25-10
                  - generic [ref=f1e166]: 04-11
                - paragraph [ref=f1e167]:
                  - generic [ref=f1e168]: Ngày 04-11
                  - strong [ref=f1e169]: 41.524 cơ hội
              - article [ref=f1e170]:
                - generic [ref=f1e171]:
                  - heading "Nhu cầu tuyển dụng" [level=3] [ref=f1e172]
                  - combobox "Thống kê nhu cầu tuyển dụng theo" [ref=f1e176] [cursor=pointer]:
                    - option "Ngành nghề" [selected]
                    - option "Địa điểm"
                - list "Nhu cầu theo ngành nghề" [ref=f1e178]:
                  - listitem [ref=f1e179]:
                    - generic [ref=f1e180]:
                      - generic [ref=f1e181]: Công nghệ thông tin
                      - strong [ref=f1e182]: "10.480"
                  - listitem [ref=f1e185]:
                    - generic [ref=f1e186]:
                      - generic [ref=f1e187]: Kinh doanh / Bán hàng
                      - strong [ref=f1e188]: "6.970"
                  - listitem [ref=f1e191]:
                    - generic [ref=f1e192]:
                      - generic [ref=f1e193]: Marketing / Truyền thông
                      - strong [ref=f1e194]: "5.800"
                  - listitem [ref=f1e197]:
                    - generic [ref=f1e198]:
                      - generic [ref=f1e199]: Kế toán / Tài chính
                      - strong [ref=f1e200]: "5.680"
                  - listitem [ref=f1e203]:
                    - generic [ref=f1e204]:
                      - generic [ref=f1e205]: Thiết kế / Sáng tạo
                      - strong [ref=f1e206]: "5.120"
      - region [ref=f1e209]:
        - generic [ref=f1e210]:
          - heading "Tìm hướng đi của bạn." [level=2] [ref=f1e212]
          - paragraph [ref=f1e213]: Khám phá công việc theo chuyên môn và bắt đầu bước tiếp theo trong sự nghiệp.
        - generic [ref=f1e214]:
          - button "Frontend" [ref=f1e215] [cursor=pointer]:
            - generic [ref=f1e216]:
              - generic [ref=f1e217]: Frontend
              - generic [ref=f1e218]: Biến ý tưởng thành giao diện
          - button "Backend" [ref=f1e219] [cursor=pointer]:
            - generic [ref=f1e220]:
              - generic [ref=f1e221]: Backend
              - generic [ref=f1e222]: Xây dựng nền tảng vững chắc
          - button "Thiết kế UI/UX" [ref=f1e223] [cursor=pointer]:
            - generic [ref=f1e224]:
              - generic [ref=f1e225]: Thiết kế UI/UX
              - generic [ref=f1e226]: Tạo trải nghiệm có ý nghĩa
          - button "Fullstack" [ref=f1e227] [cursor=pointer]:
            - generic [ref=f1e228]:
              - generic [ref=f1e229]: Fullstack
              - generic [ref=f1e230]: Kết nối toàn bộ sản phẩm
      - region [ref=f1e231]:
        - generic [ref=f1e232]:
          - heading "Cơ hội mới. Bắt đầu từ chính bạn." [level=2] [ref=f1e234]: Cơ hội mới.Bắt đầu từ chính bạn.
          - paragraph [ref=f1e235]: Một hồ sơ chỉn chu, một công việc phù hợp và những kết nối giúp bạn tiến xa hơn.
        - generic [ref=f1e236]:
          - article [ref=f1e237]:
            - img "Sổ kế hoạch và máy tính để chuẩn bị cho bước tiếp theo trong sự nghiệp" [ref=f1e239]
            - generic [ref=f1e240]:
              - heading "Để năng lực của bạn lên tiếng." [level=3] [ref=f1e241]
              - paragraph [ref=f1e242]: Tạo CV và thể hiện kinh nghiệm, kỹ năng theo cách rõ ràng và chuyên nghiệp.
              - link "Tạo CV" [ref=f1e243] [cursor=pointer]:
                - /url: /login?next=%2Fcv
          - article [ref=f1e246]:
            - img "Người phụ nữ làm việc trên máy tính xách tay cạnh cửa sổ" [ref=f1e248]
            - generic [ref=f1e249]:
              - heading "Bước tiếp trên con đường bạn chọn." [level=3] [ref=f1e250]
              - paragraph [ref=f1e251]: Khám phá công việc theo kỹ năng, địa điểm và định hướng nghề nghiệp của bạn.
              - link "Tìm việc làm" [ref=f1e252] [cursor=pointer]:
                - /url: /login?next=%2Fjobs
          - article [ref=f1e255]:
            - img "Nhóm đồng nghiệp trao đổi với nhau bên máy tính xách tay" [ref=f1e257]
            - generic [ref=f1e258]:
              - heading "Gặp gỡ hôm nay. Mở lối ngày mai." [level=3] [ref=f1e259]: Gặp gỡ hôm nay.Mở lối ngày mai.
              - paragraph [ref=f1e260]: Chia sẻ kinh nghiệm, học hỏi và kết nối với những người cùng chí hướng.
              - link "Khám phá mạng lưới" [ref=f1e261] [cursor=pointer]:
                - /url: /login?next=%2Fnetwork
      - region [ref=f1e264]:
        - generic [ref=f1e265]:
          - heading "Đúng người. Cùng tiến xa." [level=2] [ref=f1e266]: Đúng người.Cùng tiến xa.
          - paragraph [ref=f1e267]: Kết nối với nhân tài phù hợp. Đăng tin tuyển dụng và quản lý ứng viên cùng Aresa.
        - generic [ref=f1e268]:
          - link "Dành cho nhà tuyển dụng" [ref=f1e269] [cursor=pointer]:
            - /url: /login?next=%2Fcompany%2Fjobs
          - link "Đăng ký tài khoản doanh nghiệp" [ref=f1e272] [cursor=pointer]:
            - /url: /register?role=company
    - contentinfo [ref=f1e273]:
      - generic [ref=f1e274]:
        - generic [ref=f1e275]:
          - generic [ref=f1e276]:
            - link "Aresa - Trang chủ" [ref=f1e277] [cursor=pointer]:
              - /url: /
              - text: aresa.
            - paragraph [ref=f1e278]: Kết nối đúng người.Mở lối cho sự nghiệp.
            - link "Giới thiệu Aresa" [ref=f1e279] [cursor=pointer]:
              - /url: "#about"
          - navigation "Khám phá việc làm" [ref=f1e282]:
            - heading "Khám phá" [level=2] [ref=f1e283]
            - link "Việc làm" [ref=f1e284] [cursor=pointer]:
              - /url: /login?next=%2Fjobs
            - link "Chuyên môn" [ref=f1e285] [cursor=pointer]:
              - /url: "#categories"
            - link "Công cụ sự nghiệp" [ref=f1e286] [cursor=pointer]:
              - /url: "#career-tools"
          - navigation "Dành cho ứng viên" [ref=f1e287]:
            - heading "Ứng viên" [level=2] [ref=f1e288]
            - link "Tạo CV" [ref=f1e289] [cursor=pointer]:
              - /url: /login?next=%2Fcv
            - link "Mạng lưới nghề nghiệp" [ref=f1e290] [cursor=pointer]:
              - /url: /login?next=%2Fnetwork
            - link "Tạo tài khoản" [ref=f1e291] [cursor=pointer]:
              - /url: /register
          - navigation "Dành cho doanh nghiệp" [ref=f1e292]:
            - heading "Nhà tuyển dụng" [level=2] [ref=f1e293]
            - link "Đăng tin tuyển dụng" [ref=f1e294] [cursor=pointer]:
              - /url: /login?next=%2Fcompany%2Fjobs
            - link "Đăng ký doanh nghiệp" [ref=f1e295] [cursor=pointer]:
              - /url: /register?role=company
            - link "Đăng nhập" [ref=f1e296] [cursor=pointer]:
              - /url: /login?next=%2Fcompany%2Fjobs
        - generic [ref=f1e297]:
          - generic [ref=f1e298]: Aresa · Kết nối để tiến xa
          - paragraph [ref=f1e299]: Phiên bản trải nghiệm Aresa.
```

# Test source

```ts
  146 | test("a demo job prompts login and resumes the exact job detail without guest mutations", async ({
  147 |   page,
  148 | }) => {
  149 |   await page.goto("/");
  150 |   const job = demoJobs[0];
  151 |   await page.goto(`/jobs/detail?id=${job.id}`);
  152 |   await expectLanding(page, `/jobs/detail?id=${job.id}`);
  153 |   await page
  154 |     .locator("header")
  155 |     .getByRole("link", { name: "Đăng nhập", exact: true })
  156 |     .click();
  157 |   await expectLogin(page, `/jobs/detail?id=${job.id}`);
  158 |   expect(
  159 |     await page.evaluate((key) => localStorage.getItem(key), storageKey),
  160 |   ).toBeNull();
  161 |   await signIn(page);
  162 |   await expect(page).toHaveURL(new RegExp(`/jobs/detail\\?id=${job.id}$`));
  163 |   await expect(
  164 |     page.getByRole("heading", { name: job.title, exact: true }),
  165 |   ).toBeVisible();
  166 |   await page.reload();
  167 |   await expect(
  168 |     page.getByRole("heading", { name: job.title, exact: true }),
  169 |   ).toBeVisible();
  170 | });
  171 | 
  172 | test("marketing login, session reload, logout and browser back use the correct pages", async ({
  173 |   page,
  174 | }) => {
  175 |   await page.goto("/");
  176 |   await page
  177 |     .locator("header")
  178 |     .getByRole("link", { name: "Đăng nhập", exact: true })
  179 |     .click();
  180 |   await expect.poll(() => new URL(page.url()).pathname).toBe("/login");
  181 |   expect(new URL(page.url()).searchParams.get("next")).toBeNull();
  182 |   await signIn(page);
  183 |   await expect(page).toHaveURL(/\/feed$/);
  184 |   await page.reload();
  185 |   await expect(
  186 |     page.getByRole("button", { name: "Mở menu tài khoản" }),
  187 |   ).toBeVisible();
  188 |   await page.goto("/");
  189 |   await expect(page).toHaveURL(/\/feed$/);
  190 |   await page.goto("/jobs");
  191 |   await signOut(page);
  192 |   expect(
  193 |     await page.evaluate(
  194 |       (key) => JSON.parse(localStorage.getItem(key)!).session,
  195 |       storageKey,
  196 |     ),
  197 |   ).toBeNull();
  198 |   await page.goBack();
  199 |   await expectLanding(page);
  200 |   await page.reload();
  201 |   await expectLanding(page);
  202 | });
  203 | 
  204 | test("introduction does not expose persisted profile, social or recruitment data", async ({
  205 |   page,
  206 | }) => {
  207 |   const data = structuredClone(initialData);
  208 |   data.profile.name = "Tên cá nhân không công khai";
  209 |   data.profile.headline = "Chuyên môn riêng tư";
  210 |   data.company.name = "Doanh nghiệp đã chỉnh sửa";
  211 |   data.posts.unshift({
  212 |     ...data.posts[0],
  213 |     id: "private-post",
  214 |     content: "Bài đăng riêng tư không hiển thị",
  215 |     audience: "Kết nối",
  216 |     own: true,
  217 |   });
  218 |   data.jobs.forEach((job) => {
  219 |     job.title = `Tên tuyển dụng cá nhân ${job.id}`;
  220 |     job.company = "Công ty trong tài khoản";
  221 |     job.status = "Nháp";
  222 |     job.saved = true;
  223 |   });
  224 |   data.jobs.unshift({
  225 |     ...data.jobs[0],
  226 |     id: "custom-active-job",
  227 |     title: "Tin riêng đã đăng không đưa vào quảng cáo",
  228 |     status: "Đang tuyển",
  229 |   });
  230 |   await page.goto("/");
  231 |   await page.evaluate(
  232 |     ({ key, saved }) => localStorage.setItem(key, JSON.stringify(saved)),
  233 |     { key: storageKey, saved: data },
  234 |   );
  235 |   await page.reload();
  236 |   await expectLanding(page);
  237 |   for (const text of [
  238 |     data.profile.name,
  239 |     data.profile.headline,
  240 |     data.company.name,
  241 |     data.posts[0].content,
  242 |     data.jobs[0].title,
  243 |     data.jobs[1].title,
  244 |     "Công ty trong tài khoản",
  245 |   ])
> 246 |     await expect(page.getByText(text, { exact: true })).toHaveCount(0);
      |                                                         ^ Error: expect(locator).toHaveCount(expected) failed
  247 |   await expect(
  248 |     page.locator(".landing-job-card, .landing-company-card"),
  249 |   ).toHaveCount(0);
  250 |   const before = await page.evaluate(
  251 |     (key) => localStorage.getItem(key),
  252 |     storageKey,
  253 |   );
  254 |   await page.goto("/posts/detail?id=private-post");
  255 |   await expectLanding(page, "/posts/detail?id=private-post");
  256 |   expect(
  257 |     await page.evaluate((key) => localStorage.getItem(key), storageKey),
  258 |   ).toBe(before);
  259 | });
  260 | 
  261 | test("registration and onboarding preserve the selected demo job", async ({
  262 |   page,
  263 | }) => {
  264 |   const job = demoJobs[1];
  265 |   await page.goto("/");
  266 |   await page.goto(`/jobs/detail?id=${job.id}`);
  267 |   await expectLanding(page, `/jobs/detail?id=${job.id}`);
  268 |   await page
  269 |     .locator("header")
  270 |     .getByRole("link", { name: "Đăng nhập", exact: true })
  271 |     .click();
  272 |   await expectLogin(page, `/jobs/detail?id=${job.id}`);
  273 |   await page
  274 |     .locator(".auth-switch")
  275 |     .getByRole("link", { name: "Đăng ký", exact: true })
  276 |     .click();
  277 |   expect(new URL(page.url()).searchParams.get("next")).toBe(
  278 |     `/jobs/detail?id=${job.id}`,
  279 |   );
  280 |   await page.getByLabel("Họ và tên").fill("Khách đăng ký mới");
  281 |   await page
  282 |     .getByRole("textbox", { name: /^Email/ })
  283 |     .fill("guest-register@example.com");
  284 |   await page.getByLabel(/^Mật khẩu/).fill("DemoPassword789!");
  285 |   await page.getByLabel("Nhập lại mật khẩu").fill("DemoPassword789!");
  286 |   await page.getByRole("checkbox").check();
  287 |   await page
  288 |     .getByRole("button", { name: "Tạo tài khoản", exact: true })
  289 |     .click();
  290 |   await expect(page).toHaveURL(/\/verify-email\?next=/);
  291 |   await page.getByLabel(/Mã xác minh/).fill("123456");
  292 |   await page
  293 |     .getByRole("button", { name: "Xác minh email", exact: true })
  294 |     .click();
  295 |   await expect(page).toHaveURL(/\/onboarding\?next=/);
  296 |   await page
  297 |     .getByRole("button", { name: "Bắt đầu khám phá", exact: true })
  298 |     .click();
  299 |   await expect(page).toHaveURL(new RegExp(`/jobs/detail\\?id=${job.id}$`));
  300 |   await expect(
  301 |     page.getByRole("heading", { name: job.title, exact: true }),
  302 |   ).toBeVisible();
  303 | });
  304 | 
  305 | test("unsafe return URLs are rejected and signed-in root visits follow the account role", async ({
  306 |   page,
  307 | }) => {
  308 |   test.setTimeout(90000);
  309 |   for (const next of [
  310 |     "https://untrusted.example/phishing",
  311 |     "//untrusted.example/path",
  312 |     "/\\untrusted.example/path",
  313 |   ]) {
  314 |     await page.goto(`/?next=${encodeURIComponent(next)}`);
  315 |     await expectLanding(page);
  316 |     const login = page
  317 |       .locator("header")
  318 |       .getByRole("link", { name: "Đăng nhập", exact: true });
  319 |     const href = new URL((await login.getAttribute("href"))!, page.url());
  320 |     expect(href.pathname).toBe("/login");
  321 |     expect(href.searchParams.get("next")).toBeNull();
  322 |     await page.goto(`/login?next=${encodeURIComponent(next)}`);
  323 |     await signIn(page);
  324 |     await expect(page).toHaveURL(/\/feed$/);
  325 |     await signOut(page);
  326 |   }
  327 |   for (const [role, home] of [
  328 |     ["Thành viên", "/feed"],
  329 |     ["Doanh nghiệp", "/company/jobs"],
  330 |     ["Quản trị viên", "/admin"],
  331 |   ] as const) {
  332 |     await page.goto("/login");
  333 |     await signIn(page, role);
  334 |     await expect.poll(() => new URL(page.url()).pathname).toBe(home);
  335 |     await page.goto("/");
  336 |     await expect.poll(() => new URL(page.url()).pathname).toBe(home);
  337 |     await expect(page.locator(".landing-page")).toHaveCount(0);
  338 |     await signOut(page);
  339 |   }
  340 | });
  341 | 
```