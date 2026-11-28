# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: network-demo.spec.ts >> older networks gain the new people once without replacing saved activity
- Location: tests\network-demo.spec.ts:7:5

# Error details

```
Error: expect(received).toEqual(expected) // deep equality

- Expected  -  0
+ Received  + 44

@@ -7,10 +7,11 @@
        "name": "Nguyễn Minh Anh",
        "role": "Thành viên",
        "status": "Đang hoạt động",
      },
      Object {
+       "companySlug": "lumi",
        "email": "company@aresa.demo",
        "id": "acc2",
        "joined": "12/09/2026",
        "name": "Trần Mai",
        "role": "Quản trị doanh nghiệp",
@@ -63,10 +64,11 @@
          "3 năm",
          "Có",
        ],
        "assignee": "Trần Mai",
        "company": "Lumi Technology",
+       "companySlug": "lumi",
        "cv": "Pham-Hoang-Nam.pdf",
        "date": "19/09/2026",
        "email": "nam@example.com",
        "headline": "Frontend Developer · 3 năm kinh nghiệm",
        "history": Array [
@@ -89,10 +91,11 @@
          "2 năm",
          "Có",
        ],
        "assignee": "Chưa phân công",
        "company": "Lumi Technology",
+       "companySlug": "lumi",
        "cv": "Do-Thao-Vy.pdf",
        "date": "21/09/2026",
        "email": "vy@example.com",
        "headline": "React Developer · 2 năm kinh nghiệm",
        "history": Array [
@@ -111,10 +114,11 @@
        "answers": Array [
          "Có, 3 năm",
        ],
        "assignee": "Trần Mai",
        "company": "Lumi Technology",
+       "companySlug": "lumi",
        "cv": "Le-Quoc-Bao.pdf",
        "date": "20/09/2026",
        "email": "bao@example.com",
        "headline": "Java Developer · 3 năm kinh nghiệm",
        "history": Array [
@@ -133,10 +137,44 @@
    "audit": Array [
      "21/09 · Tiếp nhận yêu cầu xác minh Lumi Technology",
      "20/09 · Khóa tài khoản Văn Thành vì spam",
    ],
    "company": Object {
+     "about": "Chúng mình xây dựng những sản phẩm số đơn giản, hữu ích và dễ tiếp cận. Tại Lumi, mỗi ý tưởng đều được lắng nghe và mỗi thành viên đều có cơ hội phát triển.",
+     "admins": Array [
+       Object {
+         "email": "company@aresa.demo",
+         "id": "ca1",
+         "name": "Trần Mai",
+         "role": "Quản trị viên chính",
+         "status": "Đang hoạt động",
+       },
+       Object {
+         "email": "hai@example.com",
+         "id": "ca2",
+         "name": "Nguyễn Hải",
+         "role": "Biên tập viên",
+         "status": "Đang hoạt động",
+       },
+     ],
+     "botSources": Array [
+       "Giới thiệu doanh nghiệp.pdf",
+       "Câu hỏi tuyển dụng thường gặp",
+     ],
+     "chatbot": true,
+     "following": false,
+     "handoffRule": "Chuyển khi ứng viên yêu cầu hoặc chưa có câu trả lời trong tài liệu.",
+     "industry": "Công nghệ thông tin",
+     "location": "Đà Nẵng, Việt Nam",
+     "name": "Lumi Technology",
+     "size": "51–200 nhân viên",
+     "slug": "lumi",
+     "verified": false,
+     "website": "https://example.com",
+   },
+   "companyProfiles": Array [
+     Object {
        "about": "Chúng mình xây dựng những sản phẩm số đơn giản, hữu ích và dễ tiếp cận. Tại Lumi, mỗi ý tưởng đều được lắng nghe và mỗi thành viên đều có cơ hội phát triển.",
        "admins": Array [
          Object {
            "email": "company@aresa.demo",
            "id": "ca1",
@@ -165,10 +203,11 @@
        "size": "51–200 nhân viên",
        "slug": "lumi",
        "verified": false,
        "website": "https://example.com",
      },
+   ],
    "conversations": Array [
      Object {
        "archived": false,
        "business": false,
        "color": "peach",
@@ -245,10 +284,11 @@
      },
      Object {
        "archived": false,
        "business": true,
        "color": "pink",
+       "companySlug": "lumi",
        "handoff": true,
        "headline": "Ứng viên · Frontend Developer",
        "id": "m4",
        "initials": "TV",
        "messages": Array [
@@ -308,10 +348,11 @@
        "benefits": "Lịch làm việc linh hoạt, 3 ngày tại văn phòng.
  Ngân sách học tập và thiết bị làm việc.
  Đội ngũ cởi mở, hỗ trợ phát triển nghề nghiệp.",
        "color": "blue",
        "company": "Lumi Technology",
+       "companySlug": "lumi",
        "criteria": "React, TypeScript; ưu tiên Next.js và kinh nghiệm làm sản phẩm",
        "deadline": "2026-12-31",
        "description": "Cùng đội ngũ sản phẩm xây dựng các ứng dụng web hữu ích. Bạn sẽ phát triển giao diện bằng React và Next.js, làm việc với designer và phối hợp cùng nhóm backend.",
        "featured": true,
        "id": "j1",
@@ -402,10 +443,11 @@
      },
      Object {
        "benefits": "Thiết bị làm việc và ngân sách học tập.",
        "color": "blue",
        "company": "Lumi Technology",
+       "companySlug": "lumi",
        "criteria": "Java và Spring Boot",
        "deadline": "2026-12-15",
        "description": "Xây dựng các dịch vụ backend đáng tin cậy cho nền tảng của chúng mình.",
        "id": "j4",
        "initials": "L",
@@ -431,10 +473,11 @@
      },
      Object {
        "benefits": "Được hướng dẫn bởi designer nhiều kinh nghiệm.",
        "color": "blue",
        "company": "Lumi Technology",
+       "companySlug": "lumi",
        "criteria": "Figma",
        "deadline": "2026-12-30",
        "description": "Cơ hội thực tập cho những bạn yêu thích thiết kế sản phẩm.",
        "id": "j5",
        "initials": "L",
@@ -1090,10 +1133,11 @@
      },
    ],
    "requests": Array [
      Object {
        "company": "Lumi Technology",
+       "companySlug": "lumi",
        "date": "21/09/2026",
        "evidence": "Giay-dang-ky-doanh-nghiep.pdf",
        "id": "req1",
        "kind": "Xác minh",
        "sender": "Trần Mai",
```

# Page snapshot

```yaml
- generic [active] [ref=f1e1]:
  - alert [ref=f1e2]
  - link "Chuyển đến nội dung chính" [ref=f1e3] [cursor=pointer]:
    - /url: "#main-content"
  - banner [ref=f1e4]:
    - generic [ref=f1e5]:
      - link "Aresa — về bảng tin" [ref=f1e6] [cursor=pointer]:
        - /url: /feed
        - generic [ref=f1e7]: a
        - generic [ref=f1e9]: aresa.
      - textbox "Tìm công việc, kỹ năng" [ref=f1e14]:
        - /placeholder: Tìm kiếm trên Aresa
      - navigation "Điều hướng chính" [ref=f1e15]:
        - link "Bảng tin" [ref=f1e16] [cursor=pointer]:
          - /url: /feed
        - link "Mạng lưới" [ref=f1e22] [cursor=pointer]:
          - /url: /network
        - link "Việc làm" [ref=f1e30] [cursor=pointer]:
          - /url: /jobs
        - link "Tin nhắn" [ref=f1e36] [cursor=pointer]:
          - /url: /messages
        - link "Thông báo" [ref=f1e41] [cursor=pointer]:
          - /url: /notifications
      - button "Mở menu tài khoản" [ref=f1e49] [cursor=pointer]
  - main [ref=f1e54]:
    - generic [ref=f1e55]:
      - complementary "Tổng quan mạng lưới" [ref=f1e56]:
        - generic [ref=f1e57]:
          - heading "Tổng quan về mạng lưới" [level=2] [ref=f1e64]
          - generic [ref=f1e65]:
            - 'link "Lời mời đã gửi: 2" [ref=f1e66] [cursor=pointer]':
              - /url: /network/invitations?tab=sent
              - strong [ref=f1e67]: "2"
              - generic [ref=f1e68]: Đã gửi lời mời
            - 'link "Kết nối: 3" [ref=f1e69] [cursor=pointer]':
              - /url: /network?tab=connected
              - strong [ref=f1e70]: "3"
              - generic [ref=f1e71]: Kết nối
            - 'link "Đang theo dõi: 3" [ref=f1e72] [cursor=pointer]':
              - /url: /network?tab=following
              - strong [ref=f1e73]: "3"
              - generic [ref=f1e74]: Đang theo dõi
          - link "Quản lý lời mời" [ref=f1e75] [cursor=pointer]:
            - /url: /network/invitations
        - paragraph [ref=f1e78]: Aresa · Kết nối để tiến xa
      - region "Kết nối nghề nghiệp" [ref=f1e79]:
        - generic [ref=f1e80]:
          - heading "Bạn có 2 lời mời đang chờ" [level=1] [ref=f1e87]
          - link "Quản lý" [ref=f1e88] [cursor=pointer]:
            - /url: /network/invitations
        - generic [ref=f1e91]:
          - generic [ref=f1e92]:
            - generic [ref=f1e93]:
              - heading "Những người bạn có thể biết" [level=2] [ref=f1e94]
              - generic [ref=f1e95]: 18 người
            - textbox "Tìm người trong mạng lưới" [ref=f1e101]:
              - /placeholder: Tìm tên, chuyên môn, công ty
          - tablist [ref=f1e102]:
            - tab "Gợi ý cho bạn" [selected] [ref=f1e103] [cursor=pointer]
            - tab "Đã kết nối" [ref=f1e104] [cursor=pointer]
            - tab "Đang theo dõi" [ref=f1e105] [cursor=pointer]
          - generic "Những người bạn có thể biết" [ref=f1e106]:
            - generic [ref=f1e107]:
              - button "Bỏ gợi ý Nguyễn Tuấn Kiệt" [ref=f1e109] [cursor=pointer]
              - link "Xem hồ sơ Nguyễn Tuấn Kiệt" [ref=f1e113] [cursor=pointer]:
                - /url: /network/profile?id=u7
                - generic [ref=f1e115]:
                  - heading "Nguyễn Tuấn Kiệt" [level=3] [ref=f1e116]
                  - paragraph [ref=f1e117]: Frontend Developer
                  - paragraph [ref=f1e118]: Lumi Technology
                  - generic [ref=f1e119]: 7 kết nối chung
              - generic [ref=f1e125]:
                - button "+ Kết nối" [ref=f1e126] [cursor=pointer]
                - button "Theo dõi" [ref=f1e127] [cursor=pointer]
            - generic [ref=f1e128]:
              - button "Bỏ gợi ý Phạm Ngọc Hân" [ref=f1e130] [cursor=pointer]
              - link "Xem hồ sơ Phạm Ngọc Hân" [ref=f1e134] [cursor=pointer]:
                - /url: /network/profile?id=u8
                - generic [ref=f1e136]:
                  - heading "Phạm Ngọc Hân" [level=3] [ref=f1e137]
                  - paragraph [ref=f1e138]: Product Designer
                  - paragraph [ref=f1e139]: Orbit Labs
                  - generic [ref=f1e140]: 11 kết nối chung
              - generic [ref=f1e146]:
                - button "+ Kết nối" [ref=f1e147] [cursor=pointer]
                - button "Theo dõi" [ref=f1e148] [cursor=pointer]
            - generic [ref=f1e149]:
              - button "Bỏ gợi ý Trần Gia Phúc" [ref=f1e151] [cursor=pointer]
              - link "Xem hồ sơ Trần Gia Phúc" [ref=f1e155] [cursor=pointer]:
                - /url: /network/profile?id=u9
                - generic [ref=f1e157]:
                  - heading "Trần Gia Phúc" [level=3] [ref=f1e158]
                  - paragraph [ref=f1e159]: Backend Developer
                  - paragraph [ref=f1e160]: Nova Digital
                  - generic [ref=f1e161]: 4 kết nối chung
              - generic [ref=f1e167]:
                - button "+ Kết nối" [ref=f1e168] [cursor=pointer]
                - button "Theo dõi" [ref=f1e169] [cursor=pointer]
            - generic [ref=f1e170]:
              - button "Bỏ gợi ý Lê Phương Thảo" [ref=f1e172] [cursor=pointer]
              - link "Xem hồ sơ Lê Phương Thảo" [ref=f1e176] [cursor=pointer]:
                - /url: /network/profile?id=u10
                - generic [ref=f1e178]:
                  - heading "Lê Phương Thảo" [level=3] [ref=f1e179]
                  - paragraph [ref=f1e180]: QA Engineer
                  - paragraph [ref=f1e181]: MB Bank
                  - generic [ref=f1e182]: 9 kết nối chung
              - generic [ref=f1e188]:
                - button "+ Kết nối" [ref=f1e189] [cursor=pointer]
                - button "Theo dõi" [ref=f1e190] [cursor=pointer]
            - generic [ref=f1e191]:
              - button "Bỏ gợi ý Hoàng Minh Quân" [ref=f1e193] [cursor=pointer]
              - link "Xem hồ sơ Hoàng Minh Quân" [ref=f1e197] [cursor=pointer]:
                - /url: /network/profile?id=u11
                - generic [ref=f1e199]:
                  - heading "Hoàng Minh Quân" [level=3] [ref=f1e200]
                  - paragraph [ref=f1e201]: Mobile Developer
                  - paragraph [ref=f1e202]: Orbit Labs
                  - generic [ref=f1e203]: 6 kết nối chung
              - generic [ref=f1e209]:
                - button "+ Kết nối" [ref=f1e210] [cursor=pointer]
                - button "Theo dõi" [ref=f1e211] [cursor=pointer]
            - generic [ref=f1e212]:
              - button "Bỏ gợi ý Nguyễn Khánh Ngọc" [ref=f1e214] [cursor=pointer]
              - link "Xem hồ sơ Nguyễn Khánh Ngọc" [ref=f1e218] [cursor=pointer]:
                - /url: /network/profile?id=u12
                - generic [ref=f1e220]:
                  - heading "Nguyễn Khánh Ngọc" [level=3] [ref=f1e221]
                  - paragraph [ref=f1e222]: Data Analyst
                  - paragraph [ref=f1e223]: Lumi Technology
                  - generic [ref=f1e224]: 13 kết nối chung
              - generic [ref=f1e230]:
                - button "+ Kết nối" [ref=f1e231] [cursor=pointer]
                - button "Theo dõi" [ref=f1e232] [cursor=pointer]
            - generic [ref=f1e233]:
              - button "Bỏ gợi ý Đặng Quốc Dũng" [ref=f1e235] [cursor=pointer]
              - link "Xem hồ sơ Đặng Quốc Dũng" [ref=f1e239] [cursor=pointer]:
                - /url: /network/profile?id=u13
                - generic [ref=f1e241]:
                  - heading "Đặng Quốc Dũng" [level=3] [ref=f1e242]
                  - paragraph [ref=f1e243]: DevOps Engineer
                  - paragraph [ref=f1e244]: Nova Digital
                  - generic [ref=f1e245]: 3 kết nối chung
              - generic [ref=f1e251]:
                - button "+ Kết nối" [ref=f1e252] [cursor=pointer]
                - button "Theo dõi" [ref=f1e253] [cursor=pointer]
            - generic [ref=f1e254]:
              - button "Bỏ gợi ý Vũ Thu Hà" [ref=f1e256] [cursor=pointer]
              - link "Xem hồ sơ Vũ Thu Hà" [ref=f1e260] [cursor=pointer]:
                - /url: /network/profile?id=u14
                - generic [ref=f1e262]:
                  - heading "Vũ Thu Hà" [level=3] [ref=f1e263]
                  - paragraph [ref=f1e264]: HR Specialist
                  - paragraph [ref=f1e265]: Lumi Technology
                  - generic [ref=f1e266]: 18 kết nối chung
              - generic [ref=f1e272]:
                - button "+ Kết nối" [ref=f1e273] [cursor=pointer]
                - button "Theo dõi" [ref=f1e274] [cursor=pointer]
            - generic [ref=f1e275]:
              - button "Bỏ gợi ý Bùi Đức Long" [ref=f1e277] [cursor=pointer]
              - link "Xem hồ sơ Bùi Đức Long" [ref=f1e281] [cursor=pointer]:
                - /url: /network/profile?id=u15
                - generic [ref=f1e283]:
                  - heading "Bùi Đức Long" [level=3] [ref=f1e284]
                  - paragraph [ref=f1e285]: Security Engineer
                  - paragraph [ref=f1e286]: MB Bank
                  - generic [ref=f1e287]: 5 kết nối chung
              - generic [ref=f1e293]:
                - button "+ Kết nối" [ref=f1e294] [cursor=pointer]
                - button "Theo dõi" [ref=f1e295] [cursor=pointer]
            - generic [ref=f1e296]:
              - button "Bỏ gợi ý Trần Yến Nhi" [ref=f1e298] [cursor=pointer]
              - link "Xem hồ sơ Trần Yến Nhi" [ref=f1e302] [cursor=pointer]:
                - /url: /network/profile?id=u16
                - generic [ref=f1e304]:
                  - heading "Trần Yến Nhi" [level=3] [ref=f1e305]
                  - paragraph [ref=f1e306]: Business Analyst
                  - paragraph [ref=f1e307]: Nova Digital
                  - generic [ref=f1e308]: 10 kết nối chung
              - generic [ref=f1e314]:
                - button "+ Kết nối" [ref=f1e315] [cursor=pointer]
                - button "Theo dõi" [ref=f1e316] [cursor=pointer]
            - generic [ref=f1e317]:
              - button "Bỏ gợi ý Phan Nhật Minh" [ref=f1e319] [cursor=pointer]
              - link "Xem hồ sơ Phan Nhật Minh" [ref=f1e323] [cursor=pointer]:
                - /url: /network/profile?id=u17
                - generic [ref=f1e325]:
                  - heading "Phan Nhật Minh" [level=3] [ref=f1e326]
                  - paragraph [ref=f1e327]: Data Engineer
                  - paragraph [ref=f1e328]: Orbit Labs
                  - generic [ref=f1e329]: 8 kết nối chung
              - generic [ref=f1e335]:
                - button "+ Kết nối" [ref=f1e336] [cursor=pointer]
                - button "Theo dõi" [ref=f1e337] [cursor=pointer]
            - generic [ref=f1e338]:
              - button "Bỏ gợi ý Đỗ Bích Ngân" [ref=f1e340] [cursor=pointer]
              - link "Xem hồ sơ Đỗ Bích Ngân" [ref=f1e344] [cursor=pointer]:
                - /url: /network/profile?id=u18
                - generic [ref=f1e346]:
                  - heading "Đỗ Bích Ngân" [level=3] [ref=f1e347]
                  - paragraph [ref=f1e348]: Frontend Developer
                  - paragraph [ref=f1e349]: Nova Digital
                  - generic [ref=f1e350]: 14 kết nối chung
              - generic [ref=f1e356]:
                - button "+ Kết nối" [ref=f1e357] [cursor=pointer]
                - button "Theo dõi" [ref=f1e358] [cursor=pointer]
            - generic [ref=f1e359]:
              - button "Bỏ gợi ý Lý Anh Khoa" [ref=f1e361] [cursor=pointer]
              - link "Xem hồ sơ Lý Anh Khoa" [ref=f1e365] [cursor=pointer]:
                - /url: /network/profile?id=u19
                - generic [ref=f1e367]:
                  - heading "Lý Anh Khoa" [level=3] [ref=f1e368]
                  - paragraph [ref=f1e369]: Backend Developer
                  - paragraph [ref=f1e370]: MB Bank
                  - generic [ref=f1e371]: 2 kết nối chung
              - generic [ref=f1e377]:
                - button "+ Kết nối" [ref=f1e378] [cursor=pointer]
                - button "Theo dõi" [ref=f1e379] [cursor=pointer]
            - generic [ref=f1e380]:
              - button "Bỏ gợi ý Nguyễn Thanh Trúc" [ref=f1e382] [cursor=pointer]
              - link "Xem hồ sơ Nguyễn Thanh Trúc" [ref=f1e386] [cursor=pointer]:
                - /url: /network/profile?id=u20
                - generic [ref=f1e388]:
                  - heading "Nguyễn Thanh Trúc" [level=3] [ref=f1e389]
                  - paragraph [ref=f1e390]: UX/UI Designer
                  - paragraph [ref=f1e391]: Lumi Technology
                  - generic [ref=f1e392]: 16 kết nối chung
              - generic [ref=f1e398]:
                - button "+ Kết nối" [ref=f1e399] [cursor=pointer]
                - button "Theo dõi" [ref=f1e400] [cursor=pointer]
            - generic [ref=f1e401]:
              - button "Bỏ gợi ý Võ Thành Đạt" [ref=f1e403] [cursor=pointer]
              - link "Xem hồ sơ Võ Thành Đạt" [ref=f1e407] [cursor=pointer]:
                - /url: /network/profile?id=u21
                - generic [ref=f1e409]:
                  - heading "Võ Thành Đạt" [level=3] [ref=f1e410]
                  - paragraph [ref=f1e411]: Mobile Developer
                  - paragraph [ref=f1e412]: Nova Digital
                  - generic [ref=f1e413]: 12 kết nối chung
              - generic [ref=f1e419]:
                - button "+ Kết nối" [ref=f1e420] [cursor=pointer]
                - button "Theo dõi" [ref=f1e421] [cursor=pointer]
            - generic [ref=f1e422]:
              - button "Bỏ gợi ý Phạm Hoài An" [ref=f1e424] [cursor=pointer]
              - link "Xem hồ sơ Phạm Hoài An" [ref=f1e428] [cursor=pointer]:
                - /url: /network/profile?id=u22
                - generic [ref=f1e430]:
                  - heading "Phạm Hoài An" [level=3] [ref=f1e431]
                  - paragraph [ref=f1e432]: QA Automation Engineer
                  - paragraph [ref=f1e433]: Orbit Labs
                  - generic [ref=f1e434]: 6 kết nối chung
              - generic [ref=f1e440]:
                - button "+ Kết nối" [ref=f1e441] [cursor=pointer]
                - button "Theo dõi" [ref=f1e442] [cursor=pointer]
            - generic [ref=f1e443]:
              - button "Bỏ gợi ý Lê Quang Vinh" [ref=f1e445] [cursor=pointer]
              - link "Xem hồ sơ Lê Quang Vinh" [ref=f1e449] [cursor=pointer]:
                - /url: /network/profile?id=u23
                - generic [ref=f1e451]:
                  - heading "Lê Quang Vinh" [level=3] [ref=f1e452]
                  - paragraph [ref=f1e453]: DevOps Engineer
                  - paragraph [ref=f1e454]: Lumi Technology
                  - generic [ref=f1e455]: 15 kết nối chung
              - generic [ref=f1e461]:
                - button "+ Kết nối" [ref=f1e462] [cursor=pointer]
                - button "Theo dõi" [ref=f1e463] [cursor=pointer]
            - generic [ref=f1e464]:
              - button "Bỏ gợi ý Dương Mỹ Duyên" [ref=f1e466] [cursor=pointer]
              - link "Xem hồ sơ Dương Mỹ Duyên" [ref=f1e470] [cursor=pointer]:
                - /url: /network/profile?id=u24
                - generic [ref=f1e472]:
                  - heading "Dương Mỹ Duyên" [level=3] [ref=f1e473]
                  - paragraph [ref=f1e474]: Product Manager
                  - paragraph [ref=f1e475]: MB Bank
                  - generic [ref=f1e476]: 17 kết nối chung
              - generic [ref=f1e482]:
                - button "+ Kết nối" [ref=f1e483] [cursor=pointer]
                - button "Theo dõi" [ref=f1e484] [cursor=pointer]
```

# Test source

```ts
  1   | import { expect, test } from "@playwright/test";
  2   | import { initialData } from "../src/lib/seed";
  3   | import { extraNetworkDemoPeople } from "../src/lib/network-demo-people";
  4   | 
  5   | const storageKey = "aresa.frontend.v1";
  6   | 
  7   | test("older networks gain the new people once without replacing saved activity", async ({
  8   |   page,
  9   | }) => {
  10  |   const legacy = structuredClone(initialData);
  11  |   legacy.session = {
  12  |     name: legacy.profile.name,
  13  |     email: "member@aresa.demo",
  14  |     role: "member",
  15  |   };
  16  |   legacy.people = legacy.people.filter(
  17  |     (person) => Number(person.id.slice(1)) <= 6,
  18  |   );
  19  |   legacy.people[0].relation = "connected";
  20  |   legacy.people[0].followed = true;
  21  |   legacy.people[1].relation = "sent";
  22  |   legacy.people.push({
  23  |     ...legacy.people[0],
  24  |     id: "custom-person",
  25  |     name: "Hồ sơ đã tự thêm",
  26  |   });
  27  |   legacy.profile.about = "Giới thiệu đã lưu trước khi thêm người demo.";
  28  |   legacy.posts[0].likes = 77;
  29  |   legacy.jobs[0].title = "Vị trí đã tự chỉnh sửa";
  30  | 
  31  |   await page.goto("/");
  32  |   await page.evaluate(
  33  |     ({ key, data }) => localStorage.setItem(key, JSON.stringify(data)),
  34  |     { key: storageKey, data: legacy },
  35  |   );
  36  |   await page.goto("/network");
  37  |   await expect(page.locator(".network-person-card")).toHaveCount(18);
  38  |   const saved = await page.evaluate(
  39  |     (key) => JSON.parse(localStorage.getItem(key)!),
  40  |     storageKey,
  41  |   );
> 42  |   expect(saved).toEqual({
      |                 ^ Error: expect(received).toEqual(expected) // deep equality
  43  |     ...legacy,
  44  |     people: [...legacy.people, ...extraNetworkDemoPeople],
  45  |   });
  46  |   await page.reload();
  47  |   await expect(page.locator(".network-person-card")).toHaveCount(18);
  48  |   expect(
  49  |     await page.evaluate(
  50  |       (key) => JSON.parse(localStorage.getItem(key)!),
  51  |       storageKey,
  52  |     ),
  53  |   ).toEqual(saved);
  54  | 
  55  |   const kiet = page
  56  |     .locator(".network-person-card")
  57  |     .filter({ hasText: "Nguyễn Tuấn Kiệt" });
  58  |   await kiet.getByRole("button", { name: "Theo dõi", exact: true }).click();
  59  |   await kiet.getByRole("button", { name: "+ Kết nối", exact: true }).click();
  60  |   await page.goto("/network/invitations?tab=sent");
  61  |   await expect(
  62  |     kiet.getByRole("button", { name: "Thu hồi lời mời" }),
  63  |   ).toBeVisible();
  64  |   await page.reload();
  65  |   const people = await page.evaluate(
  66  |     (key) => JSON.parse(localStorage.getItem(key)!).people,
  67  |     storageKey,
  68  |   );
  69  |   expect(people).toHaveLength(25);
  70  |   expect(
  71  |     people.find((person: { id: string }) => person.id === "u7"),
  72  |   ).toMatchObject({ relation: "sent", followed: true });
  73  |   expect(people.slice(0, legacy.people.length)).toEqual(legacy.people);
  74  | });
  75  | 
  76  | test("new demo people appear after login with photos, searchable roles and individual profiles", async ({
  77  |   page,
  78  | }) => {
  79  |   const legacy = structuredClone(initialData);
  80  |   legacy.people = legacy.people.slice(0, 6);
  81  |   await page.goto("/login");
  82  |   await page.evaluate(
  83  |     ({ key, data }) => localStorage.setItem(key, JSON.stringify(data)),
  84  |     { key: storageKey, data: legacy },
  85  |   );
  86  |   await page.reload();
  87  |   await page.getByRole("button", { name: "Thành viên", exact: true }).click();
  88  |   await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  89  |   await expect(
  90  |     page.getByRole("button", { name: "Mở menu tài khoản" }),
  91  |   ).toBeVisible();
  92  |   await page.goto("/network");
  93  |   await expect(page.locator(".network-person-card")).toHaveCount(20);
  94  |   await expect(page.locator(".network-person-profile .avatar img")).toHaveCount(
  95  |     20,
  96  |   );
  97  |   await expect
  98  |     .poll(() =>
  99  |       page
  100 |         .locator(".network-person-profile .avatar img")
  101 |         .evaluateAll((images) =>
  102 |           images.every(
  103 |             (image) =>
  104 |               (image as HTMLImageElement).complete &&
  105 |               (image as HTMLImageElement).naturalWidth === 512,
  106 |           ),
  107 |         ),
  108 |     )
  109 |     .toBe(true);
  110 |   await page
  111 |     .getByRole("textbox", { name: "Tìm người trong mạng lưới" })
  112 |     .fill("QA");
  113 |   await expect(page.locator(".network-person-card")).toHaveCount(2);
  114 |   await page.getByRole("link", { name: "Xem hồ sơ Phạm Hoài An" }).click();
  115 |   await expect(page).toHaveURL(/\/network\/profile\?id=u22$/);
  116 |   await expect(
  117 |     page.getByRole("heading", { name: "Phạm Hoài An", exact: true }),
  118 |   ).toBeVisible();
  119 |   await expect(page.locator(".candidate-about")).toContainText(
  120 |     "kiểm thử tự động",
  121 |   );
  122 |   await expect(page.locator(".candidate-skills")).toContainText("Playwright");
  123 |   await expect(
  124 |     page.locator(".candidate-avatar-row .avatar img"),
  125 |   ).toHaveAttribute("src", "/demo/people/hoai-an.jpg");
  126 | 
  127 |   await page.setViewportSize({ width: 390, height: 844 });
  128 |   await page.goto("/network");
  129 |   await expect(page.locator(".network-person-card")).toHaveCount(20);
  130 |   await expect
  131 |     .poll(() =>
  132 |       page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
  133 |     )
  134 |     .toBe(true);
  135 | });
  136 | 
```