# Sơ đồ dữ liệu và sơ đồ lớp PRO, MSG, NOT

Các sơ đồ dưới đây minh họa thiết kế PRO, MSG và NOT. Khi dùng trong báo cáo, đối chiếu phần [Báo cáo ERD](BAO-CAO-ERD.md) với entity, mapping ORM và migration của nhánh `vinh`. Các tệp Mermaid, SVG, draw.io và từ điển CSV phản ánh bản thiết kế ban đầu. Chúng có thể thiếu các trường và luồng nghiệp vụ được bổ sung sau đó.

## Sơ đồ quan hệ thực thể

| Service | Mermaid | diagrams.net | SVG | Từ điển dữ liệu |
|---|---|---|---|---|
| PRO | [Mermaid](pro-erd.mmd) | [draw.io](pro-erd.drawio) | [SVG](pro-erd.svg) | [CSV](pro-dictionary.csv) |
| MSG | [Mermaid](msg-erd.mmd) | [draw.io](msg-erd.drawio) | [SVG](msg-erd.svg) | [CSV](msg-dictionary.csv) |
| NOT | [Mermaid](not-erd.mmd) | [draw.io](not-erd.drawio) | [SVG](not-erd.svg) | [CSV](not-dictionary.csv) |

## Sơ đồ lớp

| Service | Mermaid | diagrams.net | SVG | Phạm vi |
|---|---|---|---|---|
| PRO | [Mermaid](pro-class.mmd) | [draw.io](pro-class.drawio) | [SVG](pro-class.svg) | Hồ sơ, tùy chọn hồ sơ và dữ liệu nghề nghiệp |
| MSG | [Mermaid](msg-class.mmd) | [draw.io](msg-class.drawio) | [SVG](msg-class.svg) | Lớp xử lý hội thoại, thành viên và lưu trữ tin nhắn |
| NOT | [Mermaid](not-class.mmd) | [draw.io](not-class.drawio) | [SVG](not-class.svg) | Lớp tiếp nhận và lưu thông báo, tùy chọn kênh và lần gửi |

Mở bản draw.io để chỉnh bố cục hoặc dùng SVG để chèn vào báo cáo. [Kiến trúc Ports and Adapters](../kien-truc-hexagonal.md) mô tả quan hệ giữa adapter, use case và port.

## Thay đổi cần thể hiện khi vẽ lại

- **PRO** có thêm dữ liệu dành cho danh mục ứng viên trong `candidate_directory`. Bản ghi danh mục và hồ sơ chỉnh sửa đều tham chiếu định danh tài khoản. [Mã lưu trữ PRO](../../pro-service/src/main/java/com/aresa/adapter/outbound/persistence/)
- **MSG** cần thể hiện một hội thoại tuyển dụng hoạt động trên mỗi cặp doanh nghiệp–ứng viên, ánh xạ hội thoại đã gộp, mốc đọc của thành viên và khóa chống trùng tin nhắn. [Migration gộp hội thoại](../../msg-service/src/main/resources/recruitment-thread-migration.sql)
- **NOT** cần thể hiện thông báo tuyển dụng từ REC và thông báo kiểm duyệt từ GOV, cùng liên kết tới tài nguyên được thông báo. [Thực thể thông báo](../../not-service/src/main/java/com/aresa/entity/Notification.java) · [Luồng dữ liệu Aresa](../du-lieu-va-luong-xu-ly.md)
