# Kiểm tra ORG và REC — 01/11/2026

## Kết quả

- ORG: **26 kiểm thử JUnit thành công**, gồm JWT ký RSA và nghiệp vụ doanh nghiệp/xác minh.
- REC: **35 kiểm thử JUnit thành công**, gồm JWT, lời gọi ORG và nghiệp vụ tuyển dụng/ứng tuyển.
- Tích hợp: **57 kiểm tra HTTP/đồng thời thành công** với hai JAR thực, PostgreSQL **18.6** và JWT ký RSA thực từ IAM giả lập cục bộ.
- Hai service khởi động với `ddl-auto=validate` trên schema SQL mẫu; không dùng Hibernate tạo bảng để che lỗi ánh xạ Entity.

## Cách kiểm tra tích hợp

Một cluster PostgreSQL riêng được tạo trong thư mục làm việc thử nghiệm, chỉ nghe `127.0.0.1:15432`, với database `aresa_org_test` và `aresa_rec_test`. SQL mẫu chỉ được áp dụng vào hai database mới này. Không kết nối hay thay đổi database hiện có của bạn.

Hai service chạy lần lượt trên cổng test `18082`, `18083`; IAM giả lập chỉ cung cấp JWK công khai trên loopback. Client tạo token có chữ ký RSA, subject UUID, issuer, audience và vai trò; không dùng header giả để bỏ xác thực. Các tiến trình ứng dụng/IAM test được dừng khi script kết thúc; cluster test được dừng sau kiểm tra.

Các luồng đã kiểm tra:

1. Từ chối request ghi chưa đăng nhập, header giả danh, JWT sai audience và vai trò ứng viên tạo doanh nghiệp.
2. Tạo trang doanh nghiệp chưa xác minh; chỉ chủ sở hữu quản lý được và có thể tìm lại các trang chưa duyệt của mình.
3. Dữ liệu công khai không chứa email riêng, thông tin pháp lý hay bằng chứng xác minh.
4. Nộp xác minh, đọc/ghi `jsonb`, gửi lại cùng key, xung đột cùng key khác nội dung, quyền admin xét duyệt.
5. Loại hồ sơ của trang đã ngừng hoạt động khỏi hàng chờ xét duyệt.
6. REC kiểm chứng ORG: doanh nghiệp chưa duyệt hoặc người không sở hữu không được đăng/xuất bản tin.
7. Lưu và đọc lại `text[]`, `jsonb`, UUID và thời gian qua PostgreSQL; tin nháp không xuất hiện trong API công khai.
8. Xuất bản tin với đúng version; từ chối version cũ và tham số phân trang quá lớn.
9. Ứng tuyển với danh tính server xác thực; snapshot giữ tên công ty và nội dung tin tại lúc gửi.
10. Nhiều request đồng thời cùng idempotency key trả cùng một hồ sơ; cùng key khác nội dung bị từ chối.
11. Hai request đồng thời tạo ứng viên mới và dùng hai key khác nhau cho cùng việc chỉ tạo một hồ sơ, request còn lại trả xung đột.
12. Chặn ứng viên khác và doanh nghiệp khác đọc hồ sơ riêng tư; chủ hồ sơ và nhà tuyển dụng được cấp quyền đọc đúng phạm vi.
13. Shortlist, từ chối body thiếu trường bắt buộc/version cũ; rút hồ sơ và ứng tuyển lại theo chính sách `AFTER_WITHDRAWAL`.
14. Gửi lại request đã thành công sau khi đóng tin vẫn trả hồ sơ cũ; gửi mới vào tin đóng bị chặn.
15. Công ty ngừng hoạt động không tiếp tục tuyển dụng; khi ORG ngừng phản hồi, REC trả `503` cho thao tác cần kiểm quyền.

## Giới hạn của bằng chứng

Đây là kiểm tra chức năng trên máy cục bộ, không phải benchmark tải lớn hay xác nhận triển khai production. IAM trong test là giả lập; chưa nối hệ thống IAM, dịch vụ tệp, frontend/mobile hoặc database của bạn. Các UUID CV/bằng chứng là metadata/tham chiếu; quyền sở hữu tệp cần xác nhận qua dịch vụ tệp khi tích hợp.

ORG/REC không tự đồng bộ tin sang chỉ mục Job Search. Các API trạng thái, chính sách thử ứng tuyển lại và quy tắc xác minh được ghi trong README; dữ liệu database của bạn cần tương thích các giá trị này trước khi kết nối.

Xem [kiến trúc C4](architecture.md), [ORG README](../org-service/README.md) và [REC README](../rec-service/README.md).
