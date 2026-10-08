# Ảnh minh họa Aresa

Ảnh được lưu cục bộ để bản frontend không phụ thuộc máy chủ ảnh khi mở giao diện. Tên, hồ sơ, vị trí và liên hệ công ty trong ứng dụng là dữ liệu demo; ảnh không xác nhận danh tính hay nơi làm việc của người trong ảnh.

## Ảnh chân dung

Nguồn: [Random User – User Photos](https://randomuser.me/photos) và [tài liệu, thông tin nguồn ảnh](https://randomuser.me/documentation).

Các tệp lấy từ `https://randomuser.me/api/portraits/`:

| Tệp trong dự án       | Đường dẫn nguồn |
| --------------------- | --------------- |
| people/minh-anh.jpg   | men/32.jpg      |
| people/ha-linh.jpg    | women/44.jpg    |
| people/duc-huy.jpg    | men/11.jpg      |
| people/quoc-bao.jpg   | men/12.jpg      |
| people/thao-vy.jpg    | women/47.jpg    |
| people/hoang-nam.jpg  | men/52.jpg      |
| people/thanh-an.jpg   | men/46.jpg      |
| people/tran-mai.jpg   | women/68.jpg    |
| people/nguyen-hai.jpg | men/1.jpg       |

## Logo

- MB Bank: [Logo MB new.png trên Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Logo_MB_new.png), tác giả MB Bank; trang nguồn dẫn về website MB. Giữ nguyên ảnh gốc và tỷ lệ khi hiển thị. Tin việc làm của MB trên Aresa được ghi rõ là tin mẫu.
- Lumi Technology, Mono Studio, Nova Digital, Orbit Labs: các SVG minh họa được tạo riêng cho những công ty giả lập trong dự án.

Ánh xạ ảnh nằm tại `src/lib/demo-avatars.ts`. Component Avatar hỗ trợ `src` cho dữ liệu ảnh backend sau này và tự trở về chữ viết tắt nếu ảnh tải lỗi.
