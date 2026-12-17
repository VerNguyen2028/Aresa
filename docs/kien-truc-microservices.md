# Kiến trúc phần mềm microservices của Aresa

## Cách chia hệ thống

Aresa chia backend theo nghiệp vụ. Mỗi service có API và dữ liệu do chính service đó quản lý. Ví dụ, **ORG** sở hữu trang doanh nghiệp và trạng thái xác minh. **REC** sở hữu tin tuyển dụng và hồ sơ ứng tuyển. **Job Search** xây chỉ mục từ dữ liệu do ORG và REC cung cấp.

Aresa có **11 service nghiệp vụ** trên nhánh `vinh`. Bản demo Docker Compose chạy **IAM, ORG, REC, MSG, GOV và Job Search** cùng Next.js, NGINX, PostgreSQL và Keycloak. Bản chạy Windows còn khởi động PRO, FE, MED, NOT và NET. [Danh sách service](README.md#phạm-vi-triển-khai) · [Docker Compose](../docker-compose.yml) · [Khởi động Windows](../start-all.ps1)

## Sơ đồ triển khai demo

```mermaid
flowchart LR
    User["Trình duyệt"] --> Gateway["NGINX 3080"]
    Gateway -->|"Web và API BFF"| Web["Next.js và BFF"]
    Gateway -->|"/api/v1/auth/google và callback"| IAM["IAM"]
    Gateway -->|"/realms/aresa-iam/ và /resources/"| KC["Keycloak"]
    Gateway -->|"/messaging qua WebSocket"| MSG["MSG"]
    IAM --> KC
    Web --> IAM
    Web --> ORG["ORG"]
    Web --> REC["REC"]
    Web --> Search["Job Search"]
    Web --> MSG
    Web --> GOV["GOV"]
    MSG -->|"Kiểm tra hồ sơ ứng tuyển"| REC
    MSG --> MSGDB[("aresa_msg")]
    GOV --> GOVDB[("aresa_gov")]
    REC -->|"Kiểm tra quyền và trạng thái doanh nghiệp"| ORG
    Search -->|"Lấy tin công khai"| REC
    Search -->|"Lấy thông tin doanh nghiệp"| ORG
    Search --> Index[("Chỉ mục LanceDB")]
    IAM --> IAMDB[("aresa_iam")]
    KC --> KCDB[("aresa_keycloak")]
    ORG --> ORGDB[("aresa_org")]
    REC --> RECDB[("aresa_rec")]
```

NGINX là cửa vào của demo. NGINX chuyển tiếp theo đường dẫn tới IAM, Keycloak, MSG hoặc Next.js. Với `/api/services/{service}/...`, Next.js BFF kiểm tra tuyến cho phép và chuyển tiếp đến service tương ứng, kèm thông tin phiên ở tuyến yêu cầu xác thực. Trong mô hình Client → Gateway → Services, Aresa thực hiện định tuyến qua cả NGINX và BFF. Các database PostgreSQL trong sơ đồ dùng chung một cụm trong Compose, với database và vai trò riêng. [Cấu hình NGINX](../deploy/demo/gateway.conf) · [Route BFF](../frontend/src/app/api/services/%5Bservice%5D/%5B...path%5D/route.ts) · [Khởi tạo PostgreSQL](../deploy/demo/init-db.sh)

## Lý do chọn và đánh đổi

| Lý do | Ví dụ trong Aresa | Điều kiện để đạt lợi ích |
|---|---|---|
| Mở rộng theo mức tải | Job Search có tải đọc, còn REC có thao tác ghi cần transaction | Đo tải từng service và kiểm tra giới hạn của hạ tầng dùng chung |
| Giới hạn ảnh hưởng của lỗi | Gửi thông báo được xử lý sau khi ghi sự kiện phỏng vấn | Tách tác vụ nền, đặt thời gian chờ và lưu trạng thái thử lại |
| Phân công theo nghiệp vụ | Nhóm phụ trách ORG thay đổi quy trình xác minh, nhóm REC thay đổi luồng tuyển dụng | Duy trì hợp đồng API tương thích và kiểm thử tích hợp |
| Chọn công nghệ theo bài toán | REC dùng PostgreSQL cho nghiệp vụ giao dịch. Job Search dùng LanceDB cho chỉ mục tìm việc | Nhóm cần vận hành, theo dõi và sao lưu theo từng loại dữ liệu |
| Xác định chủ sở hữu dữ liệu | ORG quản lý doanh nghiệp, REC tham chiếu bằng `company_id` và gọi API khi cần kiểm tra | Thống nhất định danh, nguồn dữ liệu gốc và cách đồng bộ |

Chi phí chính là nhiều tiến trình cần triển khai, khó lần theo lỗi qua mạng và dữ liệu đọc có thể chậm hơn nguồn. Mỗi lần tách thêm service cần có ranh giới nghiệp vụ và lợi ích vận hành rõ ràng. Khi demo, nhóm có thể trình bày phạm vi chạy thực tế và đưa bằng chứng cho những lợi ích đã đo được.

## Giao tiếp và tình huống lỗi

- **Đồng bộ qua HTTP.** Khi ứng viên nộp hồ sơ, REC gọi ORG để kiểm tra doanh nghiệp. REC xử lý transaction với database của mình và trả kết quả về web.
- **Chỉ mục cập nhật định kỳ.** Trong chế độ `rec-api`, Job Search đọc dữ liệu qua API của REC và ORG rồi làm mới chỉ mục. Một tin vừa đóng có thể còn xuất hiện đến lần cập nhật tiếp theo. REC kiểm tra lại trạng thái và hạn nộp khi nhận hồ sơ.
- **Xử lý nền sau giao dịch.** REC lưu sự kiện tuyển dụng vào PostgreSQL cùng giao dịch nghiệp vụ. Khi bật tích hợp NOT, tác vụ nền gửi sự kiện sang NOT qua HTTP và lên lịch thử lại khi cần. Kiểu xử lý này tách thời điểm lưu nghiệp vụ khỏi thời điểm chuyển thông báo.

[Luồng nộp hồ sơ trong REC](../rec-service/src/main/java/com/aresa/rec/application/RecruitmentService.java) · [Đồng bộ Job Search](../job-search-service/app/main.py) · [Gửi sự kiện phỏng vấn](../rec-service/src/main/java/com/aresa/rec/adapter/in/scheduling/InterviewEventScheduler.java)

## Câu hỏi bảo vệ

1. **Vì sao tách ORG và REC?** ORG chịu trách nhiệm về doanh nghiệp và quyền tuyển dụng. REC chịu trách nhiệm về tin tuyển dụng và hồ sơ nộp vào tin đó. Hai service trao đổi qua API và dùng mã doanh nghiệp làm tham chiếu.
2. **API Gateway khác BFF ở nhiệm vụ nào?** NGINX nhận và định tuyến yêu cầu từ bên ngoài. BFF nằm ở phía server Next.js và xử lý các yêu cầu dành riêng cho web, gồm chuyển tiếp API theo phiên đang đăng nhập.
3. **Mở rộng một service có tự động làm hệ thống chịu tải tốt hơn không?** Hiệu quả phụ thuộc vào nơi nghẽn. Nếu PostgreSQL là nơi nghẽn, cần đo truy vấn, số kết nối và thời gian chờ trước khi tăng số bản sao service.
4. **Chứng minh việc cô lập lỗi bằng cách nào?** Thử cho NOT tạm ngừng rồi quan sát hồ sơ đã lưu, trạng thái sự kiện đang chờ và kết quả chuyển thông báo sau khi NOT phục hồi.

Xem thêm [kiến trúc bên trong service](kien-truc-hexagonal.md) và [tài liệu sơ đồ dữ liệu PRO, MSG và NOT](diagrams/README.md).
