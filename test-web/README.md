# Kiểm thử web Aresa

Mở `index.html` để xem báo cáo lần chạy mới nhất. Mỗi lần chạy có thư mục riêng
trong `runs/`, không ghi đè kết quả cũ.
File Word minh chứng ngày 09/11/2026 nằm trong `reports/`, gồm 48 ảnh tương ứng
48 case cùng bảng kết quả. Đây là bản minh chứng của đợt đã thực thi, không tự
cập nhật khi chạy lệnh test ở các lần sau.
Thư mục có `INVALID-RUN.txt` là đợt bị lỗi chuẩn bị bộ chạy, không dùng để kết luận lỗi chức năng.

## Xem dữ liệu

- `fixtures/du-lieu-mau-48-test.json`: file tổng hợp duy nhất để xem toàn bộ dữ liệu nhập, trạng thái local khởi tạo và danh sách 48 test case.
- `fixtures/input.json`: tài khoản hư cấu, dữ liệu đăng ký, ứng tuyển, tin tuyển dụng và xác minh thực sự được case sử dụng.
- `fixtures/test-cases.json`: danh sách 48 case của 4 nhóm, bước thực hiện, mong đợi và điều kiện.
- `fixtures/initial-state.json`: bản chụp dữ liệu sau khi đăng nhập tài khoản kiểm thử ở bước chuẩn bị; mỗi case vẫn dùng phiên riêng, không nạp lại file này.
- `runs/<lần chạy>/input.json`: bản sao dữ liệu đầu vào của đúng lần chạy đó.
- `runs/<lần chạy>/data/WEBxx-xx.json`: dữ liệu trình duyệt và giá trị biểu mẫu sau từng case. Trường mật khẩu/token được ẩn.
- `runs/<lần chạy>/artifacts/`: ảnh của mọi case; trace Playwright của case thất bại.
- `runs/<lần chạy>/results.csv`: kết quả mở bằng Excel; JSON và HTML lưu cùng thư mục.
- `runs/<lần chạy>/database-results.json`: kiểm tra kết nối PostgreSQL thật, tách riêng khỏi 48 case giao diện.

## Chạy lại

Từ thư mục Aresa, khi frontend và test-web đã cài thư viện:

```powershell
node .\test-web\run.cjs
```

Để vừa chạy 48 case vừa xem Chrome thao tác trực tiếp:

```powershell
node .\test-web\run.cjs --headed
```

Lệnh build giao diện với `NEXT_PUBLIC_DATA_SOURCE=local` và mở server riêng
tại `127.0.0.1:3002`. Mỗi case dùng phiên Chrome độc lập. Server kiểm thử tự dừng
khi hoàn tất; không đổi `.env.local` hoặc dừng web API cổng 3000.
Các case Failed làm lệnh trả mã thoát 1, nhưng vẫn lưu toàn bộ báo cáo.

Sau bộ giao diện, script kiểm tra PostgreSQL qua ORG cổng 8082, REC cổng 8083
và API web cổng 3000. Cần ba server này đang chạy, PostgreSQL và `pwsh` sẵn sàng.
Script dùng thông tin kết nối đã có trong `.env` từng service, không sao chép
mật khẩu database vào thư mục kiểm thử. Chỉ tạo bản ghi tạm với UUID riêng rồi xóa
chính các bản ghi đó, không xóa dữ liệu nghiệp vụ khác.

## Chạy bằng Playwright

Từ thư mục `test-web`, cài phụ thuộc một lần rồi chạy:

```powershell
npm install
npx playwright test            # chạy 48 case
npx playwright test --headed   # xem Chrome thao tác
```

Mỗi case là một file `tests/WEBxx-xx.spec.ts`; nội dung dùng lại đúng logic của
bộ 48 case trong `cases/`. Config tự build frontend với dữ liệu local và mở
server ở cổng 3002 (dùng lại nếu server 3002 đang chạy). Báo cáo HTML nằm trong
`playwright-report/`, trace và ảnh lỗi nằm trong `runs/playwright/`.

## Phạm vi kết quả

48 case là kiểm thử hồi quy giao diện ở chế độ dữ liệu trình duyệt, giữ cùng
Test Case ID của bốn nhóm đã lập. Chúng không chứng minh 48 luồng đã ghi vào
PostgreSQL. Kiểm tra database chỉ xác nhận đọc dữ liệu thật qua service/API,
ẩn tin nháp và yêu cầu đăng nhập cho API cần quyền. IAM/JWT, email và lưu nội
dung CV/tài liệu chưa được nối nên các case cần chúng vẫn có thể Pending.
Không đặt trước hoặc sửa tỷ lệ Passed/Failed.
