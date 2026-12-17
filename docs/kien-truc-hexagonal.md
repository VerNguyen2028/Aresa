# Kiến trúc hexagonal bên trong service Aresa

Hexagonal Architecture còn gọi là **Ports and Adapters**. Lõi nghiệp vụ nhận yêu cầu qua **port đầu vào** và gọi các phụ thuộc qua **port đầu ra**. Adapter kết nối các port với HTTP, PostgreSQL hoặc hệ thống bên ngoài. Nguyên tắc phụ thuộc là adapter tham chiếu hợp đồng ở lõi, còn use case nhận adapter qua hợp đồng do lõi định nghĩa.

## Cấu trúc REC

Cấu trúc rút gọn của `rec-service/src/main/java/com/aresa/rec/`.

```text
rec/
├── adapter/
│   ├── in/
│   │   ├── web/              Controller REST và DTO HTTP trong web/dto/
│   │   └── scheduling/       Tác vụ định kỳ
│   └── out/
│       ├── persistence/      Repository Spring Data và adapter PostgreSQL
│       │   └── entity/       Entity ánh xạ bảng
│       ├── org/              HTTP client gọi ORG
│       └── not/              HTTP client gửi sự kiện sang NOT
├── application/
│   ├── port/in/              Hợp đồng use case
│   ├── port/out/             Hợp đồng cho dữ liệu và dịch vụ cần gọi
│   └── dto/                  Input và output của use case
├── domain/model/             Mô hình và trạng thái nghiệp vụ
├── config/                   Cấu hình Spring và HTTP security
└── security/                 Kiểu Actor dùng để truyền danh tính và quyền
```

| Phần | Ví dụ và trách nhiệm |
|---|---|
| Adapter đầu vào | `ApplicationController` đọc `jobId`, header, body và danh tính đã xác thực. DTO HTTP chuyển dữ liệu sang đầu vào use case |
| Port đầu vào | `RecruitmentUseCases` công bố các thao tác như nộp hồ sơ, rút hồ sơ hoặc cập nhật trạng thái |
| Lớp ứng dụng | `RecruitmentService` hiện thực hợp đồng, kiểm tra quy tắc và điều phối transaction |
| Domain | `Job`, `JobApplication`, `JobStatus`, `ApplicationStatus` và `ReapplyPolicy` mô tả dữ liệu, trạng thái và quy tắc miền tuyển dụng |
| Port đầu ra | `Jobs`, `JobApplications`, `Applicants` và `RecruitmentAccess` mô tả nhu cầu lưu trữ hoặc truy vấn của use case |
| Adapter đầu ra | `JobApplicationPersistence` hiện thực `JobApplications`. `JobApplicationRepository` truy vấn PostgreSQL. `OrgClient` hiện thực `RecruitmentAccess` để gọi ORG |

[Port đầu vào REC](../rec-service/src/main/java/com/aresa/rec/application/port/in/RecruitmentUseCases.java) · [Hiện thực use case](../rec-service/src/main/java/com/aresa/rec/application/RecruitmentService.java) · [Domain REC](../rec-service/src/main/java/com/aresa/rec/domain/model/)

## Sơ đồ luồng chạy khi nộp hồ sơ

```mermaid
flowchart LR
    Web["Next.js BFF"] --> Control["adapter/in/web<br/>ApplicationController"]
    Control --> Input["application/port/in<br/>RecruitmentUseCases"]
    Input --> Service["application<br/>RecruitmentService"]
    Service --> Domain["domain/model<br/>Job và JobApplication"]
    Service --> DbPort["application/port/out<br/>Jobs, Applicants và JobApplications"]
    Service --> OrgPort["application/port/out<br/>RecruitmentAccess"]
    DbPort --> Persistence["adapter/out/persistence<br/>JobApplicationPersistence và JPA Repository"]
    Persistence --> PG[("PostgreSQL REC")]
    OrgPort --> OrgClient["adapter/out/org<br/>OrgClient"]
    OrgClient --> ORG["ORG API"]
```

Mũi tên mô tả luồng gọi lúc chạy. Khi xem quan hệ trong mã nguồn, `RecruitmentService` hiện thực `RecruitmentUseCases` và gọi các interface ở `port/out`. `JobApplicationPersistence` hiện thực `JobApplications`, còn `OrgClient` hiện thực `RecruitmentAccess`. Spring nối các hiện thực khi khởi tạo service.

Khi ứng viên nộp hồ sơ, controller chuyển dữ liệu vào use case. REC kiểm tra quyền, khóa dữ liệu liên quan, kiểm tra lần nộp cũ và trạng thái tin, gọi ORG để xác nhận điều kiện tuyển dụng, rồi lưu hồ sơ. Kết quả quay lại qua controller và BFF. [ApplicationController.java](../rec-service/src/main/java/com/aresa/rec/adapter/in/web/ApplicationController.java) · [JobApplicationPersistence.java](../rec-service/src/main/java/com/aresa/rec/adapter/out/persistence/JobApplicationPersistence.java) · [OrgClient.java](../rec-service/src/main/java/com/aresa/rec/adapter/out/org/OrgClient.java)

## Repository, entity và DTO đặt ở đâu?

- **Port lưu trữ** đặt trong `application/port/out`. `JobApplications` diễn tả các thao tác cần cho use case.
- **Spring Data Repository** và **entity JPA** đặt trong `adapter/out/persistence`. Ví dụ `JobApplicationRepository` làm việc với `JobApplicationEntity`, còn persistence adapter chuyển giữa entity và model nghiệp vụ.
- **DTO HTTP** đặt trong `adapter/in/web/dto`. `ApplyRequest` nhận JSON và ánh xạ dữ liệu qua `toInput()`. **DTO dùng trong use case** nằm trong `application/dto`.
- **Domain model** đặt trong `domain/model`. Các model như `JobApplication` biểu diễn dữ liệu nghiệp vụ, còn entity JPA chứa ánh xạ lưu trữ.

[Port JobApplications](../rec-service/src/main/java/com/aresa/rec/application/port/out/JobApplications.java) · [JPA repository](../rec-service/src/main/java/com/aresa/rec/adapter/out/persistence/JobApplicationRepository.java) · [DTO HTTP](../rec-service/src/main/java/com/aresa/rec/adapter/in/web/dto/ApplyRequest.java)

## Đối chiếu các service khác

| Service | Cách tổ chức thể hiện trong mã |
|---|---|
| ORG | Dùng `adapter/in/web`, `application/port/in`, `application/port/out` và `adapter/out/persistence`. `CompanyService` hiện thực `CompanyUseCases`. [Mã ORG](../org-service/src/main/java/com/aresa/org/) |
| PRO, MSG, NOT | Dùng cách đặt tên `adapter/inbound`, `core/port`, `core/application` và `adapter/outbound`. MSG có adapter HTTP và WebSocket. NOT nhận sự kiện tuyển dụng từ REC qua adapter HTTP, rồi lưu thông báo qua adapter PostgreSQL. [Tài liệu ba service](diagrams/README.md) |
| FE | Có các port đầu ra `FeedStore` và `FeedIdentity`. Adapter làm việc với kho dữ liệu hoặc lớp danh tính. [Mã FE](../fe-service/src/main/java/com/aresa/feed/) |
| Job Search | Dùng `Protocol` của Python cho `SearchUseCases`, `SearchIndex` và `CatalogSource`. [Hợp đồng Job Search](../job-search-service/app/application/ports.py) |
| IAM | Có port và các lớp tích hợp Keycloak. Các package theo cấu trúc riêng của IAM. [Mã IAM](../iam-service/src/main/java/com/aresa/iam_service/) |

## Vì sao dùng hexagonal?

- Kiểm thử luật tuyển dụng có thể truyền các port giả vào `RecruitmentService`. Unit test kiểm tra nghiệp vụ mà không cần mở PostgreSQL hoặc chạy ORG.
- Khi đổi cách lưu trữ hoặc cách gọi một service khác, nhóm chủ yếu sửa adapter nếu hợp đồng của port vẫn đáp ứng use case.
- Controller, use case và persistence có trách nhiệm rõ. Điều này giúp xác định nơi sửa validation HTTP, quy tắc nghiệp vụ hoặc câu truy vấn.
- Đánh đổi là có thêm interface và ánh xạ dữ liệu. Chọn port ở ranh giới thực sự cần tách để giữ mã dễ đọc.

[Kiểm thử use case REC](../rec-service/src/test/java/com/aresa/rec/service/RecruitmentServiceTests.java) · [Kiến trúc microservices cấp hệ thống](kien-truc-microservices.md)

## Điều phối thông báo tuyển dụng

Use case REC ghi hồ sơ và sự kiện thông báo trong cùng giao dịch PostgreSQL. `InterviewEventScheduler` lấy sự kiện đã lưu để chuyển cho `NotificationClient` ở adapter đầu ra. Adapter gọi NOT qua HTTP và REC hẹn thử lại nếu việc chuyển tiếp thất bại. [Scheduler REC](../rec-service/src/main/java/com/aresa/rec/adapter/in/scheduling/InterviewEventScheduler.java) · [HTTP client thông báo](../rec-service/src/main/java/com/aresa/rec/adapter/out/not/NotificationClient.java)
