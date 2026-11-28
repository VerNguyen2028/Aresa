# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: auth-completion.spec.ts >> password change updates credentials and rejects the old password
- Location: tests\integration-gaps\auth-completion.spec.ts:35:5

# Error details

```
Error: Mật khẩu cũ phải bị từ chối sau khi đổi mật khẩu

expect(locator).toBeVisible() failed

Locator: getByRole('alert').filter({ hasText: /Email hoặc mật khẩu chưa đúng/ })
Expected: visible
Timeout: 5000ms
Error: element(s) not found

Call log:
  - Mật khẩu cũ phải bị từ chối sau khi đổi mật khẩu getByRole('alert').filter({ hasText: /Email hoặc mật khẩu chưa đúng/ }) with timeout 5000ms
  - waiting for getByRole('alert').filter({ hasText: /Email hoặc mật khẩu chưa đúng/ })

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
- complementary "Điều hướng khu vực":
  - link "Nguyễn Minh Anh":
    - /url: /profile
    - strong: Nguyễn Minh Anh
  - paragraph: Frontend Developer · React & Next.js
  - text: Đà Nẵng, Việt Nam Hồ sơ của bạn
  - navigation:
    - link "Bảng tin":
      - /url: /feed
      - img
      - text: Bảng tin
    - link "Mạng lưới":
      - /url: /network
      - img
      - text: Mạng lưới
    - link "Việc làm":
      - /url: /jobs
      - img
      - text: Việc làm
    - link "CV của tôi":
      - /url: /cv
      - img
      - text: CV của tôi
    - link "Đã ứng tuyển":
      - /url: /applications
      - img
      - text: Đã ứng tuyển
    - link "Việc làm đã lưu":
      - /url: /jobs/saved
      - img
      - text: Việc làm đã lưu
    - link "Bài viết đã lưu":
      - /url: /saved-posts
      - img
      - text: Bài viết đã lưu
  - text: Aresa © 2026 Bản trải nghiệm
- main:
  - heading "Bảng tin" [level=1]
  - button "Hôm nay bạn muốn chia sẻ điều gì?"
  - link "Ảnh / Bài viết":
    - /url: /posts/new
    - img
    - text: Ảnh / Bài viết
  - link "Khám phá việc làm":
    - /url: /jobs
    - img
    - text: Khám phá việc làm
  - link "Viết bài":
    - /url: /posts/new
    - text: Viết bài
    - img
  - text: Sắp xếp theo
  - combobox "Sắp xếp bảng tin":
    - option "Mới nhất" [selected]
    - option "Nổi bật"
  - heading "Lumi Technology" [level=3]
  - paragraph: Công nghệ phần mềm · Đà Nẵng
  - text: Doanh nghiệp · 30 phút trước · Công khai
  - button "Tùy chọn bài viết của Lumi Technology":
    - img
  - paragraph: Một sản phẩm tốt bắt đầu từ những cuộc trò chuyện thật rõ ràng. Trong buổi làm việc tuần này, nhóm thiết kế và kỹ thuật cùng thử lại luồng đăng ký, ghi nhận từng điểm người dùng còn bối rối rồi chọn một vấn đề để giải quyết trước. Chúng mình đang tìm thêm đồng đội Frontend yêu thích React, biết lắng nghe phản hồi và sẵn sàng chia sẻ cách làm của mình. Bạn quan tâm đến cách nhóm phối hợp mỗi ngày? Cùng trao đổi ở phần bình luận nhé!
  - button "Xem thêm"
  - paragraph: "#ĐồngĐộiMới"
  - region "Ảnh trong bài viết của Lumi Technology":
    - 'button "Xem ảnh 1 của Lumi Technology: Nhóm đồng nghiệp trao đổi trong buổi làm việc chung"':
      - img "Nhóm đồng nghiệp trao đổi trong buổi làm việc chung"
    - 'button "Xem ảnh 2 của Lumi Technology: Góc làm việc với máy tính, màn hình và sổ ghi chép"':
      - img "Góc làm việc với máy tính, màn hình và sổ ghi chép"
    - text: 1 / 2 ảnh
    - button "Ảnh trước" [disabled]:
      - img
    - button "Ảnh tiếp theo":
      - img
  - img
  - text: 64 lượt thích
  - link "3 bình luận":
    - /url: /posts/detail?id=feed-demo-1
  - button "Thích":
    - img
    - text: Thích
  - button "Bình luận":
    - img
    - text: Bình luận
  - button "Chia sẻ":
    - img
    - text: Chia sẻ
  - button "Lưu":
    - img
    - text: Lưu
  - heading "Trần Hà Linh" [level=3]:
    - link "Trần Hà Linh":
      - /url: /network/profile?id=u1
  - paragraph: Product Designer tại Mono Studio
  - text: 1 giờ trước · Công khai
  - button "Tùy chọn bài viết của Trần Hà Linh":
    - img
  - paragraph: "Hôm nay mình mang một bản thiết kế chưa hoàn thiện vào buổi góp ý. Thay vì hỏi “giao diện này đã đẹp chưa?”, mình nhờ mọi người thử tìm một tính năng và nói thành tiếng điều họ đang nghĩ. Chỉ vài phút là những chỗ cần sửa đã rõ hơn rất nhiều. Điều mình học được: đừng chờ mọi thứ thật chỉn chu mới xin phản hồi. Một nguyên mẫu đơn giản, đúng câu hỏi và một người chịu thử giúp mình tiến nhanh hơn. Các bạn thường bắt đầu buổi kiểm thử như thế nào?"
  - button "Xem thêm"
  - paragraph: "#ChuyệnLàmSảnPhẩm"
  - region "Ảnh trong bài viết của Trần Hà Linh":
    - 'button "Xem ảnh 1 của Trần Hà Linh: Buổi trao đổi và xem xét các ý tưởng thiết kế sản phẩm"':
      - img "Buổi trao đổi và xem xét các ý tưởng thiết kế sản phẩm"
  - img
  - text: 48 lượt thích
  - link "0 bình luận":
    - /url: /posts/detail?id=feed-demo-2
  - button "Thích":
    - img
    - text: Thích
  - button "Bình luận":
    - img
    - text: Bình luận
  - button "Chia sẻ":
    - img
    - text: Chia sẻ
  - button "Lưu":
    - img
    - text: Lưu
  - heading "Mono Studio" [level=3]
  - paragraph: Thiết kế sản phẩm số · TP. Hồ Chí Minh
  - text: Doanh nghiệp · 2 giờ trước · Công khai
  - button "Tùy chọn bài viết của Mono Studio":
    - img
  - paragraph: "Ở Mono, buổi chia sẻ thiết kế không chỉ dành cho designer. Lập trình viên mang đến góc nhìn về cách xây dựng, người làm sản phẩm đặt câu hỏi về nhu cầu, còn nhóm thiết kế giải thích lý do đằng sau từng lựa chọn. Những ý kiến khác nhau giúp cả nhóm hiểu cùng một vấn đề. Tuần này, chủ đề của chúng mình là làm cho các biểu mẫu dễ đọc hơn: nhãn rõ nghĩa, thông báo lỗi đúng lúc và bớt những trường không thật sự cần thiết. Một thay đổi nhỏ cũng đáng để cùng nhau xem lại."
  - button "Xem thêm"
  - paragraph: "#MộtNgàyỞMono"
  - region "Ảnh trong bài viết của Mono Studio":
    - 'button "Xem ảnh 1 của Mono Studio: Bàn làm việc được sắp xếp với máy tính và thiết bị thiết kế"':
      - img "Bàn làm việc được sắp xếp với máy tính và thiết bị thiết kế"
    - 'button "Xem ảnh 2 của Mono Studio: Các thành viên cùng thảo luận về ý tưởng thiết kế"':
      - img "Các thành viên cùng thảo luận về ý tưởng thiết kế"
    - text: 1 / 2 ảnh
    - button "Ảnh trước" [disabled]:
      - img
    - button "Ảnh tiếp theo":
      - img
  - img
  - text: 82 lượt thích
  - link "0 bình luận":
    - /url: /posts/detail?id=feed-demo-3
  - button "Thích":
    - img
    - text: Thích
  - button "Bình luận":
    - img
    - text: Bình luận
  - button "Chia sẻ":
    - img
    - text: Chia sẻ
  - button "Lưu":
    - img
    - text: Lưu
  - heading "Nguyễn Đức Huy" [level=3]:
    - link "Nguyễn Đức Huy":
      - /url: /network/profile?id=u2
  - paragraph: Software Engineer tại Nova Digital
  - text: 3 giờ trước · Công khai
  - button "Tùy chọn bài viết của Nguyễn Đức Huy":
    - img
  - paragraph: "Có một thói quen giúp mình bớt áp lực khi nhận phần việc mới: viết lại điều mình đã hiểu trước khi bắt đầu code. Chỉ một đoạn ngắn về đầu vào, kết quả mong đợi và những câu hỏi chưa rõ cũng giúp cuộc trao đổi với đồng đội cụ thể hơn. Hôm nay mình phát hiện một giả định sai ngay ở bước này, thay vì sau khi hoàn thành cả tính năng. Kinh nghiệm rút ra là hỏi sớm không làm mình chậm đi. Nó giúp cả nhóm đỡ phải quay lại sửa những điều đáng lẽ có thể làm rõ từ đầu."
  - button "Xem thêm"
  - paragraph: "#GócLậpTrình"
  - region "Ảnh trong bài viết của Nguyễn Đức Huy":
    - 'button "Xem ảnh 1 của Nguyễn Đức Huy: Lập trình viên làm việc với máy tính tại bàn"':
      - img "Lập trình viên làm việc với máy tính tại bàn"
  - img
  - text: 37 lượt thích
  - link "0 bình luận":
    - /url: /posts/detail?id=feed-demo-4
  - button "Thích":
    - img
    - text: Thích
  - button "Bình luận":
    - img
    - text: Bình luận
  - button "Chia sẻ":
    - img
    - text: Chia sẻ
  - button "Lưu":
    - img
    - text: Lưu
  - heading "Nova Digital" [level=3]
  - paragraph: Phát triển sản phẩm số · Hà Nội
  - text: Doanh nghiệp · 4 giờ trước · Công khai
  - button "Tùy chọn bài viết của Nova Digital":
    - img
  - paragraph: "Buổi chia sẻ nội bộ tuần này bắt đầu bằng một câu hỏi rất quen: làm sao để góp ý code mà người nhận thấy dễ trao đổi? Mỗi thành viên mang đến một ví dụ đã gặp, cùng viết lại lời nhận xét theo cách rõ ý, có lý do và gợi mở hướng xử lý. Chúng mình muốn việc đọc code của nhau trở thành cơ hội học hỏi hằng ngày. Không cần phải có một bài trình bày thật dài; đôi khi chỉ một tình huống nhỏ và mười phút thảo luận đã đủ để cả nhóm có thêm một cách làm tốt hơn."
  - button "Xem thêm"
  - paragraph: "#CùngNhauHọcHỏi"
  - region "Ảnh trong bài viết của Nova Digital":
    - 'button "Xem ảnh 1 của Nova Digital: Các thành viên tham gia một buổi thảo luận và chia sẻ kiến thức"':
      - img "Các thành viên tham gia một buổi thảo luận và chia sẻ kiến thức"
  - img
  - text: 56 lượt thích
  - link "0 bình luận":
    - /url: /posts/detail?id=feed-demo-5
  - button "Thích":
    - img
    - text: Thích
  - button "Bình luận":
    - img
    - text: Bình luận
  - button "Chia sẻ":
    - img
    - text: Chia sẻ
  - button "Lưu":
    - img
    - text: Lưu
  - heading "Phạm Ngọc Hân" [level=3]:
    - link "Phạm Ngọc Hân":
      - /url: /network/profile?id=u8
  - paragraph: Product Designer tại Orbit Labs
  - text: 5 giờ trước · Công khai
  - button "Tùy chọn bài viết của Phạm Ngọc Hân":
    - img
  - paragraph: "Mình từng nghĩ đi một buổi gặp gỡ nghề nghiệp là phải chuẩn bị thật nhiều điều hay để nói. Gần đây, mình thử làm ngược lại: chọn một chủ đề mình đang vướng, hỏi một câu cụ thể và dành thời gian nghe câu chuyện của người đối diện. Kết quả là mình có những cuộc trò chuyện tự nhiên hơn, nhớ được nhiều điều hơn và còn tìm được bạn cùng trao đổi về nghiên cứu người dùng. Nếu bạn cũng ngại bắt chuyện, có thể bắt đầu từ câu “Gần đây bạn đang học điều gì?”. Mình thấy câu này rất dễ mở lời."
  - button "Xem thêm"
  - paragraph: "#KếtNốiNghềNghiệp"
  - region "Ảnh trong bài viết của Phạm Ngọc Hân":
    - 'button "Xem ảnh 1 của Phạm Ngọc Hân: Mọi người trò chuyện và kết nối trong không gian làm việc"':
      - img "Mọi người trò chuyện và kết nối trong không gian làm việc"
  - img
  - text: 43 lượt thích
  - link "0 bình luận":
    - /url: /posts/detail?id=feed-demo-6
  - button "Thích":
    - img
    - text: Thích
  - button "Bình luận":
    - img
    - text: Bình luận
  - button "Chia sẻ":
    - img
    - text: Chia sẻ
  - button "Lưu":
    - img
    - text: Lưu
  - heading "Orbit Labs" [level=3]
  - paragraph: Sản phẩm và giải pháp công nghệ · Đà Nẵng
  - text: Doanh nghiệp · Hôm qua · Công khai
  - button "Tùy chọn bài viết của Orbit Labs":
    - img
  - paragraph: Một điều chúng mình thích ở Đà Nẵng là nhịp sống vừa đủ để tập trung làm việc, rồi vẫn có thời gian cho những cuộc hẹn sau giờ tan ca. Những buổi đi bộ, uống cà phê hay trò chuyện về một dự án cá nhân thường giúp đồng đội hiểu nhau hơn ngoài các cuộc họp. Với Orbit Labs, văn hóa làm việc được tạo nên từ những việc gần gũi như tôn trọng thời gian, ghi nhận sự giúp đỡ và giữ lời hẹn. Bạn mong điều gì nhất ở một môi trường làm việc mới? Chia sẻ cùng chúng mình nhé.
  - button "Xem thêm"
  - paragraph: "#LàmViệcỞĐàNẵng"
  - region "Ảnh trong bài viết của Orbit Labs":
    - 'button "Xem ảnh 1 của Orbit Labs: Khung cảnh thành phố trong ánh sáng cuối ngày"':
      - img "Khung cảnh thành phố trong ánh sáng cuối ngày"
  - img
  - text: 71 lượt thích
  - link "0 bình luận":
    - /url: /posts/detail?id=feed-demo-7
  - button "Thích":
    - img
    - text: Thích
  - button "Bình luận":
    - img
    - text: Bình luận
  - button "Chia sẻ":
    - img
    - text: Chia sẻ
  - button "Lưu":
    - img
    - text: Lưu
  - heading "Nguyễn Tuấn Kiệt" [level=3]:
    - link "Nguyễn Tuấn Kiệt":
      - /url: /network/profile?id=u7
  - paragraph: Frontend Developer tại Lumi Technology
  - text: Hôm qua · Công khai
  - button "Tùy chọn bài viết của Nguyễn Tuấn Kiệt":
    - img
  - paragraph: Mình vừa dành cuối tuần để xem lại một dự án cũ trước khi cập nhật CV. Lần này, thay vì liệt kê tên thư viện đã dùng, mình viết rõ vấn đề cần giải quyết, phần việc mình phụ trách và điều mình sẽ làm khác nếu bắt đầu lại. Cách ghi lại này giúp mình nhìn thấy tiến bộ rõ hơn và chuẩn bị tốt hơn cho những câu hỏi phỏng vấn. Nếu bạn đang sửa portfolio, thử chọn một dự án nhỏ mà mình hiểu thật sâu để kể trước. Một câu chuyện cụ thể thường dễ nhớ hơn một danh sách công nghệ dài.
  - button "Xem thêm"
  - paragraph: "#HànhTrìnhNghềNghiệp"
  - region "Ảnh trong bài viết của Nguyễn Tuấn Kiệt":
    - 'button "Xem ảnh 1 của Nguyễn Tuấn Kiệt: Góc học tập và chuẩn bị hồ sơ với máy tính cùng sổ ghi chép"':
      - img "Góc học tập và chuẩn bị hồ sơ với máy tính cùng sổ ghi chép"
  - img
  - text: 29 lượt thích
  - link "0 bình luận":
    - /url: /posts/detail?id=feed-demo-8
  - button "Thích":
    - img
    - text: Thích
  - button "Bình luận":
    - img
    - text: Bình luận
  - button "Chia sẻ":
    - img
    - text: Chia sẻ
  - button "Lưu":
    - img
    - text: Lưu
  - heading "Trần Hà Linh" [level=3]:
    - link "Trần Hà Linh":
      - /url: /network/profile?id=u1
  - paragraph: Product Designer tại Mono Studio
  - text: 1 giờ trước · Công khai
  - button "Tùy chọn bài viết của Trần Hà Linh":
    - img
  - paragraph: Một giao diện tốt không cần làm người dùng phải suy nghĩ quá nhiều. Tuần này, nhóm mình đã thử bỏ bớt một nửa số trường trong form đăng ký. Kết quả là người dùng hoàn thành nhanh hơn và ít cần trợ giúp hơn. Đôi khi, cải tiến tốt nhất là biết bỏ đi điều gì. Bạn đã từng đơn giản hóa một tính năng như thế nào?
  - button "Xem thêm"
  - paragraph: "#Chuyệnlàmsảnphẩm"
  - region "Ảnh trong bài viết của Trần Hà Linh":
    - 'button "Xem ảnh 1 của Trần Hà Linh: Nhóm thiết kế cùng xem xét và thảo luận về trải nghiệm sản phẩm"':
      - img "Nhóm thiết kế cùng xem xét và thảo luận về trải nghiệm sản phẩm"
  - img
  - text: 48 lượt thích
  - link "1 bình luận":
    - /url: /posts/detail?id=p1
  - button "Thích":
    - img
    - text: Thích
  - button "Bình luận":
    - img
    - text: Bình luận
  - button "Chia sẻ":
    - img
    - text: Chia sẻ
  - button "Lưu":
    - img
    - text: Lưu
  - heading "Lumi Technology" [level=3]
  - paragraph: Công nghệ · Đà Nẵng
  - text: Doanh nghiệp · 3 giờ trước · Công khai
  - button "Tùy chọn bài viết của Lumi Technology":
    - img
  - paragraph: Chúng mình đang tìm đồng đội Frontend Developer! Bạn sẽ cùng một nhóm nhỏ xây dựng sản phẩm có hàng nghìn người dùng mỗi ngày. React, TypeScript và tinh thần học hỏi là những điều chúng mình tìm kiếm. Làm việc hybrid tại Đà Nẵng · 18–28 triệu/tháng.
  - paragraph: "#Cơhộinghềnghiệp"
  - region "Ảnh trong bài viết của Lumi Technology":
    - 'button "Xem ảnh 1 của Lumi Technology: Đồng nghiệp trao đổi trong buổi làm việc chung"':
      - img "Đồng nghiệp trao đổi trong buổi làm việc chung"
  - img
  - text: 32 lượt thích
  - link "0 bình luận":
    - /url: /posts/detail?id=p2
  - button "Thích":
    - img
    - text: Thích
  - button "Bình luận":
    - img
    - text: Bình luận
  - button "Chia sẻ":
    - img
    - text: Chia sẻ
  - button "Đã lưu" [pressed]:
    - img
    - text: Đã lưu
  - heading "Nguyễn Đức Huy" [level=3]:
    - link "Nguyễn Đức Huy":
      - /url: /network/profile?id=u2
  - paragraph: Software Engineer tại Nova Digital
  - text: Hôm qua · Công khai
  - button "Tùy chọn bài viết của Nguyễn Đức Huy":
    - img
  - paragraph: "Ba điều mình ước đã biết trước buổi phỏng vấn kỹ thuật đầu tiên: 1. Hỏi rõ bài toán trước khi bắt đầu. 2. Giải thích cách suy nghĩ, không chỉ đưa đáp án. 3. Một ví dụ thực tế từ dự án của bạn giá trị hơn nhiều thuật ngữ. Chúc những bạn đang tìm công việc đầu tiên có một tuần thật tốt!"
  - button "Xem thêm"
  - region "Ảnh trong bài viết của Nguyễn Đức Huy":
    - 'button "Xem ảnh 1 của Nguyễn Đức Huy: Lập trình viên làm việc và chuẩn bị ý tưởng tại bàn máy tính"':
      - img "Lập trình viên làm việc và chuẩn bị ý tưởng tại bàn máy tính"
  - img
  - text: 76 lượt thích
  - link "0 bình luận":
    - /url: /posts/detail?id=p3
  - button "Thích":
    - img
    - text: Thích
  - button "Bình luận":
    - img
    - text: Bình luận
  - button "Chia sẻ":
    - img
    - text: Chia sẻ
  - button "Lưu":
    - img
    - text: Lưu
  - complementary:
    - heading "Cơ hội dành cho bạn" [level=2]
    - link "Frontend Developer (React) · Tin mẫu MB Bank Hà Nội · Hybrid":
      - /url: /jobs/detail?id=j-mb-demo
      - heading "Frontend Developer (React) · Tin mẫu" [level=4]
      - paragraph: MB Bank
      - paragraph: Hà Nội · Hybrid
    - link "Frontend Developer Lumi Technology Đà Nẵng · Hybrid":
      - /url: /jobs/detail?id=j1
      - heading "Frontend Developer" [level=4]
      - paragraph: Lumi Technology
      - paragraph: Đà Nẵng · Hybrid
    - link "UI/UX Designer Mono Studio TP. Hồ Chí Minh · Remote":
      - /url: /jobs/detail?id=j2
      - heading "UI/UX Designer" [level=4]
      - paragraph: Mono Studio
      - paragraph: TP. Hồ Chí Minh · Remote
    - link "Xem tất cả việc làm":
      - /url: /jobs
      - text: Xem tất cả việc làm
      - img
    - heading "Mở rộng mạng lưới" [level=2]
    - heading "Trần Hà Linh" [level=4]
    - paragraph: Product Designer
    - button "+ Kết nối"
    - heading "Nguyễn Đức Huy" [level=4]
    - paragraph: Software Engineer
    - button "+ Kết nối"
    - link "Khám phá mạng lưới":
      - /url: /network
      - text: Khám phá mạng lưới
      - img
    - img
    - heading "Sẵn sàng cho cơ hội tiếp theo?" [level=3]
    - paragraph: Một hồ sơ đầy đủ giúp nhà tuyển dụng hiểu bạn hơn.
    - link "Hoàn thiện hồ sơ":
      - /url: /profile/edit
      - text: Hoàn thiện hồ sơ
      - img
    - paragraph: Nơi kết nối con người và cơ hội. Aresa © 2026
```

```
Error: Mật khẩu mới phải đăng nhập được sau khi đổi

expect(page).toHaveURL(expected) failed

Expected pattern: /\/feed$/
Received string:  "http://127.0.0.1:3000/login"
Timeout: 5000ms

Call log:
  - Mật khẩu mới phải đăng nhập được sau khi đổi with timeout 5000ms
    13 × locator resolved to <html lang="vi" class="inter_f25834e-module__-QLlVq__variable">…</html>
       - unexpected value "http://127.0.0.1:3000/login"

```

```yaml
- alert
- complementary:
  - link "Aresa — trang giới thiệu":
    - /url: /
    - text: a aresa.
  - text: KẾT NỐI ĐỂ ĐI XA HƠN
  - heading "Cơ hội tốt hơn. Bắt đầu từ bạn." [level=1]
  - paragraph: Một nơi để chia sẻ, gặp gỡ những người cùng chí hướng và tìm công việc bạn yêu thích.
  - text: Kết nối hôm nay. Mở lối ngày mai. Aresa © 2026 · Kết nối nghề nghiệp
- main:
  - heading "Chào mừng bạn trở lại" [level=1]
  - paragraph: Tiếp tục kết nối và tìm cơ hội dành cho bạn.
  - text: Email *
  - textbox "Email *":
    - /placeholder: ban@example.com
    - text: member@aresa.demo
  - text: Mật khẩu *
  - textbox "Mật khẩu *":
    - /placeholder: Nhập mật khẩu
    - text: ChangedPassword2026!
  - text: Chào bạn, cùng bắt đầu nhé.
  - link "Quên mật khẩu?":
    - /url: /forgot-password
  - button "Đăng nhập":
    - text: Đăng nhập
    - img
  - text: hoặc
  - button "Tiếp tục với Google" [disabled]
  - status: Đăng nhập Google sẽ khả dụng sau khi kết nối ứng dụng.
  - text: Bạn chưa có tài khoản?
  - link "Đăng ký":
    - /url: /register
  - paragraph: KHÁM PHÁ VỚI TÀI KHOẢN MẪU
  - button "Thành viên"
  - button "Doanh nghiệp"
  - button "Quản trị viên"
  - text: "Mật khẩu mẫu: Aresa123! · Dữ liệu lưu trên trình duyệt"
  - link "Khám phá Aresa trước":
    - /url: /
```

# Test source

```ts
  1   | import { test, expect, type Page } from "@playwright/test";
  2   | 
  3   | const email = "member@aresa.demo";
  4   | const originalPassword = "Aresa123!";
  5   | 
  6   | async function login(page: Page, password = originalPassword) {
  7   |   await page.goto("/login");
  8   |   await page.getByRole("textbox", { name: /^Email/ }).fill(email);
  9   |   await page.getByLabel(/^Mật khẩu/).fill(password);
  10  |   await page.getByRole("button", { name: "Đăng nhập", exact: true }).click();
  11  | }
  12  | 
  13  | async function logoutIfSignedIn(page: Page) {
  14  |   await page.goto("/feed");
  15  |   const menu = page.getByRole("button", {
  16  |     name: "Mở menu tài khoản",
  17  |     exact: true,
  18  |   });
  19  |   await expect(menu.or(page.locator(".landing-page, .auth-page"))).toBeVisible({
  20  |     timeout: 5000,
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
> 61  |   await expect(page, "Mật khẩu mới phải đăng nhập được sau khi đổi").toHaveURL(
      |                                                                      ^ Error: Mật khẩu mới phải đăng nhập được sau khi đổi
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
  121 |     ).toBeVisible({ timeout: 5000 });
  122 |     await expect(restoredPage).toHaveURL(/\/feed$/, { timeout: 5000 });
  123 |   } finally {
  124 |     await restoredContext.close();
  125 |   }
  126 | });
  127 | 
```