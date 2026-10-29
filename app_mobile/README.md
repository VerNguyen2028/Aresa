# Aresa Mobile

Khung giao diện React Native + Expo + TypeScript của Aresa, tông đỏ `#e11d36`. Dự án độc lập, nằm **ngang hàng** với frontend web:

```text
Aresa/
├── frontend/       # Next.js web hiện tại
└── app_mobile/     # React Native / Expo
```

## Chạy giao diện

Yêu cầu Node.js LTS và npm. Dependencies đã được cài trong lần tạo này; máy khác chạy `npm install` trước.

```powershell
cd D:\PROJECT_LAP_TRINH\projectPBL5\Aresa\app_mobile
npm start
```

Quét mã QR bằng **Expo Go** trên Android/iPhone cùng mạng Wi-Fi với máy tính. App sử dụng Expo SDK 57 để tương thích Expo Go trong giai đoạn SDK 58 chuyển tiếp. Có thể nhấn `a` khi đã cài Android Emulator. Chạy iOS Simulator cần macOS.

Xem nhanh bằng trình duyệt:

```powershell
npm run web
```

Web preview chạy riêng tại **http://localhost:8081**, không dùng cổng 3000 của frontend. Nếu npm chưa có trong PATH, có thể gọi `& 'D:\Node.js\npm.cmd' start` hoặc thêm thư mục Node.js vào PATH.

## Các màn hình

- 5 tab ứng viên: Bảng tin, Mạng lưới, Việc làm, Tin nhắn, Cá nhân.
- Chi tiết việc làm, xem thử ứng tuyển, việc đã lưu và danh sách đã ứng tuyển mẫu.
- Hồ sơ người trong mạng lưới, kết nối/theo dõi, viết bài và thông báo.
- Trò chuyện mẫu, chỉnh sửa hồ sơ, xem khung CV.
- Chọn vai trò và khu vực doanh nghiệp riêng, hồ sơ công ty và xác minh.
- Trang xác minh có bốn mẫu trạng thái: chưa gửi, chờ duyệt, được duyệt, cần bổ sung. Chỉ mẫu đã duyệt mở các công cụ tuyển dụng.

## Phạm vi bản giao diện

App khởi động ở tài khoản ứng viên mẫu Đồng Vinh để xem ngay giao diện. Trong Cá nhân có lối vào màn hình chọn vai trò và doanh nghiệp. Đây là **bản xem thử giao diện**: không xác thực tài khoản thật, không gửi tin nhắn hay hồ sơ, không có API hoặc database. Các thay đổi được giữ trong React state và trở về mẫu khi khởi động lại phiên ứng dụng. Những mẫu trạng thái duyệt chỉ phục vụ xem thiết kế, không cấp quyền thật.

Ảnh dùng bản cục bộ từ bộ demo của frontend. Người trong ảnh chỉ minh họa, không xác nhận danh tính của các nhân vật demo. Nguồn ảnh và giấy phép ở `assets/SOURCES.md`. Các công ty, mức lương và vị trí là dữ liệu minh họa.

## Cấu trúc để nối service sau

```text
app/                       # Expo Router: tabs, stack và đường dẫn màn hình
src/
├── components/ui.tsx      # Thành phần dùng chung
├── data/demo.ts           # Dữ liệu mẫu, ảnh cục bộ
├── screens/               # Giao diện theo nhóm chức năng
├── services/contracts.ts  # Hợp đồng repository cho API adapter tương lai
├── state/DemoProvider.tsx # Trạng thái xem thử và các thao tác local
├── theme.ts               # Màu sắc, typography
└── types.ts               # Kiểu dữ liệu
assets/                    # Ảnh được đóng gói cùng app
```

Khi có backend, triển khai `AresaRepository` trong `src/services`, thay dữ liệu/actions của `DemoProvider` bằng adapter hoặc hooks truy vấn tương ứng. App và web sẽ gọi cùng API; database nằm phía backend. Không cần thay cấu trúc điều hướng. Đăng nhập, quyền truy cập doanh nghiệp, upload CV/giấy tờ và xét duyệt cần được thực hiện thật ở backend lúc tích hợp.

## Kiểm tra

```powershell
npm run typecheck
npm run export:web
npm run export:native
```

Lệnh export kiểm tra bundle giao diện cho các nền tảng, không tạo APK/IPA hoặc xuất bản lên store.
