# **TÀI LIỆU ĐẶC TẢ YÊU CẦU PHẦN MỀM**

**(Software Requirement Specification – SRS)**

## **Dự án: Nền tảng mạng xã hội định hướng nghề nghiệp - Aresa**

## 

**Hướng dẫn bởi:**

> \- TS.Võ Đức Hoàng
>
> \- TS.Lê Thị Mỹ Hạnh

**Được soạn bởi:**

> \- Nguyễn Văn Vũ MSSV :123220135
>
> \- Đồng Vinh MSSV :123220134
>
> \- Trương Quốc Cường MSSV :123220142
>
> \- Đoàn Hoàng Hiếu MSSV: 123220143
>
> \- Nguyễn Văn Thạnh MSSV: 123220144
>
> Đà Nẵng , 31 tháng 8 năm 2026

###  

###  

###  

###  

### Mục lục

**1. Mở đầu**  
1.1. Tên đề tài  
1.2. Mục đích  
1.3. Mục tiêu  
1.4. Phạm vi  
1.5. Đối tượng  
1.6. Từ điển thuật ngữ  
1.7. Tài liệu Tham Khảo  
**2. Tổng quan**  
2.1. Các tác nhân  
2.2. Quan hệ giữa các actor  
**3. Yêu cầu chức năng**  
3.1. Sơ đồ use-case tổng quan  
3.2. Sơ đồ use case  
3.3. Đặc tả các Use Case  
3.3.1. Tài khoản, Xác thực và Phiên đăng nhập  
3.3.2. Trợ lý AI - CV, Tìm việc, tuyển dụng  
3.3.3. Nhóm chức năng Trang doanh nghiệp  
3.3.4. Chức năng Quản lý hồ sơ  
3.3.5. Nhóm chức năng Tìm việc và tùy chọn công việc  
3.3.6. Nhóm chức năng Đăng tuyển, Ứng tuyển và Xử lý ứng viên  
3.3.7. Nhắn tin và quản lý hội thoại  
3.3.8. Mạng lưới kết nối và theo dõi  
3.3.9. Bảng tin, bài đăng và tương tác  
3.3.10. Quản trị hệ thống  
**4. Các yêu cầu phi chức năng**

###  

### 

### 

### 

### 

### 

### 

### 

### 

### 

### 

### 

**1. Mở đầu**

### 1.1 Tên đề tài: Nền tảng mạng xã hội định hướng nghề nghiệp - Aresa

### 1.2 Mục đích

- Xây dựng một hệ sinh thái số chuyên nghiệp nhằm kết nối Ứng viên và Doanh nghiệp, tối ưu hóa quy trình tìm kiếm và tuyển dụng thông qua công nghệ AI. Dự án hướng tới việc tạo không gian kết nối chuyên môn, hỗ trợ định hướng nghề nghiệp trên nền tảng kiến trúc Microservices hiện đại, đảm bảo tính ổn định và khả năng mở rộng.

### 1.3 Mục tiêu

- Tối ưu hóa trải nghiệm tìm kiếm và đề xuất việc làm bằng trí tuệ nhân tạo (AI) giúp cá nhân hóa lộ trình nghề nghiệp.

- Cung cấp bộ công cụ quản lý tuyển dụng sơ bộ cho doanh nghiệp, từ đăng tin, sàng lọc hồ sơ tự động đến tương tác với ứng viên.

- Xây dựng mạng xã hội nghề nghiệp minh bạch, tin cậy, tiện dụng.

- Đảm bảo hệ thống vận hành linh hoạt, an toàn và bảo mật cao thông qua kiến trúc Microservices và các tiêu chuẩn kiểm soát truy cập.

### 1.4 Phạm vi: 

- Trong phạm vi: Quản lý tài khoản, Hồ sơ Ứng viên, Doanh nghiệp, Tuyển dụng sơ bộ, Mạng xã hội, và Hệ thống Thông báo.

> Hệ thống phục vụ ba nhóm vai trò chính: Ứng viên, Doanh nghiệp và Quản trị viên.

- Ngoài phạm vi: Hệ thống Ví điện tử & thanh toán trung gian, tích hợp phỏng vấn video trực tiếp, hệ thống đào tạo trực tuyến (LMS). Các nhóm mạng xã hội. Không chỉ định các quản trị viên riêng của một trang doanh nghiệp (quản trị viên tuyển dụng, quản trị viên tiếp thị).

### 1.5 Đối tượng

Tài liệu này được biên soạn phục vụ cho:

- Đội ngũ phát triển phần mềm và kiến trúc sư hệ thống để làm cơ sở kỹ thuật triển khai.

- Đội ngũ kiểm thử để xây dựng kịch bản kiểm tra chức năng.

- Các bên liên quan (Stakeholders) để hiểu rõ phạm vi và chức năng của sản phẩm.

### 1.6 Từ điển thuật ngữ

| **Thuật ngữ**            | **Diễn giải**                                                                                            |
|--------------------------|----------------------------------------------------------------------------------------------------------|
| **RBAC**                 | Role-Based Access Control — Kiểm soát truy cập dựa trên vai trò                                          |
| **OAuth2**               | Open Authorization 2.0 — Giao thức ủy quyền đăng nhập qua bên thứ ba                                     |
| **OTP**                  | One-Time Password — Mật khẩu dùng một lần                                                                |
| **JWT**                  | JSON Web Token — Token xác thực dạng JSON                                                                |
| **TTL**                  | Time To Live — Thời gian sống của token/mã                                                               |
| **RAG**                  | Retrieval-Augmented Generation — Kỹ thuật AI kết hợp truy xuất dữ liệu và sinh văn bản                   |
| **SLA**                  | Service Level Agreement — Cam kết chất lượng dịch vụ                                                     |
| **NDCG**                 | Normalized Discounted Cumulative Gain — Chỉ số đánh giá chất lượng xếp hạng                              |
| **Cold-start**           | Chiến lược xử lý khi hệ thống chưa có đủ dữ liệu về người dùng mới                                       |
| **2FA**                  | Two-Factor Authentication — Xác thực hai yếu tố                                                          |
| **Newsfeed**             | Bảng tin tổng hợp nội dung từ mạng lưới kết nối                                                          |
| **Eventual Consistency** | Tính nhất quán cuối — Đảm bảo tất cả các bản sao dữ liệu sẽ nhất quán sau một khoảng thời gian nhất định |
| **Saga Pattern**         | Mẫu thiết kế quản lý giao dịch dữ liệu phân tán trong Microservices                                      |
| **Circuit Breaker**      | Cơ chế ngắt mạch giúp ngăn chặn hệ thống bị sập dây chuyền khi một dịch vụ bị lỗi                        |
| **API Gateway**          | Cổng giao tiếp duy nhất đứng trước hệ thống Microservices, tiếp nhận mọi request từ client               |
| **Message Broker**       | Hệ thống trung gian trung chuyển tin nhắn (như Kafka, RabbitMQ) phục vụ giao tiếp bất đồng bộ            |

> *Bảng 1.1 : Từ điển thuật ngữ*

###  

### 1.7. Tài liệu Tham Khảo

- IEEE Recommended Practice for Software Requirements Specifications," in IEEE Std 830-1998, vol., no., pp.1-40, 20 Oct. 1998.

- IEEE Guide for Developing System Requirements Specifications," in IEEE Std 1233-1996, vol., no., pp.1-30, 22 Dec. 1996.

## **2. Tổng quan** 

### 2.1. Các tác nhân

| **Mã actor** | **Tên actor**               | **Mô tả**                                                                                                                                                                 | **Trách nhiệm và chức năng chính**                                                                                                                                                                                                                                                 |
|--------------|-----------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| ACT-01       | Khách chưa đăng nhập        | Người truy cập hệ thống chưa thiết lập phiên đăng nhập hợp lệ. Có thể là người chưa có tài khoản hoặc người đã có tài khoản nhưng chưa đăng nhập.                         | Xem thông tin công khai theo chính sách hệ thống; đăng ký tài khoản; đăng nhập; yêu cầu đặt lại mật khẩu.                                                                                                                                                                          |
| ACT-02       | Thành viên                  | Người có tài khoản hợp lệ và được phép sử dụng các chức năng dành cho người dùng đã đăng nhập. Đây là actor tổng quát của các vai trò người dùng chuyên biệt trong sơ đồ. | Thiết lập và quản lý tài khoản; quản lý email, mật khẩu và phiên đăng nhập; yêu cầu tạm ngưng hoặc đóng tài khoản. Trong toàn hệ thống, thành viên còn quản lý hồ sơ nghề nghiệp, kết nối, đăng nội dung và nhắn tin theo quyền.                                                   |
| ACT-03       | Ứng viên                    | Thành viên sử dụng hệ thống để tìm kiếm cơ hội nghề nghiệp và tham gia quá trình ứng tuyển. Actor này kế thừa các chức năng của Thành viên.                               | Cập nhật hồ sơ nghề nghiệp và CV; thiết lập mong muốn tìm việc; tìm kiếm, lưu việc làm; nộp hồ sơ; theo dõi quá trình ứng tuyển và trao đổi với bên tuyển dụng.                                                                                                                    |
| ACT-04       | Quản trị trang doanh nghiệp | Thành viên được cấp quyền đại diện và quản lý một trang doanh nghiệp. Quyền quản trị chỉ có hiệu lực đối với trang. Actor này kế thừa các chức năng của Thành viên.       | Quản lý thông tin và nội dung trang doanh nghiệp; thực hiện các hoạt động đại diện doanh nghiệp theo quyền. Với phạm vi dự án không có actor Nhà tuyển dụng riêng, vai trò này phụ trách đăng tuyển, quản lý tin tuyển dụng và xử lý hồ sơ ứng tuyển khi được cấp quyền tương ứng. |
| ACT-05       | Quản trị viên               | Người được cấp quyền quản trị ở cấp nền tảng nhằm quản lý hoạt động và xử lý các vấn đề của hệ thống.                                                                     | Quản lý tài khoản và vai trò; xử lý báo cáo vi phạm; kiểm duyệt nội dung; quản lý danh mục, cấu hình nghiệp vụ và yêu cầu hỗ trợ; theo dõi nhật ký quản trị theo quyền.                                                                                                            |
| ACT-06       | Hệ thống bên ngoài          | Các dịch vụ hoặc phần mềm nằm ngoài ranh giới hệ thống nhưng có trao đổi dữ liệu với hệ thống để hỗ trợ thực hiện nghiệp vụ.                                              | Trong phân hệ tài khoản, hỗ trợ gửi email xác minh, liên kết khôi phục mật khẩu và thông báo thay đổi tài khoản. Nhà cung cấp dịch vụ AI.                                                                                                                                          |

### 2.2 Quan hệ giữa các actor

• Ứng viên, Quản trị trang doanh nghiệp kế thừa Thành viên; vì vậy không cần vẽ lại các liên kết đến chức năng tài khoản dùng chung.

• Khách chưa đăng nhập thể hiện vai trò truy cập trước khi xác thực; sau khi đăng nhập thành công, người đó sử dụng hệ thống với vai trò Thành viên và các quyền được cấp.

• Hệ thống bên ngoài hỗ trợ xử lý nghiệp vụ

## **3. Yêu cầu chức năng**

### 3.1 Sơ đồ use-case tổng quan

<img src="assets/T_I_LI_U_C_T_Y_U_C_U_PH_N_M_M_1_/media/image10.png" style="width:6.26772in;height:5in" />

<span class="mark">// Thêm biểu đồ use-case tổng quan</span>

### 3.2 Sơ đồ use case

Biểu đồ mô tả tổng quan sự tương tác giữa các tác nhân và các chức năng chính của hệ thống.

<img src="assets/T_I_LI_U_C_T_Y_U_C_U_PH_N_M_M_1_/media/image8.png" style="width:6.26772in;height:6.04167in" />

Hình 1. Nhóm chức năng Tài khoản, Xác thực và Phiên đăng nhập

<img src="assets/T_I_LI_U_C_T_Y_U_C_U_PH_N_M_M_1_/media/image6.png" style="width:6.26772in;height:4.13889in" />

Hình 2. Nhóm chức năng Tìm việc, Tuyển dụng và Hỗ trợ doanh nghiệp

<img src="assets/T_I_LI_U_C_T_Y_U_C_U_PH_N_M_M_1_/media/image4.png" style="width:6.26772in;height:4.72222in" />

Hình 3. Nhóm chức năng Trang doanh nghiệp

<img src="assets/T_I_LI_U_C_T_Y_U_C_U_PH_N_M_M_1_/media/image7.png" style="width:6.26772in;height:5.13889in" />

Hình 4. Nhóm chức năng Quản lý hồ sơ

<img src="assets/T_I_LI_U_C_T_Y_U_C_U_PH_N_M_M_1_/media/image3.png" style="width:6.26772in;height:5.52778in" />

Hình 5. Nhóm chức năng Tìm việc và Tùy chọn nghề nghiệp

<img src="assets/T_I_LI_U_C_T_Y_U_C_U_PH_N_M_M_1_/media/image11.png" style="width:6.26772in;height:4.54167in" />

Hình 6. Nhóm chức năng Đăng tuyển/ Ứng tuyển và Xử lý ứng viên

<img src="assets/T_I_LI_U_C_T_Y_U_C_U_PH_N_M_M_1_/media/image5.png" style="width:6.26772in;height:5.68056in" />

Hình 7. Nhóm chức năng Nhắn tin và Quản lý hội thoại

<img src="assets/T_I_LI_U_C_T_Y_U_C_U_PH_N_M_M_1_/media/image9.png" style="width:6.26772in;height:5.55556in" />

Hình 8. Nhóm chức năng Mạng lưới kết nối và Theo dõi

<img src="assets/T_I_LI_U_C_T_Y_U_C_U_PH_N_M_M_1_/media/image2.png" style="width:6.26772in;height:6.31944in" />

Hình 9. Nhóm chức năng Bảng tin, Bài đăng và Tương tác

<img src="assets/T_I_LI_U_C_T_Y_U_C_U_PH_N_M_M_1_/media/image1.png" style="width:6.26772in;height:4.11111in" />

Hình 10. Nhóm chức năng Quản trị hệ thống

### 3.3 Đặc tả các Use Case

#### 3.3.1. Tài khoản, Xác thực và Phiên đăng nhập

##### 3.3.1.1. Đăng ký tài khoản

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-A01</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Đăng ký tài khoản</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép người truy cập tạo một tài khoản mới trên hệ thống.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Khách chưa đăng nhập</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Dịch vụ bên ngoài (Keycloak)</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Hệ thống đang hoạt động và cho phép đăng ký mới.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Khách truy cập chọn chức năng Đăng ký trên giao diện.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị form đăng ký.<br />
2. Khách nhập các thông tin yêu cầu (Email, Mật khẩu).<br />
3. &lt;&lt;include&gt;&gt; UC-A08 (Chấp nhận điều khoản và chính sách) tại bước này trước khi xác nhận.<br />
4. Khách xác nhận tạo tài khoản.<br />
5. Hệ thống kiểm tra thông tin tài khoản đã hợp lệ và chưa tồn tại trên hệ thống.<br />
6. Hệ thống tạo phiên đăng nhập hạn chế. Một số chức năng quan trọng sẽ yêu cầu người dùng xác minh email.<br />
7. Chuyển sang tiến trình đăng nhập lần đầu.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Tại bước 2, nếu khách chọn đăng ký qua OAuth2 thì lấy thông tin từ Provider; bỏ qua bước 5 (tạo mật khẩu); tiếp tục tại bước 6.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tại bước 5, nếu email đã tồn tại thì báo lỗi trùng lặp; yêu cầu nhập lại; tiếp tục tại bước 2.<br />
E2 — Tại bước 3, nếu UC-A08 thất bại (không đồng ý) thì hủy đăng ký; kết thúc.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Tài khoản được tạo, chờ xác minh hoặc thiết lập ban đầu.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không có tài khoản nào được tạo.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Email phải đúng định dạng, mật khẩu phải thỏa mãn độ phức tạp.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AUTH-01: Không cho phép đăng ký trùng email.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>&lt;&lt;include&gt;&gt; UC-A08 (được gọi tại bước 3).<br />
&lt;&lt;extend&gt;&gt; UC-A07 (điểm mở rộng: sau bước 7; điều kiện: không phải luồng oauth2).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AUTH-001</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.1.2. Đăng nhập

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-A02</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Đăng nhập</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Xác thực danh tính người dùng và cấp phiên làm việc.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Khách chưa đăng nhập</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Tài khoản người dùng đã tồn tại trên hệ thống và không bị khóa vĩnh viễn.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Khách truy cập chọn chức năng Đăng nhập và cung cấp thông tin xác thực.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống yêu cầu thông tin đăng nhập.<br />
2. Khách cung cấp Email và Mật khẩu (hoặc xác thực OAuth2).<br />
3. Hệ thống đối chiếu thông tin xác thực với cơ sở dữ liệu.<br />
4. &lt;&lt;include&gt;&gt; UC-A08 (Chấp nhận điều khoản và chính sách - gọi nếu có chính sách mới cập nhật).<br />
5. Hệ thống tạo và trả về session token / cookie hợp lệ.<br />
6. Chuyển hướng người dùng vào trang chủ với vai trò Thành viên.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Tại bước 2, đăng nhập qua OAuth2: Hệ thống chuyển hướng sang Provider, nhận token và xác thực; tiếp tục tại bước 5.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tại bước 3, nếu sai thông tin xác thực thì hệ thống từ chối đăng nhập, đếm số lần sai; tiếp tục tại bước 1.<br />
E2 — Tại bước 4, nếu UC-A08 thất bại thì hủy đăng nhập; kết thúc.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Người dùng đăng nhập thành công, phiên bản web/app nhận token hợp lệ.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Người dùng vẫn ở trạng thái Khách chưa đăng nhập.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Token cấp phát có thời hạn quy định (TTL).</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AUTH-02: Sai mật khẩu quá 5 lần sẽ khóa tạm thời.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>&lt;&lt;include&gt;&gt; UC-A08 (được gọi tại bước 4).<br />
&lt;&lt;extend&gt;&gt; UC-A09 (điểm mở rộng: sau bước 3; điều kiện: đăng nhập lần đầu / chưa thiết lập).<br />
&lt;&lt;extend&gt;&gt; UC-A10 (điểm mở rộng: sau khi E1 xảy ra; điều kiện: đạt ngưỡng thất bại).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AUTH-002</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.1.3. Đặt lại mật khẩu

<table>
<colgroup>
<col style="width: 37%" />
<col style="width: 62%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-A03</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Đặt lại mật khẩu</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép Khách tạo mật khẩu mới khi quên mật khẩu cũ.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Khách chưa đăng nhập</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Hệ thống bên ngoài</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Tài khoản cần đặt lại tồn tại và được đăng ký bằng phương thức Email/Mật khẩu.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Khách chọn chức năng 'Quên mật khẩu'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Khách nhập email cần khôi phục.<br />
2. Hệ thống tạo mã khôi phục (OTP/Link) có thời hạn.<br />
3. Hệ thống bên ngoài (Email service) gửi thư chứa mã khôi phục.<br />
4. Khách truy cập liên kết khôi phục và nhập mật khẩu mới.<br />
5. Hệ thống cập nhật mật khẩu mới vào cơ sở dữ liệu.<br />
6. Hệ thống hủy tất cả các phiên đăng nhập cũ (để bảo mật).</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tại bước 2, nếu email không tồn tại hoặc đăng ký qua OAuth2 thì hệ thống vẫn báo 'Đã gửi email' (để tránh rò rỉ thông tin) nhưng thực chất không gửi mã; kết thúc.<br />
E2 — Tại bước 4, nếu mã khôi phục hết hạn hoặc sai thì báo lỗi; kết thúc.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Mật khẩu mới được thiết lập, các phiên cũ bị hủy.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Mật khẩu cũ giữ nguyên.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Mã khôi phục chỉ dùng 1 lần, hết hạn sau 15 phút.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AUTH-03: Mật khẩu mới không được trùng với mật khẩu gần nhất.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AUTH-003</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.1.4. Đổi mật khẩu

<table>
<colgroup>
<col style="width: 37%" />
<col style="width: 62%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-A04</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Đổi mật khẩu</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép Thành viên chủ động thay đổi mật khẩu khi đang đăng nhập.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Tài khoản hiện tại đăng ký bằng phương thức Email/Mật khẩu.<br />
PRE-02: Đã đăng nhập vào hệ thống (không phải là Khách).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn 'Đổi mật khẩu' trong phần Cài đặt tài khoản.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Thành viên yêu cầu đổi mật khẩu.<br />
2. &lt;&lt;include&gt;&gt; UC-A11 (Xác thực lại danh tính) được gọi trước khi nhập mật khẩu mới.<br />
3. Hệ thống yêu cầu nhập mật khẩu mới và xác nhận mật khẩu mới.<br />
4. Thành viên nhập và xác nhận.<br />
5. Hệ thống lưu mật khẩu mới và cập nhật trạng thái bảo mật.<br />
6. (Mở rộng) Hệ thống gọi thông báo thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tại bước 2, nếu UC-A11 thất bại thì từ chối đổi mật khẩu; kết thúc.<br />
E2 — Tại bước 4, nếu mật khẩu mới không hợp lệ hoặc trùng mật khẩu cũ thì báo lỗi; yêu cầu nhập lại; tiếp tục tại bước 3.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Mật khẩu được thay đổi.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Mật khẩu giữ nguyên.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Tuân thủ quy tắc độ phức tạp mật khẩu.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AUTH-04: Yêu cầu đăng nhập lại trên các thiết bị khác sau khi đổi mật khẩu.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>&lt;&lt;include&gt;&gt; UC-A11 (được gọi tại bước 2; thất bại sẽ dừng quy trình).<br />
&lt;&lt;extend&gt;&gt; UC-A12 (điểm mở rộng: sau bước 5; điều kiện: thay đổi mật khẩu thành công).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AUTH-004</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.1.5. Thay đổi email tài khoản

<table>
<colgroup>
<col style="width: 37%" />
<col style="width: 62%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-A05</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Thay đổi email tài khoản</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép Thành viên cập nhật địa chỉ email dùng để đăng nhập.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Hệ thống bên ngoài</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập vào hệ thống.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn 'Thay đổi Email' trong cài đặt.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Thành viên yêu cầu đổi email.<br />
2. &lt;&lt;include&gt;&gt; UC-A11 (Xác thực lại danh tính).<br />
3. Hệ thống yêu cầu nhập địa chỉ email mới.<br />
4. Thành viên cung cấp email mới.<br />
5. Hệ thống gửi mã xác minh đến email mới.<br />
6. Thành viên nhập mã xác minh.<br />
7. Hệ thống cập nhật email chính.<br />
8. (Mở rộng) Gửi thông báo thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Tại bước 4, nếu email mới đã được sử dụng, báo lỗi và yêu cầu email khác.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tại bước 2, nếu UC-A11 thất bại, từ chối thay đổi.<br />
E2 — Tại bước 6, nếu mã xác minh hết hạn/sai, yêu cầu lấy lại mã hoặc hủy tác vụ.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Email mới được cập nhật, dùng để đăng nhập cho các phiên sau.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Email cũ giữ nguyên.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Email định dạng chuẩn RFC 5322.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AUTH-05: Gửi thông báo cảnh báo về email cũ khi có sự thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>&lt;&lt;include&gt;&gt; UC-A11 (tại bước 2).<br />
&lt;&lt;extend&gt;&gt; UC-A12 (điểm mở rộng: sau bước 7; điều kiện: email đã đổi).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AUTH-005</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.1.6. Quản lý phiên / Đăng xuất

<table>
<colgroup>
<col style="width: 37%" />
<col style="width: 62%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-A06</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Quản lý phiên / Đăng xuất</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép Thành viên đăng xuất khỏi thiết bị hiện tại hoặc hủy các phiên đăng nhập khác.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập vào hệ thống.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn 'Đăng xuất' hoặc 'Đăng xuất khỏi tất cả thiết bị'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Thành viên yêu cầu xem danh sách phiên hoạt động hoặc yêu cầu Đăng xuất.<br />
2. Hệ thống hiển thị các phiên (nếu xem) hoặc thực hiện hủy session token hiện tại.<br />
3. Nếu chọn Đăng xuất, hệ thống chuyển hướng về trang chủ/đăng nhập.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Tại bước 2, nếu chọn 'Hủy một phiên khác', hệ thống thu hồi token của phiên đó mà không ảnh hưởng phiên hiện tại.<br />
A2 — Tại bước 2, nếu chọn 'Đăng xuất khỏi tất cả', hệ thống thu hồi toàn bộ token của người dùng.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Nếu gặp sự cố mạng lúc gửi yêu cầu, hệ thống xóa token tại client (Local Storage) để ép đăng xuất cục bộ.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Các phiên được chỉ định bị hủy, không thể sử dụng để truy cập hệ thống.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Phiên giữ nguyên trạng thái.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Danh sách phiên hiển thị địa chỉ IP, trình duyệt, thời gian đăng nhập.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AUTH-06: Bắt buộc gọi API thu hồi Refresh Token trên server.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AUTH-006</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.1.7. Xác minh email

<table>
<colgroup>
<col style="width: 35%" />
<col style="width: 64%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-A07</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xác minh email</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Xác nhận chủ sở hữu thực sự của địa chỉ email.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Hệ thống bên ngoài</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Địa chỉ email cần xác minh chưa được kích hoạt.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Hệ thống gọi chức năng này (được extend từ Đăng ký) để gửi OTP.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống sinh mã OTP hoặc Link xác minh.<br />
2. Hệ thống bên ngoài (Dịch vụ Email) nhận yêu cầu và gửi email.<br />
3. Khách truy cập email và nhập mã OTP (bao gồm 6 số) vào hệ thống.<br />
4. Hệ thống kiểm tra mã và đổi trạng thái email thành 'Đã xác minh'.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Khách yêu cầu gửi lại mã xác minh ở bước 3, hệ thống sinh mã mới và quay lại bước 2.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tại bước 4, nếu mã sai hoặc quá hạn, báo lỗi và yêu cầu gửi lại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Email được đánh dấu là đã xác minh.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Email chưa xác minh, tài khoản bị hạn chế.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Mã xác minh có hiệu lực trong 5 phút.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AUTH-07: Giới hạn số lần gửi lại mã (VD: 3 lần/10 phút).</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Extends UC-A01.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AUTH-007</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.1.8. Chấp nhận điều khoản và chính sách

<table>
<colgroup>
<col style="width: 36%" />
<col style="width: 63%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-A08</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Chấp nhận điều khoản và chính sách</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Đảm bảo người dùng đồng ý với các thỏa thuận pháp lý của hệ thống.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Khách chưa đăng nhập</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>Không có.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Hệ thống gọi chức năng này trong quá trình Đăng ký hoặc Đăng nhập (khi có chính sách mới).</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị nội dung Điều khoản dịch vụ và Chính sách bảo mật.<br />
2. Yêu cầu người dùng đánh dấu vào ô 'Tôi đồng ý' hoặc nhấn nút xác nhận.<br />
3. Người dùng thực hiện xác nhận.<br />
4. Hệ thống ghi nhận trạng thái đồng ý (kèm phiên bản chính sách và timestamp).</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Người dùng từ chối đồng ý, hệ thống trả về thông báo lỗi hoặc hủy tiến trình gọi nó.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Trạng thái pháp lý của người dùng được cập nhật là 'Đã đồng ý'.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không ghi nhận đồng ý.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Phải lưu log chứa ID người dùng, IP, timestamp và phiên bản Terms.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AUTH-08: Mọi tài khoản hoạt động phải có cờ đồng ý với phiên bản mới nhất.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Included by UC-A01, UC-A02.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AUTH-008</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.1.9. Thiết lập tài khoản ban đầu

<table>
<colgroup>
<col style="width: 35%" />
<col style="width: 64%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-A09</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Thiết lập tài khoản ban đầu</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Thu thập thông tin cá nhân cơ bản để kích hoạt chức năng Thành viên.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Tài khoản mới tạo, chưa hoàn thiện hồ sơ cơ bản.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Được kích hoạt khi người dùng lần đầu Đăng nhập (hoặc Đăng ký thành công).</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị wizard các bước thiết lập: Vai trò (Ứng viên/Tuyển dụng), Tên hiển thị, Ảnh đại diện.<br />
2. Thành viên điền thông tin và nhấn Lưu.<br />
3. Hệ thống cập nhật hồ sơ và đánh dấu hoàn thành thiết lập.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Thành viên chọn 'Bỏ qua' ở một số bước không bắt buộc, hệ thống vẫn đánh dấu hoàn thành thiết lập tối thiểu.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Kết nối gián đoạn khi đang lưu, hệ thống bảo lưu thông tin đã nhập và yêu cầu thử lại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Hồ sơ cơ bản được cập nhật, cờ 'Chưa thiết lập' bị gỡ.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Tài khoản vẫn ở trạng thái chờ thiết lập ban đầu.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Chỉ áp dụng các trường dữ liệu bắt buộc (Tên, Loại tài khoản).</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AUTH-09: Không cho phép truy cập tính năng khác nếu chưa hoàn thành thiết lập bắt buộc.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Extends UC-A02 (điều kiện: đạt trạng thái chưa thiết lập ban đầu).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AUTH-009</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.1.10. Xác minh bổ sung / Tạm hạn chế đăng nhập

<table>
<colgroup>
<col style="width: 35%" />
<col style="width: 64%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-A10</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xác minh bổ sung / Tạm hạn chế đăng nhập</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Bảo vệ tài khoản khi phát hiện dấu hiệu rủi ro (đăng nhập sai nhiều lần).</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Khách chưa đăng nhập</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>Không có.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Khách đăng nhập thất bại vượt quá ngưỡng an toàn (ví dụ: 5 lần) trong 3 phút.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống phát hiện ngưỡng đăng nhập thất bại bị vượt.<br />
2. Hệ thống chuyển tài khoản sang trạng thái tạm hạn chế đăng nhập (Lockout).<br />
3. Hệ thống hiển thị thông báo yêu cầu xác minh Captcha hoặc chờ hết thời gian phạt (Cooldown).<br />
4. Người dùng thực hiện xác minh Captcha hoặc chờ.<br />
5. Hệ thống gỡ hạn chế.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Nếu tài khoản nghi ngờ bị tấn công, hệ thống gửi email cảnh báo bảo mật cho chủ tài khoản.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Người dùng nhập sai Captcha liên tục, khóa tài khoản tạm thời 15 phút.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Tài khoản được mở khóa trạng thái đăng nhập.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Tài khoản tiếp tục bị tạm hạn chế.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Thời gian Cooldown mặc định là 15 phút.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AUTH-10: Các lượt đăng nhập sai phải được lưu log (IP, thời gian).</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Extends UC-A02 (điều kiện: đạt ngưỡng đăng nhập thất bại).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AUTH-010</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.1.11. Xác thực lại danh tính

<table>
<colgroup>
<col style="width: 35%" />
<col style="width: 64%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-A11</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xác thực lại danh tính</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Yêu cầu Thành viên chứng minh lại danh tính trước khi thực hiện các hành động nhạy cảm.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập vào hệ thống.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Hệ thống gọi chức năng này (được include từ UC-A04, UC-A05, UC-A13).</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống yêu cầu Thành viên nhập mật khẩu hiện tại hoặc mã OTP.<br />
2. Thành viên cung cấp thông tin xác thực.<br />
3. Hệ thống kiểm tra.<br />
4. Thông tin xác thực đúng, hệ thống trả về kết quả Thành công cho Use Case gốc.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Hệ thống kiểm tra thấy phiên đăng nhập vừa thực hiện xác thực trong vòng 5 phút qua, tự động trả về Thành công mà không cần hỏi lại.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tại bước 3, sai mật khẩu/OTP, hệ thống báo lỗi và cho phép thử lại (tối đa 3 lần).<br />
E2 — Thử sai quá 3 lần, hệ thống trả về kết quả Thất bại và hủy phiên đăng nhập hiện tại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Danh tính được xác thực, Use Case gốc tiếp tục xử lý.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Xác thực thất bại, tiến trình Use Case gốc bị hủy.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Ghi log truy cập nhạy cảm.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AUTH-11: Yêu cầu xác thực lại cho mọi hành động thay đổi định danh hoặc xóa dữ liệu cá nhân.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Included by UC-A04, UC-A05, UC-A13.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AUTH-011</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.1.12. Thông báo thay đổi tài khoản quan trọng

<table>
<colgroup>
<col style="width: 35%" />
<col style="width: 64%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-A12</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Thông báo thay đổi tài khoản quan trọng</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Gửi cảnh báo kịp thời cho chủ tài khoản khi có thay đổi bảo mật.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Hệ thống bên ngoài</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Tài khoản có thay đổi liên quan đến mật khẩu hoặc email.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Hệ thống gọi chức năng này sau khi đổi mật khẩu/email thành công.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống sinh thông điệp cảnh báo bảo mật.<br />
2. Chuyển yêu cầu gửi tin đến Hệ thống bên ngoài (Email/SMS gateway).<br />
3. Hệ thống bên ngoài gửi tin nhắn đến địa chỉ liên lạc cũ và mới (nếu đổi email).<br />
4. Người dùng nhận được thông báo.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Dịch vụ gửi tin nhắn thất bại, hệ thống ghi log retry tự động.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Thông báo bảo mật được gửi đi.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Thông báo không được gửi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Nội dung cảnh báo bao gồm thời gian, IP và trình duyệt thực hiện thay đổi.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AUTH-12: Bắt buộc gửi cảnh báo về email/số điện thoại cũ trước khi thay thế.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Extends UC-A04 (điều kiện: đổi mật khẩu thành công), UC-A05 (điều kiện: email đã đổi).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AUTH-012</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.1.13. Tạm ngưng / Đóng tài khoản

<table>
<colgroup>
<col style="width: 34%" />
<col style="width: 65%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-A13</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Tạm ngưng / Đóng tài khoản</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép Thành viên tự vô hiệu hóa tài khoản của mình.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập vào hệ thống.<br />
PRE-02: Tài khoản không bị nợ phí hoặc vi phạm đang chờ xử lý.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn 'Đóng tài khoản' trong phần cài đặt.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Thành viên yêu cầu Đóng/Tạm ngưng tài khoản.<br />
2. Hệ thống hiển thị cảnh báo về việc mất dữ liệu và yêu cầu chọn lý do.<br />
3. Thành viên xác nhận và chọn lý do.<br />
4. &lt;&lt;include&gt;&gt; UC-A11 (Xác thực lại danh tính) được gọi trước khi thực thi.<br />
5. Hệ thống đổi trạng thái tài khoản thành 'Tạm ngưng/Đóng', ẩn toàn bộ hồ sơ công khai.<br />
6. Hệ thống đăng xuất khỏi tất cả phiên và kết thúc.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Nếu chọn 'Tạm ngưng', tài khoản có thể được tự động khôi phục nếu người dùng đăng nhập lại trong vòng 30 ngày.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tại bước 4, nếu xác thực UC-A11 thất bại, từ chối đóng tài khoản.<br />
E2 — Tài khoản đang quản trị trang Doanh nghiệp duy nhất, báo lỗi yêu cầu chuyển quyền sở hữu trước khi đóng.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Tài khoản bị đóng/ẩn, hồ sơ không còn truy cập được trên hệ thống.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Tài khoản vẫn hoạt động bình thường.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Dữ liệu người dùng sẽ được lưu trữ ẩn trong 30 ngày trước khi xóa vĩnh viễn.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AUTH-13: Khôi phục tài khoản trong 30 ngày bằng cách đăng nhập lại.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>&lt;&lt;include&gt;&gt; UC-A11 (được gọi tại bước 4).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AUTH-013</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

#### 3.3.2. Trợ lý AI - CV, Tìm việc, tuyển dụng

##### 3.3.2.1. Phân tích CV và đề xuất điểm cần cải thiện

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-AI01</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Phân tích CV và đề xuất điểm cần cải thiện</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Chỉ ra các vấn đề về cấu trúc, cách diễn đạt, mức độ rõ ràng của thông tin trên CV và gợi ý bổ sung.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Ứng viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Ứng viên đã đăng nhập.<br />
PRE-02: Ứng viên có ít nhất 1 CV đã lưu trên hệ thống hoặc tải lên CV hợp lệ.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Ứng viên chọn tính năng 'Phân tích CV bằng AI'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Ứng viên chọn CV để phân tích.<br />
2. Hệ thống AI tiếp nhận và đọc dữ liệu CV.<br />
3. AI đánh giá cấu trúc, cách diễn đạt và độ đầy đủ thông tin.<br />
4. AI tạo báo cáo đề xuất cải thiện (cấu trúc, từ ngữ, thông tin thiếu).<br />
5. Hệ thống hiển thị báo cáo cho ứng viên.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tại bước 2, nếu CV định dạng không đọc được hoặc trống, hệ thống thông báo lỗi yêu cầu cung cấp lại CV.<br />
E2 — Timeout khi AI xử lý, thông báo hệ thống bận và yêu cầu thử lại sau.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Hiển thị đề xuất cải thiện CV thành công.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Trạng thái CV giữ nguyên, không có đề xuất nào được tạo.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Kích thước CV tải lên tối đa 5MB, định dạng PDF/DOCX.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AI-01: AI không tự động thay đổi nội dung CV gốc của ứng viên khi chưa được duyệt.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AI-001</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.2.2. Đề xuất điều chỉnh CV theo yêu cầu tuyển dụng

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-AI02</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Đề xuất điều chỉnh CV theo yêu cầu tuyển dụng</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Đề xuất tối ưu hóa CV sao cho phù hợp nhất với một vị trí công việc cụ thể dựa trên dữ liệu có sẵn.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Ứng viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Ứng viên đã đăng nhập.<br />
PRE-02: Ứng viên đang xem một vị trí tuyển dụng cụ thể.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Ứng viên bấm 'Điều chỉnh CV cho vị trí này'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống gửi CV hiện tại và Mô tả công việc (JD) cho AI.<br />
2. AI đối chiếu kỹ năng/kinh nghiệm trong CV với JD.<br />
3. AI đề xuất viết lại mục tiêu nghề nghiệp, làm nổi bật kỹ năng liên quan có trong dữ liệu ứng viên.<br />
4. Hệ thống hiển thị bản nháp điều chỉnh.<br />
5. (Mở rộng) Ứng viên chọn áp dụng đề xuất.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Nếu ứng viên chưa có kỹ năng yêu cầu trong CV nhưng có nhắc đến trong lịch sử, AI đưa ra câu hỏi xác nhận trước khi thêm vào.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — JD quá ngắn hoặc không rõ ràng, hệ thống cảnh báo không đủ dữ liệu để đề xuất chính xác.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Hiển thị bản nháp CV đã tối ưu.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Bản nháp bị hủy bỏ.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Chỉ dựa trên dữ liệu ứng viên đã cung cấp.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AI-02: AI tuyệt đối không tự tạo kinh nghiệm, kỹ năng hoặc chứng chỉ giả.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>&lt;&lt;extend&gt;&gt; UC-AI01 (điểm mở rộng: khi ứng viên muốn áp dụng sửa đổi vào CV chính; điều kiện: chọn áp dụng đề xuất).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AI-002</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.2.3. Tìm việc phù hợp với CV

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-AI03</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Tìm việc phù hợp với CV</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Tìm kiếm và sắp xếp các việc làm đang mở theo mức độ phù hợp với hồ sơ ứng viên.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Ứng viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Ứng viên đã đăng nhập và có CV/Hồ sơ hợp lệ.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Ứng viên truy cập mục 'Việc làm phù hợp'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Ứng viên thiết lập bộ lọc (tùy chọn: địa điểm, mức lương).<br />
2. Hệ thống tìm kiếm các công việc đang tuyển dụng thỏa mãn bộ lọc.<br />
3. AI tính toán điểm phù hợp giữa CV ứng viên và các công việc tìm được.<br />
4. Hệ thống sắp xếp công việc theo điểm số giảm dần.<br />
5. Hệ thống hiển thị danh sách, kèm lý do đề xuất cho mỗi công việc.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Không tìm thấy việc làm nào phù hợp, hệ thống gợi ý ứng viên mở rộng bộ lọc.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Danh sách việc làm phù hợp được hiển thị.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị danh sách.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Kết quả được phân trang (mặc định 20 công việc/trang).</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AI-03: Lý do đề xuất phải chỉ rõ kỹ năng nào khớp với yêu cầu.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>&lt;&lt;extend&gt;&gt; UC-AI01 (điểm mở rộng: khi ứng viên muốn cải thiện CV để khớp việc làm hơn; điều kiện: chọn phân tích CV với job này).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AI-003</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.2.4. Đối chiếu CV với yêu cầu tuyển dụng

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-AI04</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Đối chiếu CV với yêu cầu tuyển dụng</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Đánh giá chi tiết mức độ đáp ứng của một CV cụ thể đối với một JD cụ thể.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Ứng viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Ứng viên đã đăng nhập và có CV hợp lệ.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Ứng viên chọn tính năng 'Đối chiếu CV'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Ứng viên chọn 1 CV và 1 Tin tuyển dụng.<br />
2. AI phân tích và đối chiếu từ khóa, kỹ năng, kinh nghiệm.<br />
3. Hệ thống hiển thị kết quả phân loại: Tiêu chí phù hợp, Tiêu chí chưa đáp ứng, Tiêu chí chưa đủ thông tin.<br />
4. Hệ thống trích dẫn căn cứ từ CV và JD cho từng đánh giá.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Lỗi trích xuất văn bản từ CV, hệ thống yêu cầu kiểm tra lại file.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Hiển thị bảng đối chiếu chi tiết.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị kết quả.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Phải trích dẫn được đoạn text gốc làm bằng chứng.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AI-04: Cung cấp điểm số phù hợp (Match Score %).<br />
BR-AI-05: Chức năng này độc lập với việc chỉnh sửa CV.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AI-004</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.2.5. Xem lại, chỉnh sửa và lưu phiên bản CV từ đề xuất

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-AI05</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem lại, chỉnh sửa và lưu phiên bản CV từ đề xuất</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép ứng viên kiểm soát bản CV cuối cùng trước khi lưu.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Ứng viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Ứng viên đang ở màn hình xem bản nháp đề xuất CV (từ UC-AI02 hoặc UC-AI01).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Ứng viên thao tác trên bản nháp (Chỉnh sửa / Lưu / Hủy).</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị bản nháp CV dạng văn bản có thể chỉnh sửa, highlight các điểm AI thay đổi.<br />
2. Ứng viên xem xét, chỉnh sửa thủ công các nội dung nếu cần.<br />
3. Ứng viên nhấn 'Lưu thành CV mới' hoặc 'Cập nhật CV hiện tại'.<br />
4. Hệ thống lưu trữ phiên bản CV.<br />
5. Hệ thống thông báo thành công.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Ứng viên nhấn 'Bỏ qua đề xuất', hệ thống đóng màn hình và không lưu bất cứ thay đổi nào.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Mất kết nối khi đang lưu, hệ thống tự động lưu nháp cục bộ (local storage) và báo lỗi mạng.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Một bản CV mới hoặc được cập nhật được lưu thành công, bản CV gốc không bị mất (nếu lưu mới).</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Bản CV gốc giữ nguyên trạng thái cũ.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Hỗ trợ định dạng Rich Text.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AI-06: Luôn giữ phiên bản CV gốc trừ khi ứng viên chủ động chọn ghi đè.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AI-005</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.2.6. Thiết lập tiêu chí sàng lọc

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-AI06</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Thiết lập tiêu chí sàng lọc</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cung cấp tiêu chí cho AI để phục vụ việc sàng lọc hồ sơ tự động.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Tài khoản có quyền quản trị tuyển dụng trên trang doanh nghiệp.<br />
PRE-02: Đang ở giao diện quản lý tin tuyển dụng.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Quản trị viên chọn 'Thiết lập tiêu chí sàng lọc'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị các tiêu chí chiết xuất từ JD (kinh nghiệm, kỹ năng, học vấn).<br />
2. Quản trị viên phân loại tiêu chí thành 'Bắt buộc' và 'Ưu tiên'.<br />
3. Quản trị viên điều chỉnh trọng số (nếu có) và lưu.<br />
4. Hệ thống ghi nhận cấu hình sàng lọc cho vị trí này.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Thiếu tiêu chí bắt buộc, hệ thống cảnh báo và yêu cầu chọn ít nhất 1 tiêu chí bắt buộc.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Tiêu chí sàng lọc được lưu thành công.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Tiêu chí giữ nguyên trạng thái cũ.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Tiêu chí phải có nguồn gốc từ JD hoặc chọn từ thư viện chuẩn của hệ thống.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AI-07: Các tiêu chí bắt buộc (Must-have) nếu ứng viên không đạt sẽ bị đánh dấu 'Không phù hợp' ngay lập tức.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AI-006</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.2.7. Sàng lọc CV và đề xuất ứng viên phù hợp

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-AI07</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Sàng lọc CV và đề xuất ứng viên phù hợp</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Đánh giá và phân loại danh sách ứng viên gửi hồ sơ dựa trên tiêu chí thiết lập trước.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Có ít nhất 1 hồ sơ ứng tuyển mới.<br />
PRE-02: Đã gọi UC-AI06 (hoặc dùng tiêu chí mặc định).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Quản trị viên bấm 'Chạy AI Sàng lọc' hoặc hệ thống tự động chạy khi có CV mới.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. &lt;&lt;include&gt;&gt; UC-AI06 (Lấy thiết lập tiêu chí sàng lọc).<br />
2. AI phân tích từng CV trong danh sách.<br />
3. Đối chiếu CV với tiêu chí, chấm điểm (Match Score).<br />
4. Phân loại ứng viên thành các nhóm: Phù hợp, Tiềm năng, Không phù hợp.<br />
5. Đề xuất danh sách ứng viên phù hợp kèm đánh giá chi tiết (tiêu chí đạt/chưa đạt).<br />
6. Hệ thống hiển thị danh sách cho quản trị viên.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Nếu chạy tự động, bước 6 sẽ là gửi thông báo 'Đã có kết quả sàng lọc' đến Quản trị viên.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Hệ thống AI quá tải, đưa tác vụ vào hàng đợi và thông báo 'Đang xử lý'.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Danh sách ứng viên được chấm điểm và phân loại.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Trạng thái ứng viên giữ nguyên 'Chưa xử lý'.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Kết quả sàng lọc lưu trong cơ sở dữ liệu để phục vụ UC-AI08.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AI-08: Ứng viên không đạt tiêu chí bắt buộc sẽ vào nhóm 'Không phù hợp'.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>&lt;&lt;include&gt;&gt; UC-AI06 (tại bước 1).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AI-007</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.2.8. Xem xét kết quả AI và duyệt danh sách ứng viên

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-AI08</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem xét kết quả AI và duyệt danh sách ứng viên</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Quyết định cuối cùng thuộc về con người; xác nhận hoặc từ chối đề xuất của AI.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Có kết quả sàng lọc từ UC-AI07.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Quản trị viên mở xem một hồ sơ ứng viên đã được AI phân tích.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị CV gốc kèm bảng phân tích của AI.<br />
2. Quản trị viên xem xét đối chiếu.<br />
3. Quản trị viên quyết định: 'Chuyển vòng phỏng vấn', 'Loại', hoặc 'Lưu hồ sơ'.<br />
4. Hệ thống cập nhật trạng thái ứng viên.<br />
5. Quản trị viên có thể ghi chú lý do không đồng ý với AI để huấn luyện lại (Feedback).</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>Không có</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Trạng thái ứng viên được cập nhật.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không có</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Feedback của quản trị viên được lưu để cải thiện mô hình AI.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AI-09: Kết quả của AI KHÔNG tự động thay đổi trạng thái của ứng viên sang 'Từ chối' hoặc 'Được tuyển' nếu chưa có con người duyệt.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AI-008</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.2.9. Cấu hình chatbot và quản lý nguồn trả lời

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-AI09</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Cấu hình chatbot và quản lý nguồn trả lời</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Thiết lập nội dung và cách thức chatbot trả lời các câu hỏi về doanh nghiệp.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Tài khoản có quyền quản trị cài đặt AI trên trang doanh nghiệp.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Quản trị viên truy cập phần 'Cài đặt Chatbot AI'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Quản trị viên Bật/Tắt tính năng Chatbot.<br />
2. Quản trị viên cung cấp tài liệu nguồn (FAQ, chính sách công ty, văn hóa) hoặc URL để AI học.<br />
3. Quản trị viên cài đặt điều kiện chuyển tiếp (VD: hỏi về lương -&gt; chuyển cho HR).<br />
4. Hệ thống lưu cấu hình và khởi tạo chatbot theo dữ liệu mới.<br />
5. Hệ thống thông báo hoàn tất.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tài liệu nguồn không hợp lệ hoặc quá dung lượng, hệ thống báo lỗi.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Chatbot được cập nhật kiến thức và quy tắc chuyển tiếp mới.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Chatbot dùng cấu hình cũ.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Nguồn tài liệu dạng text, pdf (max 10MB).</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AI-10: Chatbot chỉ được trả lời dựa trên phạm vi nguồn tài liệu đã cung cấp.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AI-009</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.2.10. Trao đổi với chatbot của doanh nghiệp

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-AI10</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Trao đổi với chatbot của doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép Thành viên tìm hiểu thông tin nhanh về doanh nghiệp thông qua AI.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Thành viên đã đăng nhập.<br />
PRE-02: Chatbot của trang doanh nghiệp đang ở trạng thái 'Bật' (UC-AI09).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên mở khung chat với Trang doanh nghiệp.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Thành viên đặt câu hỏi (VD: 'Quy trình phỏng vấn thế nào?').<br />
2. Hệ thống AI phân tích câu hỏi và truy xuất kiến thức (từ UC-AI09).<br />
3. AI sinh câu trả lời tự động và gửi lại.<br />
4. Tin nhắn hiển thị rõ nhãn 'Trả lời tự động bởi AI'.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Nếu Thành viên bấm nút 'Yêu cầu gặp nhân viên hỗ trợ', thực hiện &lt;&lt;extend&gt;&gt; UC-AI11.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — AI không tìm thấy câu trả lời trong nguồn tài liệu, trả lời 'Tôi chưa có thông tin về vấn đề này', sau đó &lt;&lt;extend&gt;&gt; UC-AI11.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Câu hỏi được trả lời.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không có</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Lịch sử chat được lưu trữ để phục vụ chuyển tiếp.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AI-11: Chatbot không được tiết lộ thông tin mật hoặc dữ liệu nằm ngoài phạm vi đã cấu hình.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>&lt;&lt;extend&gt;&gt; UC-AI11 (điểm mở rộng: khi người dùng chủ động yêu cầu hoặc khi bot không xử lý được).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AI-010</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.2.11. Chuyển yêu cầu hỗ trợ đến người quản trị

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-AI11</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Chuyển yêu cầu hỗ trợ đến người quản trị</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Chuyển cuộc trò chuyện từ AI sang người thật khi cần thiết.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Thành viên</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đang trong phiên trò chuyện của UC-AI10.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Được kích hoạt tự động (bot không biết trả lời/khớp luật chuyển tiếp) hoặc do Thành viên bấm yêu cầu.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống tạm ngưng phản hồi tự động của chatbot trong cuộc hội thoại này.<br />
2. Tóm tắt nội dung cuộc chat hiện tại.<br />
3. Gửi thông báo đến Quản trị viên (kèm nội dung tóm tắt).<br />
4. Thông báo cho Thành viên: 'Yêu cầu của bạn đang được chuyển đến chuyên viên...'.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Không có quản trị viên nào online, thông báo 'Hiện không có chuyên viên trực, chúng tôi sẽ phản hồi sau'.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Cuộc hội thoại được đưa vào hàng đợi chờ xử lý của con người.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không có</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Bản tóm tắt chỉ bao gồm nội dung phiên hiện tại.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AI-12: Khi đã chuyển tiếp, AI không được phép xen ngang trả lời tự động.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Extends UC-AI10.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AI-011</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.2.12. Tiếp nhận và trực tiếp hỗ trợ hội thoại

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-AI12</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Tiếp nhận và trực tiếp hỗ trợ hội thoại</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Con người (Quản trị viên) trực tiếp xử lý vấn đề của Thành viên.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Có cuộc hội thoại đang trong trạng thái chờ hỗ trợ (từ UC-AI11).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Quản trị viên nhấn 'Tiếp nhận' cuộc trò chuyện.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Quản trị viên đọc lịch sử và tóm tắt cuộc chat.<br />
2. Quản trị viên gõ tin nhắn phản hồi và gửi.<br />
3. Thành viên nhận được phản hồi từ Quản trị viên (nhãn AI biến mất).<br />
4. Hai bên trao đổi bình thường.<br />
5. Quản trị viên kết thúc hỗ trợ, có thể đóng chat hoặc trả lại quyền cho chatbot.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>Không có</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Vấn đề của người dùng được giải quyết bởi con người.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không có</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Ghi nhận thời gian phản hồi (Response Time) của quản trị viên.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-AI-13: Quản trị viên có quyền ghi đè toàn bộ hành vi của chatbot trong phiên hội thoại đó.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-AI-012</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

#### 

#### 

#### 3.3.3. Nhóm chức năng Trang doanh nghiệp

##### 3.3.3.1. Tạo trang doanh nghiệp

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ORG01</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Tạo trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép thành viên tạo trang đại diện cho một tổ chức hoặc doanh nghiệp trên hệ thống.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Tài khoản thành viên đang hoạt động.<br />
PRE-02: Chưa bị khóa quyền tạo trang doanh nghiệp.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn 'Tạo trang doanh nghiệp mới'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Thành viên nhập tên doanh nghiệp, ngành nghề, và quy mô.<br />
2. Thành viên thiết lập đường dẫn trang (URL).<br />
3. Hệ thống kiểm tra đường dẫn duy nhất.<br />
4. Thành viên tải lên logo và xác nhận đồng ý điều khoản.<br />
5. Hệ thống khởi tạo trang và gán quyền Quản trị trang doanh nghiệp cho người tạo.<br />
6. Hệ thống hiển thị trang doanh nghiệp vừa tạo.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Nếu đường dẫn bị trùng lặp ở bước 3, hệ thống gọi luồng ngoại lệ E1.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Hệ thống thông báo 'Đường dẫn đã tồn tại' và yêu cầu thành viên nhập đường dẫn khác.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Trang doanh nghiệp được tạo thành công.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Trang chưa được tạo, dữ liệu không lưu.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Đường dẫn trang chỉ chứa ký tự chữ, số và dấu gạch ngang (-), không có khoảng trắng.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ORG-01: Người tạo trang mặc định là Super Admin của trang đó.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ORG-001, FR-ORG-003</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.3.2. Theo dõi / Bỏ theo dõi trang

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ORG02</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Theo dõi / Bỏ theo dõi trang</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép thành viên nhận các thông báo, bài viết từ trang doanh nghiệp.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập.<br />
PRE-02: Đang truy cập trang doanh nghiệp cụ thể.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên bấm nút 'Theo dõi' hoặc 'Bỏ theo dõi'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống tiếp nhận yêu cầu theo dõi/bỏ theo dõi.<br />
2. Hệ thống cập nhật trạng thái liên kết giữa thành viên và trang.<br />
3. Cập nhật lại số lượng người theo dõi hiển thị trên trang.<br />
4. Nút bấm chuyển sang trạng thái tương ứng.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Hệ thống lỗi kết nối, hiển thị thông báo yêu cầu thử lại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Trạng thái theo dõi được cập nhật trong cơ sở dữ liệu.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Trạng thái theo dõi giữ nguyên.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Số lượng người theo dõi phải được hiển thị chính xác.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ORG-02: Thành viên đang theo dõi sẽ thấy bài đăng của trang trên bảng tin (Newsfeed).</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ORG-007</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.3.3. Xem liên kết thành viên với doanh nghiệp

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ORG03</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem liên kết thành viên với doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Hiển thị danh sách các nhân sự/thành viên đang khai báo làm việc tại doanh nghiệp này.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Trang doanh nghiệp tồn tại và ở trạng thái công khai.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Người dùng bấm vào tab 'Nhân viên' hoặc nút 'Xem tất cả nhân viên' trên trang doanh nghiệp.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống truy vấn danh sách thành viên có hồ sơ làm việc liên kết đến doanh nghiệp này.<br />
2. Hệ thống áp dụng phân trang và lọc dữ liệu (nếu có).<br />
3. Hệ thống hiển thị danh sách các thành viên, kèm thông tin vị trí làm việc.<br />
4. Người dùng cuộn hoặc chuyển trang để xem thêm.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Không có thành viên nào liên kết, hiển thị 'Chưa có nhân viên nào khai báo làm việc tại đây'.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Danh sách nhân viên được hiển thị hợp lệ.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị danh sách.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Hiển thị theo phân trang, không quá 50 người/trang.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ORG-03: Chỉ hiển thị những thành viên có liên kết kinh nghiệm làm việc 'Hiện tại' với doanh nghiệp.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ORG-009</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.3.4. Báo cáo trang trùng lặp hoặc giả mạo

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ORG04</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Báo cáo trang trùng lặp hoặc giả mạo</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Giúp hệ thống duy trì tính toàn vẹn bằng cách cho phép người dùng báo cáo các trang giả mạo, vi phạm.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Quản trị viên (Hệ thống)</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập.<br />
PRE-02: Đang xem một trang doanh nghiệp.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên bấm nút 'Báo cáo trang này'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị form chọn lý do báo cáo (Giả mạo, Trùng lặp, Spam, Vi phạm chính sách).<br />
2. Thành viên chọn lý do, nhập mô tả (nếu cần), và gửi báo cáo.<br />
3. Hệ thống lưu báo cáo và gửi thông báo tiếp nhận thành công.<br />
4. Hệ thống chuyển báo cáo vào hàng đợi của Quản trị viên Hệ thống xử lý.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Thành viên bỏ trống trường bắt buộc, hệ thống yêu cầu điền đầy đủ thông tin.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Báo cáo được ghi nhận vào hệ thống.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Báo cáo không được tạo.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Không cho phép một người dùng gửi quá 3 báo cáo cho cùng 1 trang trong 24h.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ORG-04: Việc báo cáo không làm trang bị khóa ngay, phải chờ con người hoặc AI rà soát.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ORG-003</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.3.5. Cập nhật thông tin trang doanh nghiệp

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ORG05</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Cập nhật thông tin trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Sửa đổi các thông tin giới thiệu chung như logo, ảnh bìa, mô tả, năm thành lập, trụ sở.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Có quyền Quản trị (Admin) đối với trang này.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Quản trị viên chọn 'Chỉnh sửa trang'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị form nhập thông tin với các dữ liệu cũ đã điền.<br />
2. Quản trị viên thay đổi các trường dữ liệu (mô tả, logo, địa chỉ, website).<br />
3. Quản trị viên bấm 'Lưu thay đổi'.<br />
4. Hệ thống kiểm tra tính hợp lệ của dữ liệu.<br />
5. Hệ thống cập nhật vào cơ sở dữ liệu và tải lại giao diện trang.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Lỗi định dạng logo/ảnh bìa hoặc vượt quá dung lượng, hệ thống báo lỗi không tải lên được.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Trang được cập nhật thông tin mới.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Trang giữ nguyên thông tin cũ.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Logo tối đa 2MB, định dạng png/jpg.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ORG-05: Mọi chỉnh sửa có hiệu lực ngay lập tức trên trang công khai.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ORG-002</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.3.6. Gửi yêu cầu xác minh trang doanh nghiệp

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ORG-06</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Gửi yêu cầu xác minh trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép quản trị trang cung cấp thông tin và minh chứng về doanh nghiệp để gửi yêu cầu xác minh đến bộ phận quản trị hệ thống.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có trong luồng gửi yêu cầu. Quản trị viên hệ thống tiếp nhận và xét duyệt ở quy trình xử lý riêng.</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Người thực hiện đã đăng nhập và có quyền gửi yêu cầu xác minh cho trang.<br />
PRE-02: Trang đang hoạt động, chưa được xác minh và không có yêu cầu xác minh đang chờ xử lý.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Quản trị trang chọn Gửi yêu cầu xác minh doanh nghiệp trong phần quản lý trang.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống kiểm tra quyền của người thực hiện và trạng thái xác minh của trang.<br />
2. Hệ thống hiển thị biểu mẫu, thông tin doanh nghiệp hiện có và các minh chứng cần cung cấp.<br />
3. Quản trị trang kiểm tra, bổ sung tên doanh nghiệp, mã đăng ký/mã số thuế, địa chỉ, thông tin người đại diện và liên hệ; tải lên tài liệu chứng minh theo yêu cầu của hệ thống.<br />
4. Quản trị trang xem lại hồ sơ và xác nhận gửi yêu cầu.<br />
5. Hệ thống kiểm tra trường bắt buộc, định dạng dữ liệu, tệp minh chứng, quyền gửi và tình trạng yêu cầu tại thời điểm tiếp nhận.<br />
6. Hệ thống lưu hồ sơ yêu cầu với mã duy nhất, trang liên quan, người gửi, thời điểm gửi và trạng thái Chờ xét duyệt; đưa vào danh sách xử lý của quản trị viên hệ thống.<br />
7. Hệ thống thông báo gửi thành công và hiển thị trạng thái Chờ xét duyệt cho quản trị trang.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Tại bước 1, trang đã có yêu cầu đang chờ: hiển thị yêu cầu hiện có, không tạo yêu cầu thứ hai.<br />
A2 — Yêu cầu trước đã bị từ chối: hiển thị lý do và cho phép cung cấp hồ sơ đã chỉnh sửa để gửi lại nếu trang còn đủ điều kiện.<br />
A3 — Tại bước 4, người dùng hủy: kết thúc mà không gửi yêu cầu.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Không có quyền hoặc trang đã ngừng hoạt động: từ chối gửi.<br />
E2 — Tại bước 5, thiếu thông tin, sai định dạng hoặc tệp không hợp lệ: hiển thị lỗi cụ thể, cho phép sửa và xác nhận lại.<br />
E3 — Không lưu được hồ sơ: không báo gửi thành công; giữ dữ liệu đang nhập khi có thể. Nếu chưa xác định được kết quả do mất kết nối, kiểm tra yêu cầu đã tiếp nhận trước khi cho gửi lại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Yêu cầu được lưu đầy đủ ở trạng thái Chờ xét duyệt và sẵn sàng cho quản trị viên hệ thống xử lý. Trang chưa được đánh dấu Đã xác minh.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không tạo yêu cầu mới khi hủy hoặc khi dữ liệu không hợp lệ. Trạng thái xác minh của trang không thay đổi; không tạo bản sao nếu yêu cầu đã được tiếp nhận.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Hồ sơ gồm mã yêu cầu, mã trang, thông tin doanh nghiệp, người gửi, thông tin liên hệ, tệp minh chứng, thời điểm và trạng thái. Trường bắt buộc, định dạng và dung lượng tệp theo cấu hình hệ thống. Hồ sơ và minh chứng chỉ được truy cập bởi người được cấp quyền, không công khai trên trang.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ORG-06: Mỗi trang có tối đa một yêu cầu xác minh đang chờ xử lý. Gửi yêu cầu không đồng nghĩa được xác minh; chỉ kết quả xét duyệt hợp lệ mới thay đổi trạng thái xác minh. Việc gửi lại phải lưu được liên hệ với yêu cầu trước để theo dõi lịch sử.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có quan hệ include hoặc extend trực tiếp. Đăng nhập và quyền quản trị là tiền điều kiện; xét duyệt yêu cầu là quy trình tiếp theo, không nằm trong luồng gửi.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>Gửi yêu cầu xác minh doanh nghiệp — chưa có mã FR tương ứng được xác định trong tài liệu. FR-ORG-003 trước đây mô tả đường dẫn trang, không dùng để ánh xạ chức năng xác minh.</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.3.7. Quản lý quyền quản trị trang

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ORG07</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Quản lý quyền quản trị trang</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Phân quyền cho các thành viên khác cùng quản lý trang doanh nghiệp (Super Admin, Editor, Analyst).</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Thành viên</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Người thực hiện phải có quyền Super Admin của trang.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Super Admin vào mục 'Cài đặt quản trị viên'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Admin chọn 'Thêm quản trị viên mới'.<br />
2. Admin tìm kiếm thành viên (nhập email hoặc tên).<br />
3. Admin chọn vai trò (Ví dụ: Trình chỉnh sửa, Người phân tích).<br />
4. Hệ thống gửi thông báo mời làm quản trị cho thành viên đó.<br />
5. (Thành viên chấp nhận) Hệ thống thêm thành viên vào danh sách quản trị viên của trang.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Admin chọn Xóa quyền hoặc Đổi vai trò của một quản trị viên hiện tại (trừ quyền Super Admin cuối cùng).</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Thành viên được mời từ chối, hệ thống hủy lời mời.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Danh sách quản trị viên được cập nhật.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Danh sách quản trị viên không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Phải có ít nhất 1 Super Admin. Không thể xóa Super Admin cuối cùng.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ORG-07: Người được mời phải là kết nối cấp 1 hoặc là nhân viên của công ty.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ORG-004, FR-ORG-005</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.3.8. Mời thành viên theo dõi trang

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ORG08</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Mời thành viên theo dõi trang</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Tăng số lượng người theo dõi bằng cách mời các kết nối của quản trị viên.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Thành viên</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Admin đang ở trang doanh nghiệp.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Admin bấm 'Mời kết nối theo dõi trang'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị danh sách các kết nối mạng lưới của Admin.<br />
2. Admin tick chọn các thành viên và bấm 'Gửi lời mời'.<br />
3. Hệ thống tạo thông báo lời mời gửi đến các thành viên được chọn.<br />
4. Hệ thống trừ số lượt mời (Credit) còn lại trong tháng của trang.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Đã hết Credit mời trong tháng, hệ thống vô hiệu hóa nút gửi và báo lỗi.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Lời mời được gửi đi.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không có</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Giới hạn (ví dụ 100) Credit mời mỗi tháng, Credit sẽ được hoàn lại nếu người dùng chấp nhận lời mời.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ORG-08: Không cho phép mời những người đã từ chối lời mời trang này trước đó.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ORG-010</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.3.9. Quản lý nút hành động và thông tin liên hệ

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ORG09</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Quản lý nút hành động và thông tin liên hệ</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Tùy chỉnh Call-To-Action (CTA) trên đầu trang và thông tin liên lạc public.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Có quyền Quản trị.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Admin bấm 'Chỉnh sửa nút hành động'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Admin chọn loại nút (vd: Truy cập trang web, Đăng ký, Tìm hiểu thêm).<br />
2. Admin nhập URL đích (nếu có).<br />
3. Admin lưu thay đổi.<br />
4. Hệ thống cập nhật và hiển thị nút bấm tùy chỉnh trên giao diện public của trang.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — URL đích không hợp lệ hoặc chứa mã độc (Google Safe Browsing), hệ thống từ chối lưu.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Nút hành động được cập nhật.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Nút hành động giữ nguyên.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Chỉ được cấu hình duy nhất 1 nút CTA chính.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ORG-09: Nút hành động sẽ hiển thị trực tiếp cạnh nút 'Theo dõi' đối với khách truy cập.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ORG-011</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.3.10. Yêu cầu vô hiệu hóa trang

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ORG10</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Yêu cầu vô hiệu hóa trang</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Đóng băng và gỡ trang doanh nghiệp khỏi kết quả tìm kiếm khi không còn hoạt động.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Quản trị viên (Hệ thống)</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Tài khoản thực hiện là Super Admin.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Admin chọn 'Vô hiệu hóa trang doanh nghiệp'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị cảnh báo về hậu quả vô hiệu hóa (ẩn trang, xóa liên kết nhân viên).<br />
2. Admin đánh dấu 'Tôi xác nhận' và nhập lý do.<br />
3. Hệ thống tạo yêu cầu vô hiệu hóa và chuyển cho Quản trị viên hệ thống phê duyệt.<br />
4. Khi phê duyệt, hệ thống chuyển trạng thái trang thành 'Vô hiệu hóa'.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Nếu trang chưa từng chạy quảng cáo và không nợ cước phí, hệ thống có thể tự động vô hiệu hóa ngay mà không cần duyệt.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Trang đang chạy chiến dịch tuyển dụng/quảng cáo, hệ thống chặn việc vô hiệu hóa và yêu cầu đóng chiến dịch trước.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Trang bị vô hiệu hóa, ẩn khỏi người dùng công cộng.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Trang tiếp tục hoạt động.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Dữ liệu trang vẫn lưu trữ trong DB theo chính sách lưu giữ tối thiểu 30 ngày.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ORG-10: Các bài đăng thuộc trang sẽ bị ẩn. Thành viên đang có liên kết công việc với trang sẽ mất logo hiển thị trên hồ sơ.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ORG-012</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

#### **3.3.4. Chức năng Quản lý hồ sơ**

##### 3.3.4.1. Xem hồ sơ nghề nghiệp

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-PRO-01</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem hồ sơ nghề nghiệp</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép xem thông tin nghề nghiệp công khai của một thành viên, bao gồm kinh nghiệm, học vấn, kỹ năng và các mục nổi bật.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Hồ sơ được truy cập tồn tại và ở trạng thái công khai (hoặc người xem có quyền truy cập).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Người dùng nhấn vào tên hoặc ảnh đại diện của một thành viên.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống xác định quyền truy cập của người xem (mức hiển thị do chủ hồ sơ thiết lập).<br />
2. Hệ thống tải và hiển thị thông tin hồ sơ theo quyền: ảnh đại diện, tiêu đề, thông tin liên hệ, kinh nghiệm, học vấn, kỹ năng, chứng chỉ, nội dung nổi bật.<br />
3. Hệ thống ghi nhận lượt xem (nếu chủ hồ sơ bật tính năng thông báo xem).</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Người xem là khách chưa đăng nhập: chỉ hiển thị thông tin công khai cơ bản, ẩn chi tiết liên hệ và các phần hạn chế.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Hồ sơ bị ẩn hoặc tài khoản bị tạm ngưng: hiển thị trang thông báo "Hồ sơ không khả dụng".</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Hồ sơ được hiển thị đúng theo cấu hình quyền của chủ hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị nội dung, thông báo lỗi phù hợp.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Quyền xem phụ thuộc vào thiết lập của UC-PRO-11.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-PRO-01: Thông tin liên hệ chỉ hiển thị đối với kết nối cấp 1 hoặc khi chủ hồ sơ cấp phép công khai.<br />
BR-PRO-02: Lượt xem hồ sơ không được ghi nhận nếu người xem bật chế độ riêng tư.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-PRO-001</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.4.2. Cập nhật thông tin cá nhân và liên hệ

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-PRO-02</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Cập nhật thông tin cá nhân và liên hệ</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Chỉnh sửa họ tên, tiêu đề nghề nghiệp, địa điểm, thông tin liên hệ và các trường cơ bản.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập và đang xem hồ sơ của chính mình.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên bấm vào biểu tượng chỉnh sửa (bút chì) tại phần thông tin cá nhân.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị form chỉnh sửa với dữ liệu hiện tại.<br />
2. Thành viên cập nhật các trường: Họ tên, Tiêu đề nghề nghiệp, Địa điểm hiện tại, Email, Số điện thoại, Website cá nhân.<br />
3. Thành viên lưu thay đổi.<br />
4. Hệ thống kiểm tra dữ liệu hợp lệ.<br />
5. Hệ thống cập nhật vào cơ sở dữ liệu và đồng bộ hiển thị ngay lập tức.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Trường bắt buộc (họ tên) bị để trống: hệ thống không cho lưu và hiển thị thông báo lỗi.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Thông tin cá nhân được cập nhật và đồng bộ trên tất cả nơi hiển thị.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Thông tin giữ nguyên trạng thái cũ.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Họ tên tối đa 100 ký tự. Tiêu đề nghề nghiệp tối đa 220 ký tự.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-PRO-03: Thay đổi email liên hệ yêu cầu xác minh OTP trước khi lưu.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-PRO-002</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.4.3. Quản lý ảnh đại diện

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-PRO-03</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Quản lý ảnh đại diện</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Tải lên, cắt và cập nhật ảnh đại diện hiển thị trên hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên bấm vào ảnh đại diện và chọn "Thay đổi ảnh".</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống mở giao diện tải ảnh lên.<br />
2. Thành viên chọn tệp ảnh từ thiết bị.<br />
3. Hệ thống hiển thị công cụ cắt ảnh (crop).<br />
4. Thành viên điều chỉnh vùng cắt và xác nhận.<br />
5. Hệ thống lưu và cập nhật ảnh đại diện mới.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Thành viên chọn "Xóa ảnh đại diện": hệ thống đặt lại ảnh về mặc định (placeholder).</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tệp ảnh vượt dung lượng hoặc sai định dạng: hệ thống báo lỗi và yêu cầu chọn lại.<br />
E2 — Ảnh bị phát hiện vi phạm chính sách nội dung: hệ thống từ chối và thông báo.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Ảnh đại diện mới được hiển thị trên hồ sơ và tất cả nơi dùng ảnh đại diện.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Ảnh đại diện giữ nguyên.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Tối đa 8MB, định dạng JPG/PNG/GIF (không động). Kích thước hiển thị được crop thành hình vuông.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-PRO-04: Ảnh đại diện không được phép là hình ảnh nhạy cảm hoặc thương hiệu bên thứ ba.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-PRO-003</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.4.4. Quản lý ảnh bìa

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-PRO-04</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Quản lý ảnh bìa</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Tải lên và cập nhật ảnh bìa (background banner) hiển thị phía trên hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên bấm biểu tượng chỉnh sửa trên vùng ảnh bìa.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống mở giao diện tải ảnh bìa lên.<br />
2. Thành viên chọn ảnh từ thiết bị hoặc thư viện ảnh gợi ý của hệ thống.<br />
3. Hệ thống hiển thị xem trước (preview) ảnh bìa.<br />
4. Thành viên xác nhận.<br />
5. Hệ thống lưu ảnh bìa mới và hiển thị.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Thành viên chọn "Xóa ảnh bìa": hệ thống đặt lại về ảnh bìa mặc định.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tệp ảnh vượt dung lượng: hệ thống báo lỗi.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Ảnh bìa mới được cập nhật.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Ảnh bìa giữ nguyên.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Tối đa 8MB, định dạng JPG/PNG. Tỷ lệ hiển thị tối ưu 4:1.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-PRO-05: Hệ thống cung cấp bộ ảnh bìa mặc định theo ngành nghề để thành viên lựa chọn.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-PRO-004</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.4.5. Quản lý kinh nghiệm làm việc

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-PRO-05</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Quản lý kinh nghiệm làm việc</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Thêm, chỉnh sửa hoặc xóa các mục kinh nghiệm làm việc trong hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập và đang ở trang chỉnh sửa hồ sơ.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn "Thêm kinh nghiệm" hoặc nhấn chỉnh sửa một mục hiện có.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị form nhập kinh nghiệm: Chức danh, Tên công ty, Loại hình (toàn thời gian/bán thời gian), Thời gian làm việc, Địa điểm, Mô tả.<br />
2. Thành viên nhập thông tin tên công ty.<br />
3. Hệ thống gợi ý danh sách trang doanh nghiệp phù hợp.<br />
4. Thành viên chọn liên kết với trang doanh nghiệp hoặc nhập tự do.<br />
5. Thành viên điền đầy đủ thông tin và lưu.<br />
6. Hệ thống lưu và hiển thị mục kinh nghiệm mới trong danh sách.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Thành viên chọn "Xóa kinh nghiệm": hệ thống xác nhận lại (confirmation dialog) trước khi xóa.<br />
A2 — Thành viên không tìm thấy trang doanh nghiệp trong hệ thống: nhập tên tự do, không liên kết trang.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Ngày kết thúc nhỏ hơn ngày bắt đầu: hệ thống báo lỗi và không cho lưu.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Mục kinh nghiệm được lưu và hiển thị trên hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không có thay đổi nào được lưu.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Mô tả tối đa 2.000 ký tự. Thời gian phải hợp lệ theo lịch.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-PRO-06: Nếu liên kết với trang doanh nghiệp, tên công ty được hiển thị kèm logo trang đó.<br />
BR-PRO-07: Khi đánh dấu "Hiện đang làm việc tại đây", trường ngày kết thúc bị ẩn.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>&lt;&lt;extend&gt;&gt; UC-PRO-09 (điểm mở rộng: khi thành viên chọn liên kết với trang doanh nghiệp tại bước 4; điều kiện: chọn liên kết).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-PRO-005</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.4.6. Quản lý học vấn

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-PRO-06</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Quản lý học vấn</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Thêm, chỉnh sửa hoặc xóa các mục học vấn (trường, bằng cấp, chuyên ngành, năm học).</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập và đang ở trang chỉnh sửa hồ sơ.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn "Thêm học vấn".</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị form nhập học vấn: Tên trường, Bằng cấp, Chuyên ngành, Thời gian, Mô tả/Hoạt động.<br />
2. Thành viên nhập tên trường.<br />
3. Hệ thống gợi ý danh sách trang tổ chức giáo dục phù hợp.<br />
4. Thành viên chọn liên kết với trang tổ chức hoặc nhập tự do.<br />
5. Thành viên điền đầy đủ thông tin và lưu.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Thành viên xóa mục học vấn: hệ thống xác nhận trước khi xóa.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Năm kết thúc nhỏ hơn năm bắt đầu: hệ thống từ chối lưu.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Mục học vấn được hiển thị trong hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không có thay đổi nào được lưu.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Tối đa 3.000 ký tự phần mô tả.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-PRO-08: Nếu liên kết với trang tổ chức giáo dục, logo của trường được hiển thị.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>&lt;&lt;extend&gt;&gt; UC-PRO-09 (điểm mở rộng: khi thành viên chọn liên kết với trang tổ chức tại bước 4; điều kiện: chọn liên kết).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-PRO-006</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.4.7. Quản lý kỹ năng

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-PRO-07</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Quản lý kỹ năng</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Thêm, sắp xếp hoặc xóa các kỹ năng chuyên môn trong hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn "Thêm kỹ năng".</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị ô tìm kiếm và danh sách gợi ý kỹ năng.<br />
2. Thành viên nhập tên kỹ năng hoặc chọn từ danh sách gợi ý.<br />
3. Hệ thống thêm kỹ năng vào hồ sơ.<br />
4. Thành viên có thể kéo-thả để sắp xếp thứ tự ưu tiên.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Thành viên xóa kỹ năng: chọn biểu tượng xóa cạnh kỹ năng đó.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Kỹ năng đã tồn tại trong hồ sơ: hệ thống không cho thêm trùng lặp.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Kỹ năng được thêm và hiển thị trong hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Kỹ năng không được thêm.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Tối đa 50 kỹ năng trên một hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-PRO-09: Kỹ năng có thể được xác nhận (endorse) bởi các kết nối, và số lượt xác nhận được hiển thị.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-PRO-007</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.4.8. Quản lý giấy phép và chứng chỉ

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-PRO-08</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Quản lý giấy phép và chứng chỉ</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Ghi nhận các chứng chỉ chuyên môn, giấy phép nghề nghiệp cùng thông tin xác minh.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn "Thêm chứng chỉ".</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị form nhập: Tên chứng chỉ, Tổ chức cấp, Ngày cấp, Ngày hết hạn (nếu có), Mã chứng chỉ, URL xác minh.<br />
2. Thành viên điền thông tin và lưu.<br />
3. Hệ thống lưu và hiển thị chứng chỉ trong hồ sơ.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Thành viên chọn "Không hết hạn": trường ngày hết hạn bị ẩn.<br />
A2 — Thành viên xóa chứng chỉ: hệ thống xác nhận trước khi xóa.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — URL xác minh không hợp lệ: hệ thống cảnh báo nhưng vẫn cho phép lưu (không bắt buộc).</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Chứng chỉ được hiển thị trong phần Chứng chỉ của hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không có thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Tên chứng chỉ tối đa 200 ký tự.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-PRO-10: Chứng chỉ hết hạn vẫn được hiển thị nhưng có nhãn "Đã hết hạn".</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-PRO-008</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.4.9. Liên kết tổ chức với kinh nghiệm / học vấn

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-PRO-09</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Liên kết tổ chức với kinh nghiệm / học vấn</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép gắn logo và hồ sơ của trang tổ chức/doanh nghiệp vào mục kinh nghiệm hoặc học vấn.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đang trong luồng thêm/sửa kinh nghiệm (UC-PRO-05) hoặc học vấn (UC-PRO-06).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Được gọi tự động khi thành viên bắt đầu nhập tên công ty/trường trong UC-PRO-05 hoặc UC-PRO-06.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Khi thành viên gõ tên công ty/trường, hệ thống tìm kiếm các trang tổ chức khớp trong hệ thống.<br />
2. Hệ thống hiển thị danh sách trang gợi ý (kèm logo).<br />
3. Thành viên chọn một trang.<br />
4. Hệ thống tự động điền tên từ trang và lưu liên kết ID.<br />
5. Logo của tổ chức được hiển thị bên cạnh mục kinh nghiệm/học vấn trên hồ sơ.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Thành viên không chọn trang nào và nhập tên tự do: hệ thống lưu tên văn bản thô, không có liên kết và logo.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Không tìm thấy tổ chức phù hợp trong hệ thống: danh sách gợi ý trống, hệ thống cho phép tiếp tục nhập tay.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Mục kinh nghiệm/học vấn được liên kết với trang tổ chức và hiển thị logo.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Mục kinh nghiệm/học vấn lưu với tên văn bản thô, không liên kết.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Mỗi mục chỉ liên kết được với 1 trang tổ chức.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-PRO-11: Nếu trang tổ chức bị vô hiệu hóa sau khi liên kết, logo bị ẩn nhưng tên vẫn hiển thị.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Extended by UC-PRO-05, UC-PRO-06.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-PRO-009</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.4.10. Quản lý nội dung nổi bật

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-PRO-10</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Quản lý nội dung nổi bật</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Thêm và sắp xếp các mục nổi bật (Featured) như bài viết, bài đăng, liên kết, CV.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn "Thêm nội dung nổi bật".</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị các loại nội dung có thể thêm: Bài viết đã đăng, Liên kết ngoài, Tài liệu tải lên.<br />
2. Thành viên chọn loại và nhập nội dung tương ứng.<br />
3. Hệ thống lưu và hiển thị trong phần "Nổi bật" đầu hồ sơ.<br />
4. Thành viên có thể kéo-thả để sắp xếp thứ tự.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Thành viên xóa mục nổi bật: mục được gỡ khỏi phần Featured.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Liên kết ngoài không truy cập được: hệ thống cảnh báo nhưng vẫn cho phép lưu.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Nội dung nổi bật hiển thị ở đầu hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không thêm mục nào.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Tối đa 10 mục nổi bật.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-PRO-12: Tài liệu tải lên (media) phải là PDF, ảnh hoặc video ngắn; không vượt quá 100MB.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-PRO-010</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.4.11. Thiết lập quyền hiển thị thông tin cá nhân

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-PRO-11</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Thiết lập quyền hiển thị thông tin cá nhân</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Kiểm soát mức độ thông tin được hiển thị cho các nhóm người xem khác nhau.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên vào cài đặt quyền riêng tư của hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị bảng cài đặt quyền từng mục thông tin.<br />
2. Thành viên chọn mức hiển thị cho từng trường: Công khai / Kết nối cấp 1 / Ẩn.<br />
3. Thành viên lưu cài đặt.<br />
4. Hệ thống áp dụng ngay lập tức.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>Không có</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Cài đặt quyền hiển thị được lưu và áp dụng.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Cài đặt không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Mỗi trường thông tin có 3 cấp độ: Tất cả mọi người / Kết nối / Chỉ mình tôi.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-PRO-13: Ảnh đại diện và tên không thể bị ẩn hoàn toàn đối với người dùng đã đăng nhập.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-PRO-011</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.4.12. Xem trước hồ sơ theo quyền hiển thị

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-PRO-12</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem trước hồ sơ theo quyền hiển thị</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép chủ hồ sơ xem hồ sơ của mình như người khác (Người lạ / Kết nối) nhìn thấy.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập và đang ở trang hồ sơ của chính mình.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn "Xem hồ sơ như: Người lạ / Kết nối".</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống tải lại hồ sơ với bộ lọc quyền của nhóm người xem được chọn.<br />
2. Hệ thống hiển thị preview với nhãn rõ "Đây là chế độ xem trước — người khác thấy hồ sơ của bạn như thế này".<br />
3. Thành viên xem xét và có thể điều hướng sang UC-PRO-11 để điều chỉnh quyền.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>Không có</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Hiển thị đúng chế độ xem trước theo nhóm được chọn.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không có thay đổi thực tế nào.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Chế độ xem trước chỉ áp dụng cho người dùng đã đăng nhập.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-PRO-14: Ở chế độ xem trước, nút chỉnh sửa bị vô hiệu hóa để tránh nhầm lẫn.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-PRO-012</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.4.13. Bật / tắt thông báo thay đổi hồ sơ

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-PRO-13</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Bật / tắt thông báo thay đổi hồ sơ</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Kiểm soát việc hệ thống có thông báo cho mạng lưới kết nối khi hồ sơ được cập nhật hay không.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên vào cài đặt thông báo hoặc bật/tắt toggle ngay trong form chỉnh sửa hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Thành viên chuyển trạng thái toggle "Thông báo thay đổi hồ sơ".<br />
2. Hệ thống lưu cấu hình.<br />
3. Khi bật: mọi cập nhật hồ sơ sẽ tạo thông báo (Activity) trên bảng tin của kết nối.<br />
4. Khi tắt: các thay đổi không tạo thông báo trên bảng tin.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>Không có</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Cấu hình thông báo được lưu.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Cấu hình không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Trạng thái toggle được lưu vào cơ sở dữ liệu người dùng.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-PRO-15: Mặc định thông báo thay đổi hồ sơ ở trạng thái BẬT khi tạo tài khoản mới.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-PRO-013</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.4.14. Quản lý CV duy nhất (tải lên, thay thế, xóa)

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-PRO-14</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Quản lý CV duy nhất (tải lên, thay thế, xóa)</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép thành viên lưu một tệp CV chính thức để dùng khi ứng tuyển.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên truy cập phần "Hồ sơ &gt; CV của tôi" và chọn hành động.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị CV đang lưu (nếu có) và các tùy chọn: Tải lên mới / Thay thế / Xóa.<br />
2. Thành viên chọn "Tải lên" và chọn tệp từ thiết bị.<br />
3. Hệ thống kiểm tra định dạng và dung lượng.<br />
4. Hệ thống lưu tệp CV.<br />
5. Hệ thống hiển thị xác nhận thành công.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Thành viên chọn "Thay thế": hệ thống xác nhận lại vì CV cũ sẽ bị ghi đè và không khôi phục được.<br />
A2 — Thành viên chọn "Xóa": hệ thống xác nhận trước khi xóa.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tệp sai định dạng hoặc vượt dung lượng: hệ thống từ chối và thông báo.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>CV mới được lưu và sẵn sàng sử dụng để ứng tuyển.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>CV giữ nguyên trạng thái cũ.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Chỉ lưu tối đa 1 CV chính. Định dạng PDF/DOCX, dung lượng tối đa 5MB.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-PRO-16: CV tải lên chỉ có chủ hồ sơ thấy; tuyển dụng viên chỉ nhận được khi ứng viên chủ động gửi kèm đơn.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-PRO-014</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.4.15. Thiết lập trạng thái sẵn sàng tìm việc

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-PRO-15</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Thiết lập trạng thái sẵn sàng tìm việc</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép thành viên phát tín hiệu cho nhà tuyển dụng biết họ đang tìm việc, cùng với các tiêu chí công việc mong muốn.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên bấm "Cập nhật trạng thái tìm việc" trên hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị form thiết lập: Loại vị trí mong muốn, Mức lương kỳ vọng, Địa điểm làm việc, Hình thức làm việc (onsite/remote), Ngày bắt đầu có thể.<br />
2. Thành viên điền thông tin và chọn chế độ hiển thị: Chỉ nhà tuyển dụng / Tất cả mọi người / Ẩn.<br />
3. Thành viên lưu.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Thành viên tắt trạng thái tìm việc: hệ thống gỡ nhãn "Đang tìm việc" khỏi hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>Không có</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Trạng thái sẵn sàng tìm việc được lưu và hiển thị theo cấu hình.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Trạng thái không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Thông tin lương kỳ vọng chỉ hiển thị nội bộ cho nhà tuyển dụng, không công khai.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-PRO-17: Khi chọn "Chỉ nhà tuyển dụng", kết nối thông thường không thấy nhãn "Đang tìm việc" nhưng các công ty đang dùng tính năng tuyển dụng có thể thấy.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-PRO-015</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

#### 3.3.5. Nhóm chức năng Tìm việc và tùy chọn công việc

##### 3.3.5.1. Tìm kiếm và lọc việc làm

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JOB01</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Tìm kiếm và lọc việc làm</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép ứng viên tìm kiếm các việc làm đang tuyển dụng theo từ khóa và nhiều tiêu chí lọc kết hợp.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Ứng viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Ứng viên nhập từ khóa vào ô tìm kiếm hoặc truy cập trang danh sách việc làm.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Ứng viên nhập từ khóa (chức danh, kỹ năng, tên doanh nghiệp hoặc lĩnh vực).<br />
2. Hệ thống trả về danh sách các tin tuyển dụng đang còn hiệu lực khớp với từ khóa.<br />
3. Ứng viên áp dụng bộ lọc (địa điểm, hình thức làm việc, loại hợp đồng, cấp bậc, mức lương, kinh nghiệm, thời gian đăng).<br />
4. Hệ thống cập nhật kết quả theo bộ lọc theo thời gian thực.<br />
5. Ứng viên có thể xóa từng bộ lọc hoặc đặt lại tất cả bộ lọc.<br />
6. Ứng viên chọn một tin để xem chi tiết (UC-JOB02).</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Ứng viên kết hợp nhiều bộ lọc cùng lúc: kết quả là giao của tất cả điều kiện lọc được chọn.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Không có kết quả phù hợp: hệ thống hiển thị thông báo gợi ý mở rộng bộ lọc hoặc thay đổi từ khóa.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Danh sách việc làm phù hợp được hiển thị và cập nhật theo bộ lọc.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị kết quả; gợi ý điều chỉnh tìm kiếm.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Chỉ hiển thị tin còn hiệu lực (chưa hết hạn, chưa đóng tuyển). Kết quả phân trang, tối đa 20 tin/trang.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JOB-01: Tin đã đóng hoặc hết hạn không được xuất hiện trong kết quả tìm kiếm mới.<br />
BR-JOB-02: Từ khóa tìm kiếm được gợi ý tự động dựa trên lịch sử tìm kiếm của ứng viên.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JOB-003</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.5.2. Xem chi tiết việc làm

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JOB02</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem chi tiết việc làm</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Hiển thị toàn bộ thông tin chi tiết của một tin tuyển dụng để ứng viên đánh giá.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Ứng viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Tin tuyển dụng tồn tại và đang ở trạng thái hiệu lực.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Ứng viên bấm vào một tin tuyển dụng từ danh sách kết quả (UC-JOB01), danh sách đã lưu (UC-JOB03) hoặc danh sách đề xuất (UC-JOB05).</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống tải và hiển thị toàn bộ thông tin tin tuyển dụng: Chức danh, Tên doanh nghiệp, Mô tả công việc, Yêu cầu ứng viên, Địa điểm, Hình thức làm việc, Mức lương (nếu có), Thời gian đăng, Hạn nộp hồ sơ.<br />
2. Hệ thống hiển thị nút 'Ứng tuyển', nút 'Lưu việc làm', và nhãn trạng thái tuyển dụng (đang tuyển / đóng / hết hạn).<br />
3. Hệ thống hiển thị thông tin doanh nghiệp liên quan và cấp bậc, kinh nghiệm liên quan.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Tin đã đóng hoặc hết hạn: nút 'Ứng tuyển' bị vô hiệu hóa; hiển thị nhãn trạng thái rõ ràng.<br />
A2 — Ứng viên chọn lưu/bỏ lưu: kích hoạt UC-JOB04.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tin bị xóa sau khi ứng viên đã mở liên kết: hệ thống hiển thị thông báo 'Tin tuyển dụng này không còn tồn tại'.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Toàn bộ thông tin tin tuyển dụng được hiển thị đúng và đủ.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị nội dung, thông báo lỗi phù hợp.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Hạn nộp hồ sơ và thời gian đăng phải được hiển thị ở định dạng thân thiện (vd: 'Còn 3 ngày').</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JOB-03: Tin đã đóng hoặc hết hạn vẫn hiển thị để tham khảo nhưng không cho phép ứng tuyển.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>&lt;&lt;extend&gt;&gt; UC-JOB04 (điểm mở rộng: khi ứng viên bấm nút 'Lưu' hoặc 'Bỏ lưu' tại bước 2; điều kiện: chọn lưu/bỏ lưu).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JOB-002, FR-JOB-010</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.5.3. Xem việc làm đã lưu

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JOB03</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem việc làm đã lưu</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Hiển thị danh sách các việc làm mà ứng viên đã đánh dấu lưu lại để theo dõi.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Ứng viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Ứng viên truy cập mục 'Việc làm đã lưu'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống truy vấn danh sách các tin tuyển dụng ứng viên đã lưu.<br />
2. Hệ thống hiển thị danh sách, phản ánh trạng thái hiện tại của từng tin (Đang tuyển / Đã đóng / Đã hết hạn).<br />
3. Ứng viên có thể bấm vào một tin để xem chi tiết (UC-JOB02).<br />
4. Ứng viên có thể bỏ lưu trực tiếp từ danh sách (kích hoạt UC-JOB04).</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Chưa có việc làm nào được lưu: hệ thống hiển thị trạng thái trống và gợi ý tìm kiếm.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Danh sách việc làm đã lưu được hiển thị với trạng thái cập nhật.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị danh sách.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Danh sách phản ánh trạng thái hiện tại của tin, không lưu snapshot cũ.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JOB-04: Tin đã đóng hoặc hết hạn trong danh sách lưu được đánh dấu rõ ràng để ứng viên biết cơ hội không còn.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JOB-004</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.5.4. Lưu / Bỏ lưu việc làm

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JOB04</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Lưu / Bỏ lưu việc làm</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép ứng viên đánh dấu hoặc bỏ đánh dấu việc làm để theo dõi sau.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Ứng viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập.<br />
PRE-02: Đang xem tin tuyển dụng (từ UC-JOB02) hoặc đang ở danh sách (UC-JOB01, UC-JOB03, UC-JOB05).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Ứng viên bấm nút biểu tượng lưu (bookmark) trên một tin tuyển dụng.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống tiếp nhận yêu cầu lưu/bỏ lưu.<br />
2. Nếu chưa lưu: hệ thống thêm tin vào danh sách lưu của ứng viên và chuyển biểu tượng sang trạng thái 'Đã lưu'.<br />
3. Nếu đã lưu: hệ thống xóa tin khỏi danh sách lưu và chuyển biểu tượng về trạng thái 'Chưa lưu'.<br />
4. Hệ thống hiển thị thông báo xác nhận ngắn (toast).</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Lỗi kết nối: hệ thống hiển thị thông báo lỗi và không thay đổi trạng thái lưu.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Trạng thái lưu được cập nhật và đồng bộ trên tất cả giao diện hiển thị tin.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Trạng thái lưu không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Một tin tuyển dụng không được xuất hiện trùng lặp trong danh sách đã lưu.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JOB-05: Thao tác lưu/bỏ lưu có hiệu lực ngay lập tức, không cần tải lại trang.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Extended by UC-JOB02, UC-JOB01, UC-JOB05.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JOB-004</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.5.5. Xem việc làm đề xuất

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JOB05</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem việc làm đề xuất</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Hiển thị danh sách việc làm được hệ thống gợi ý dựa trên hồ sơ, CV, kỹ năng và tùy chọn nghề nghiệp của ứng viên.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Ứng viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đã đăng nhập và có ít nhất một số thông tin hồ sơ (kỹ năng, kinh nghiệm, hoặc thiết lập tìm việc).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Ứng viên truy cập mục 'Việc làm phù hợp với bạn' hoặc hệ thống hiển thị tự động trên trang chủ.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống phân tích hồ sơ ứng viên (kỹ năng, kinh nghiệm, địa điểm, tùy chọn nghề nghiệp từ UC-PRO-15).<br />
2. Hệ thống truy vấn danh sách tin tuyển dụng còn hiệu lực phù hợp nhất.<br />
3. Hệ thống hiển thị danh sách đề xuất kèm lý do gợi ý cho từng tin (vd: 'Khớp kỹ năng Python', 'Gần địa điểm của bạn').<br />
4. Ứng viên có thể lưu (UC-JOB04) hoặc xem chi tiết (UC-JOB02) từng tin.<br />
5. Ứng viên có thể chọn 'Không phù hợp' để ẩn tin (kích hoạt UC-JOB06).</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Hồ sơ chưa đủ thông tin: hệ thống hiển thị gợi ý chung và nhắc nhở ứng viên bổ sung hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Không có đề xuất phù hợp: hệ thống hiển thị thông báo gợi ý cập nhật thêm kỹ năng hoặc thay đổi tùy chọn tìm việc.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Danh sách đề xuất được hiển thị và có thể tương tác.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị đề xuất.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Chỉ lấy tin còn tuyển. Danh sách đề xuất phản ánh trạng thái hiện tại, không lưu snapshot cũ.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JOB-06: Đề xuất dựa trên hồ sơ và CV hiện có; nhóm này không bổ sung thêm chức năng cấu hình tùy chọn nghề nghiệp riêng.<br />
BR-JOB-07: Tin đã bị ẩn (UC-JOB06) sẽ không xuất hiện lại trong đề xuất.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>&lt;&lt;extend&gt;&gt; UC-JOB06 (điểm mở rộng: khi ứng viên chọn 'Không phù hợp' trên một tin đề xuất; điều kiện: chọn không phù hợp).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JOB-007</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.5.6. Ẩn việc làm không phù hợp

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JOB06</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Ẩn việc làm không phù hợp</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép ứng viên loại bỏ một tin tuyển dụng khỏi danh sách đề xuất khi nó không phù hợp.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Ứng viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đang ở danh sách việc làm đề xuất (UC-JOB05).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Ứng viên chọn 'Không phù hợp' hoặc biểu tượng ẩn trên một tin đề xuất.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống ghi nhận yêu cầu ẩn tin này khỏi đề xuất của ứng viên.<br />
2. Hệ thống gọi UC-JOB07 để kiểm tra và cập nhật trạng thái tuyển dụng của tin.<br />
3. Hệ thống xóa tin khỏi danh sách đề xuất hiện tại (không cần tải lại trang).<br />
4. Hệ thống lưu phản hồi này để cải thiện các đề xuất sau.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Lỗi lưu phản hồi: tin vẫn được ẩn trong phiên hiện tại nhưng có thể xuất hiện lại sau khi tải lại trang.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Tin bị ẩn khỏi danh sách đề xuất của ứng viên.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Tin tiếp tục xuất hiện trong danh sách đề xuất.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Danh sách tin đã ẩn được lưu theo tài khoản ứng viên.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JOB-08: Phản hồi 'Không phù hợp' được sử dụng để tinh chỉnh thuật toán đề xuất cho ứng viên đó.<br />
BR-JOB-09: Ứng viên không thể hoàn tác thao tác ẩn tin từ giao diện người dùng thông thường.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Extended by UC-JOB05.<br />
&lt;&lt;include&gt;&gt; UC-JOB07 (tại bước 2: gọi UC-JOB07 để xác minh và hiển thị đúng trạng thái của tin).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JOB-007</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.5.7. Xác định và hiển thị trạng thái tuyển dụng

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JOB07</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xác định và hiển thị trạng thái tuyển dụng</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Đảm bảo trạng thái của tin tuyển dụng (Đang tuyển / Đã đóng / Đã hết hạn) luôn được xác định đúng và hiển thị nhất quán trên toàn hệ thống.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Hệ thống bên ngoài</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Có một tin tuyển dụng cần xác định trạng thái.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Được gọi tự động từ UC-JOB06 (bước 2), hoặc khi hệ thống render bất kỳ giao diện nào chứa tin tuyển dụng.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống tra cứu trạng thái của tin: ngày hết hạn, cờ 'Đóng tuyển' từ nhà tuyển dụng.<br />
2. Hệ thống xác định trạng thái: Đang tuyển / Đã hết hạn (quá ngày) / Đã đóng (nhà tuyển dụng đóng thủ công).<br />
3. Hệ thống gắn nhãn trạng thái vào tin và trả về cho use case gọi.<br />
4. Nếu trạng thái là Đóng hoặc Hết hạn, hệ thống vô hiệu hóa nút 'Ứng tuyển' và ngăn tiếp nhận hồ sơ mới.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Dữ liệu trạng thái không nhất quán (ngày hết hạn chưa qua nhưng cờ đóng được bật): hệ thống ưu tiên cờ đóng và hiển thị 'Đã đóng tuyển'.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Trạng thái tin được xác định và nhãn hiển thị đúng.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Tin được hiển thị với trạng thái mặc định là 'Không xác định'.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Trạng thái phải được kiểm tra theo thời gian thực, không dùng cache cũ quá 5 phút.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JOB-10: Tin ở trạng thái Đóng hoặc Hết hạn không được tiếp nhận thêm hồ sơ ứng tuyển mới.<br />
BR-JOB-11: Trạng thái được ưu tiên theo thứ tự: Đã đóng &gt; Đã hết hạn &gt; Đang tuyển.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Included by UC-JOB06.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JOB-010</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

#### 3.3.6. Nhóm chức năng Đăng tuyển, Ứng tuyển và Xử lý ứng viên

##### 3.3.6.1. Nộp hồ sơ ứng tuyển

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JA03</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Nộp hồ sơ ứng tuyển</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép ứng viên hoàn tất và nộp hồ sơ ứng tuyển vào một tin tuyển dụng đang mở.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Ứng viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Ứng viên đã đăng nhập.<br />
PRE-02: Tin tuyển dụng đang ở trạng thái 'Đang tuyển' (chưa đóng, chưa hết hạn).<br />
PRE-03: Ứng viên chưa nộp hồ sơ cho tin này trước đó.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Ứng viên bấm nút 'Ứng tuyển ngay' trên trang chi tiết việc làm (UC-JOB02).</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống mở form ứng tuyển.<br />
2. &lt;&lt;include&gt;&gt; UC-JA04 (Cung cấp CV ứng tuyển).<br />
3. Nếu tin có câu hỏi sàng lọc, &lt;&lt;extend&gt;&gt; UC-JA06 (Trả lời câu hỏi sàng lọc).<br />
4. &lt;&lt;include&gt;&gt; UC-JA05 (Kiểm tra dữ liệu ứng tuyển).<br />
5. Nếu kiểm tra thành công, ứng viên xem lại hồ sơ và bấm 'Nộp hồ sơ'.<br />
6. Hệ thống tạo mã hồ sơ ứng tuyển duy nhất, ghi nhận thời điểm nộp và thông báo cho ứng viên.<br />
7. Hệ thống gửi xác nhận đến ứng viên.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Ứng viên hủy trước khi nộp: hệ thống hủy phiên ứng tuyển, không lưu bất kỳ dữ liệu nào.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tin tuyển dụng đã đóng trong khi ứng viên đang điền form: hệ thống thông báo và từ chối tiếp nhận hồ sơ.<br />
E2 — Kiểm tra dữ liệu (UC-JA05) phát hiện lỗi: ứng viên phải sửa trước khi được phép nộp.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Hồ sơ ứng tuyển được lưu với mã duy nhất; ứng viên và nhà tuyển dụng đều nhận thông báo.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không có hồ sơ nào được tạo.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Mỗi ứng viên chỉ được nộp 1 hồ sơ cho mỗi tin tuyển dụng. Mã hồ sơ là định danh duy nhất trong hệ thống.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JA-01: Không cho phép nộp trùng hồ sơ cho cùng một tin tuyển dụng.<br />
BR-JA-02: Mã hồ sơ duy nhất không đồng nghĩa với việc cho phép nộp nhiều lần.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>&lt;&lt;include&gt;&gt; UC-JA04 (tại bước 2).<br />
&lt;&lt;include&gt;&gt; UC-JA05 (tại bước 4).<br />
&lt;&lt;extend&gt;&gt; UC-JA06 (điểm mở rộng tại bước 3; điều kiện: tin có câu hỏi sàng lọc).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JA-012</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.6.2. Cung cấp CV ứng tuyển

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JA04</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Cung cấp CV ứng tuyển</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép ứng viên xác định CV được đính kèm vào hồ sơ ứng tuyển.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Ứng viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đang trong luồng nộp hồ sơ (UC-JA03).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Được gọi tự động từ UC-JA03 tại bước 2.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị tùy chọn: Dùng CV đang lưu trong hồ sơ (UC-PRO-14) hoặc Tải lên tệp CV mới.<br />
2. Ứng viên chọn một trong hai tùy chọn.<br />
3. Nếu tải lên mới: ứng viên chọn tệp từ thiết bị, hệ thống kiểm tra định dạng và dung lượng.<br />
4. Hệ thống gắn CV đã chọn vào hồ sơ ứng tuyển đang xử lý.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tệp CV tải lên sai định dạng hoặc vượt dung lượng: hệ thống từ chối và yêu cầu chọn lại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>CV được gắn vào phiên ứng tuyển, sẵn sàng cho bước tiếp theo.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Phiên ứng tuyển chờ ứng viên cung cấp CV hợp lệ.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Mỗi hồ sơ ứng tuyển chỉ đính kèm được 1 CV. Định dạng PDF/DOCX, tối đa 5MB.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JA-03: CV tải lên tạm thời không thay thế CV lưu trong hồ sơ nghề nghiệp chính (UC-PRO-14).</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Included by UC-JA03.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JA-007</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.6.3. Kiểm tra dữ liệu ứng tuyển

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JA05</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Kiểm tra dữ liệu ứng tuyển</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Xác minh tính hợp lệ và đầy đủ của toàn bộ dữ liệu hồ sơ trước khi cho phép nộp.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Hệ thống bên ngoài</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đang trong luồng nộp hồ sơ (UC-JA03), sau khi ứng viên đã hoàn tất cung cấp CV và trả lời câu hỏi.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Được gọi tự động từ UC-JA03 tại bước 4.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống kiểm tra CV đã được cung cấp.<br />
2. Hệ thống kiểm tra tất cả câu hỏi sàng lọc bắt buộc đã được trả lời hợp lệ.<br />
3. Hệ thống kiểm tra định dạng dữ liệu của các trường bổ sung (nếu có).<br />
4. Nếu tất cả hợp lệ: trả kết quả 'Thành công' cho UC-JA03.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Phát hiện lỗi: hệ thống trả về danh sách lỗi cụ thể, chặn nộp và hiển thị thông báo yêu cầu sửa.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Dữ liệu được xác nhận hợp lệ; UC-JA03 tiếp tục sang bước nộp.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>UC-JA03 bị chặn; ứng viên phải sửa lỗi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Câu hỏi sàng lọc đánh dấu bắt buộc phải có câu trả lời hợp lệ trước khi nộp.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JA-04: Câu hỏi tùy chọn (không bắt buộc) có thể bỏ qua.<br />
BR-JA-05: Câu hỏi bắt buộc với dạng số phải là số hợp lệ (không âm).</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Included by UC-JA03.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JA-009</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.6.4. Trả lời câu hỏi sàng lọc

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JA06</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Trả lời câu hỏi sàng lọc</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép ứng viên trả lời bộ câu hỏi sàng lọc mà nhà tuyển dụng thiết lập cho tin tuyển dụng.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Ứng viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đang trong luồng nộp hồ sơ (UC-JA03) và tin tuyển dụng có cấu hình câu hỏi sàng lọc.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Được kích hoạt tự động từ UC-JA03 tại bước 3 khi tin tuyển dụng có câu hỏi sàng lọc.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị danh sách câu hỏi sàng lọc của tin (được cấu hình tại UC-JA01).<br />
2. Hệ thống phân biệt rõ ràng câu hỏi bắt buộc (có dấu *) và câu hỏi tùy chọn.<br />
3. Ứng viên trả lời các câu hỏi theo đúng loại dữ liệu yêu cầu (Có/Không, số, văn bản tự do).<br />
4. Ứng viên hoàn tất và hệ thống ghi nhận câu trả lời vào hồ sơ ứng tuyển.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Câu hỏi tùy chọn: ứng viên có thể bỏ qua mà không ảnh hưởng đến việc nộp hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Câu hỏi bắt buộc bị để trống hoặc sai định dạng: UC-JA05 sẽ phát hiện và báo lỗi ở bước kiểm tra.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Câu trả lời được lưu trong hồ sơ ứng tuyển.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Câu trả lời không được lưu; phiên ứng tuyển chờ tiếp.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Câu trả lời được lưu gắn với hồ sơ ứng tuyển, hiển thị cho nhà tuyển dụng khi xem hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JA-06: Câu hỏi bắt buộc phải được trả lời hợp lệ trước khi UC-JA05 cho phép tiếp tục.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Extended by UC-JA03 (điều kiện: tin có câu hỏi sàng lọc).</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JA-008</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.6.5. Cấu hình câu hỏi sàng lọc

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JA01</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Cấu hình câu hỏi sàng lọc</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép quản trị trang doanh nghiệp thiết lập bộ câu hỏi sàng lọc cho từng tin tuyển dụng.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Có quyền quản trị trang và đang chỉnh sửa một tin tuyển dụng đã lưu nháp hoặc đang chạy.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Quản trị viên chọn mục 'Câu hỏi sàng lọc' trong form đăng tin.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị danh sách câu hỏi hiện có (nếu có) và nút 'Thêm câu hỏi'.<br />
2. Quản trị viên thêm câu hỏi: nhập nội dung câu hỏi, chọn loại câu trả lời (Có/Không, số, văn bản tự do), đánh dấu bắt buộc hay không.<br />
3. Quản trị viên có thể thêm nhiều câu hỏi, chỉnh sửa hoặc xóa câu hỏi đã có.<br />
4. Quản trị viên lưu cấu hình.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Quản trị viên chọn câu hỏi từ thư viện mẫu: hệ thống gợi ý các câu hỏi phổ biến theo ngành nghề.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Nội dung câu hỏi để trống: hệ thống không cho lưu và hiển thị thông báo lỗi.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Bộ câu hỏi sàng lọc được lưu và sẽ hiển thị với ứng viên khi nộp hồ sơ (UC-JA06).</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Cấu hình câu hỏi giữ nguyên trạng thái cũ.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Tối đa 10 câu hỏi mỗi tin tuyển dụng.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JA-07: Câu hỏi đánh dấu 'Bắt buộc' sẽ chặn ứng viên nộp hồ sơ nếu chưa trả lời hợp lệ.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JA-003</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.6.6. Quản lý trạng thái tin tuyển dụng

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JA02</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Quản lý trạng thái tin tuyển dụng</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép quản trị trang doanh nghiệp gửi duyệt, xuất bản, sửa, tạm dừng, đóng và đăng lại tin tuyển dụng.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Có quyền quản trị tuyển dụng trên trang doanh nghiệp.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Quản trị viên truy cập danh sách tin tuyển dụng và chọn thao tác trên một tin.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị danh sách tin tuyển dụng với trạng thái hiện tại của từng tin.<br />
2. Quản trị viên chọn thao tác phù hợp với trạng thái tin: Gửi duyệt / Xuất bản / Sửa / Tạm dừng / Đóng / Đăng lại.<br />
3. Hệ thống kiểm tra xem thao tác có được phép với trạng thái hiện tại không.<br />
4. Nếu hợp lệ, hệ thống cập nhật trạng thái và ghi nhận lịch sử thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Đăng lại tin đã đóng: hệ thống tạo bản sao của tin cũ ở trạng thái nháp để quản trị viên xem lại trước khi xuất bản.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Tin đã hết hạn hoặc đang bị tạm dừng: các thao tác không tương thích bị vô hiệu hóa trong UI.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Trạng thái tin được cập nhật và phản ánh ngay trên giao diện ứng viên.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Trạng thái tin không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Lịch sử thay đổi trạng thái được lưu để kiểm tra sau.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JA-08: Tin ở trạng thái Tạm dừng, Đóng hoặc Hết hạn không tiếp nhận hồ sơ mới.<br />
BR-JA-09: Các chuyển trạng thái hợp lệ: Nháp → Gửi duyệt → Đang tuyển → Tạm dừng/Đóng.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JA-004</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.6.7. Xem và lọc danh sách hồ sơ ứng tuyển

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JA07</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem và lọc danh sách hồ sơ ứng tuyển</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép quản trị trang doanh nghiệp xem tổng quan và lọc danh sách hồ sơ ứng tuyển theo từng tin tuyển dụng.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Có quyền quản trị tuyển dụng. Đang xem quản lý một tin tuyển dụng cụ thể.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Quản trị viên chọn 'Xem hồ sơ ứng tuyển' của một tin.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị danh sách hồ sơ ứng tuyển thuộc tin đó.<br />
2. Quản trị viên áp dụng bộ lọc: Thời điểm nộp, Kỹ năng, Câu trả lời sàng lọc, Giai đoạn xử lý.<br />
3. Hệ thống cập nhật danh sách theo bộ lọc.<br />
4. Quản trị viên chọn một hồ sơ để xem chi tiết (UC-JA08).</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Chưa có hồ sơ nào nộp: hệ thống hiển thị trạng thái trống.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Danh sách hồ sơ được hiển thị và lọc theo tiêu chí.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị danh sách.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Chỉ hiển thị hồ sơ thuộc phạm vi trang doanh nghiệp được cấp quyền.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JA-10: Quản trị viên chỉ xem được hồ sơ của trang mình quản lý, không xem chéo trang khác.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JA-016</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.6.8. Xem chi tiết hồ sơ ứng tuyển

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JA08</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem chi tiết hồ sơ ứng tuyển</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép quản trị trang doanh nghiệp xem toàn bộ thông tin một hồ sơ ứng tuyển cụ thể.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Có quyền quản trị và đang ở danh sách hồ sơ (UC-JA07).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Quản trị viên bấm vào tên ứng viên hoặc nút 'Xem hồ sơ'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị: CV đã nộp, câu trả lời sàng lọc, thông tin cá nhân cơ bản, thời điểm nộp, giai đoạn xử lý hiện tại.<br />
2. Quản trị viên có thể cập nhật giai đoạn xử lý (UC-JA09), phân công người phụ trách (UC-JA10) hoặc liên hệ ứng viên (UC-JA11).</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Hồ sơ bị xóa hoặc ứng viên rút đơn: hệ thống hiển thị thông báo 'Hồ sơ không còn khả dụng'.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Toàn bộ thông tin hồ sơ được hiển thị.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị hồ sơ.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Ghi nhận lượt xem hồ sơ (ai xem, khi nào) để phục vụ kiểm tra sau.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JA-11: Quản trị viên không thể chỉnh sửa nội dung CV hay câu trả lời của ứng viên.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JA-017</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.6.9. Cập nhật giai đoạn xử lý và ghi chú nội bộ

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JA09</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Cập nhật giai đoạn xử lý và ghi chú nội bộ</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép quản trị trang doanh nghiệp chuyển hồ sơ qua các giai đoạn tuyển dụng và ghi chú nội bộ.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đang ở màn hình chi tiết hồ sơ (UC-JA08).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Quản trị viên chọn giai đoạn mới hoặc nhấn 'Thêm ghi chú'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị dropdown giai đoạn xử lý: Mới / Đang xem xét / Phỏng vấn / Chờ quyết định / Đề nghị / Từ chối / Đã tuyển.<br />
2. Quản trị viên chọn giai đoạn mới.<br />
3. Hệ thống cập nhật giai đoạn và ghi nhận thời gian thay đổi.<br />
4. Quản trị viên có thể thêm ghi chú nội bộ (không hiển thị với ứng viên).<br />
5. Hệ thống lưu ghi chú kèm tên người tạo và thời gian.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>Không có</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Giai đoạn xử lý và ghi chú được lưu vào lịch sử hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Giai đoạn và ghi chú không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Ghi chú có độ dài tối đa 2.000 ký tự. Lịch sử chuyển giai đoạn được lưu đầy đủ.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JA-12: Ghi chú nội bộ chỉ hiển thị cho các quản trị viên của cùng trang, không bao giờ hiển thị với ứng viên.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JA-017</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.6.10. Phân công người phụ trách

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JA10</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Phân công người phụ trách</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Gán một quản trị viên khác trong cùng trang doanh nghiệp chịu trách nhiệm theo dõi một hồ sơ ứng tuyển.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đang ở màn hình chi tiết hồ sơ (UC-JA08).<br />
PRE-02: Có ít nhất 2 quản trị viên trên trang.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Quản trị viên bấm 'Phân công người phụ trách'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị danh sách quản trị viên của trang.<br />
2. Quản trị viên chọn người được phân công.<br />
3. Hệ thống lưu phân công và gửi thông báo cho người được chọn.<br />
4. Tên người phụ trách được hiển thị trên hồ sơ.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1 — Hủy phân công (gỡ người phụ trách): hồ sơ trở về trạng thái 'Chưa phân công'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Người được phân công không còn quyền quản trị trang: hệ thống báo lỗi và yêu cầu chọn lại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Người phụ trách được ghi nhận và nhận thông báo.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Hồ sơ không có người phụ trách.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Mỗi hồ sơ chỉ có 1 người phụ trách tại một thời điểm.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JA-13: Phân công không ảnh hưởng đến quyền xem hồ sơ của các quản trị viên khác.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JA-017</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.6.11. Liên hệ ứng viên

<table>
<colgroup>
<col style="width: 38%" />
<col style="width: 61%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-JA11</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Liên hệ ứng viên</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép quản trị trang doanh nghiệp gửi tin nhắn trực tiếp đến ứng viên thông qua hệ thống nhắn tin.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Ứng viên</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Đang ở màn hình chi tiết hồ sơ (UC-JA08).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Quản trị viên bấm 'Liên hệ ứng viên'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống mở giao diện soạn tin nhắn (sử dụng chức năng tin nhắn hiện có của hệ thống).<br />
2. Trường 'Người nhận' được điền sẵn là ứng viên của hồ sơ đang xem.<br />
3. Quản trị viên soạn nội dung và gửi tin nhắn.<br />
4. Hệ thống ghi lại việc đã liên hệ trong lịch sử hồ sơ.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1 — Ứng viên đã chặn tin nhắn từ trang doanh nghiệp này: hệ thống thông báo không thể gửi.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Tin nhắn được gửi và lịch sử liên hệ được ghi lại trong hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Tin nhắn không được gửi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Ứng viên sử dụng chức năng tin nhắn hiện có (In-App Messaging) để phản hồi.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-JA-14: Tin nhắn liên hệ được đánh dấu là 'Liên hệ tuyển dụng' để ứng viên dễ nhận biết.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-JA-017</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

#### 

#### 3.3.7. Nhắn tin và quản lý hội thoại

##### 3.3.7.1. Bắt đầu hội thoại

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-MSG-01</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Bắt đầu hội thoại</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Khởi tạo cuộc trò chuyện trực tiếp với thành viên khác theo quy tắc nhắn tin.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Thành viên đích tồn tại và không bị xóa tài khoản.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn nhắn tin với một thành viên khác.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống gọi UC-MSG-08 để xác định quyền nhắn tin.</p>
<p>2. Nếu được phép nhắn trực tiếp: hệ thống mở hoặc khôi phục hội thoại hiện có.</p>
<p>3. Hệ thống hiển thị hội thoại sẵn sàng nhập tin.</p>
<p>4. Thành viên soạn và gửi tin đầu tiên qua UC-MSG-02.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th><p>A1 tại bước 1: Cần yêu cầu nhắn tin — «extend» UC-MSG-07.</p>
<p>A2: Hội thoại đã tồn tại — mở lại hội thoại cũ.</p></th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th><p>E1: Không được phép nhắn và không thể gửi yêu cầu: thông báo lý do, không tạo hội thoại.</p>
<p>E2: Lỗi tải hội thoại: giữ trạng thái trước đó.</p></th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Hội thoại được mở, sẵn sàng nhập tin.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Hội thoại không được tạo; không có tin nào được gửi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Định danh hai thành viên, trạng thái hội thoại hiện có.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-MSG-01: Không tạo hội thoại trùng giữa hai thành viên; hệ thống tái sử dụng hội thoại đã có.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th><p>UC-MSG-01 «include» UC-MSG-08 tại bước 1.</p>
<p>UC-MSG-01 «extend» UC-MSG-07 tại EP-MSG-01 khi cần yêu cầu.</p></th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-MSG-001, FR-MSG-012</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.7.2. Gửi tin nhắn

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-MSG-02</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Gửi tin nhắn</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Truyền nội dung văn bản, liên kết hoặc tệp đính kèm trong một hội thoại.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Hội thoại đang mở; thành viên có quyền gửi tin trong hội thoại đó.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên soạn nội dung và nhấn gửi.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống gọi UC-MSG-08 để kiểm tra quyền gửi trong hội thoại.</p>
<p>2. Thành viên nhập văn bản và đính kèm tệp hoặc liên kết nếu có.</p>
<p>3. Hệ thống kiểm tra định dạng và dung lượng tệp.</p>
<p>4. Hệ thống gửi tin và cập nhật trạng thái gửi.</p>
<p>5. UC-MSG-11 cập nhật trạng thái hiển thị cho người gửi.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th><p>A1: Tệp quá lớn — thông báo giới hạn, không gửi tệp nhưng vẫn cho phép gửi văn bản.</p>
<p>A2: Soạn nhưng không gửi — nội dung bị hủy khi đóng hội thoại.</p></th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th><p>E1: Hội thoại bị khóa/đóng — từ chối và thông báo.</p>
<p>E2: Lỗi mạng — hiển thị trạng thái gửi thất bại, cho phép gửi lại.</p></th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Tin được gửi và xuất hiện trong hội thoại với trạng thái đã gửi.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Tin không được ghi nhận; trạng thái gửi thất bại hiển thị.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Nội dung tin, tệp đính kèm, định dạng và dung lượng được hỗ trợ.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-MSG-02: Mỗi tin có định danh duy nhất. Tệp đính kèm phải đúng định dạng và giới hạn dung lượng được cấu hình.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th><p>UC-MSG-02 «include» UC-MSG-08 tại bước 1.</p>
<p>UC-MSG-02 «include» UC-MSG-11 tại bước 5.</p></th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-MSG-002, FR-MSG-003, FR-MSG-012</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.7.3. Xem hội thoại và lịch sử tin nhắn

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-MSG-03</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem hội thoại và lịch sử tin nhắn</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Đọc các tin hiện tại và tải tin cũ trong hội thoại được cấp quyền.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Thành viên có quyền truy cập hội thoại được chọn.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên mở hội thoại trong hộp thư.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống xác nhận thành viên là người có quyền xem hội thoại.</p>
<p>2. Hệ thống tải một phần lịch sử gần nhất và hiển thị theo thứ tự thời gian.</p>
<p>3. Hệ thống gọi UC-MSG-11 để hiển thị trạng thái tin và dấu chỉnh sửa hoặc thu hồi.</p>
<p>4. Khi thành viên cuộn lên, hệ thống tải phần lịch sử trước đó và ghép đúng thứ tự.</p>
<p>5. Hệ thống cập nhật vị trí đã đọc theo hành vi xem.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th><p>A1 tại bước 2: Hội thoại chưa có tin — hiển thị trạng thái trống.</p>
<p>A2 tại bước 4: Đã hết lịch sử — dừng tải và thông báo.</p></th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th><p>E1: Không có quyền xem — không trả nội dung hay tệp.</p>
<p>E2: Tải lịch sử thất bại — giữ phần đã tải và cho phép thử lại.</p></th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Lịch sử được hiển thị đúng thứ tự, không lặp tin.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không tiết lộ nội dung ngoài quyền; tin đã lưu không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Định danh hội thoại, mốc phân trang, thời điểm tin và vị trí đã đọc.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-MSG-03: Ngăn gửi tin mới không xóa quyền xem lịch sử cũ; áp dụng chính sách truy cập riêng.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>UC-MSG-03 «include» UC-MSG-11 tại bước 3.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-MSG-005, FR-MSG-003</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.7.4. Tìm kiếm hội thoại / tin nhắn

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-MSG-04</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Tìm kiếm hội thoại / tin nhắn</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Tìm nhanh hội thoại hoặc nội dung tin nhắn thuộc phạm vi của thành viên.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Thành viên đang sử dụng hộp thư hoặc màn hình hội thoại.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên nhập từ khóa tìm kiếm.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Thành viên chọn tìm trong hộp thư hoặc hội thoại hiện tại và nhập từ khóa.</p>
<p>2. Hệ thống giới hạn tìm kiếm trong các hội thoại và tin được phép truy cập.</p>
<p>3. Hệ thống trả kết quả gồm hội thoại và đoạn nội dung phù hợp.</p>
<p>4. Thành viên chọn kết quả; hệ thống kiểm tra lại quyền và mở đúng vị trí tin.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th><p>A1: Không có kết quả — hiển thị trạng thái rỗng gợi ý đổi từ khóa.</p>
<p>A2: Xóa từ khóa để trở lại danh sách ban đầu.</p></th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th><p>E1: Tin đã thu hồi hoặc mất quyền xem — không mở nội dung cũ.</p>
<p>E2: Tìm kiếm lỗi — thông báo và giữ từ khóa.</p></th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Kết quả phù hợp được hiển thị hoặc thành viên được đưa tới hội thoại đã chọn.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không thay đổi tin nhắn hoặc trạng thái hội thoại.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Từ khóa và phạm vi tìm kiếm; không trả đoạn trích của hội thoại ngoài quyền.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-MSG-04: Kết quả tìm kiếm áp dụng cùng quyền truy cập với màn hình hội thoại.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-MSG-006</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.7.5. Đánh dấu đã đọc / chưa đọc và bật / tắt thông báo

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-MSG-05</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Đánh dấu đã đọc / chưa đọc và bật / tắt thông báo</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Quản lý dấu nhắc đọc và thông báo của một hội thoại.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Hội thoại thuộc hộp thư của thành viên.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên mở menu hội thoại và chọn thao tác quản lý.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống hiển thị trạng thái đọc và tùy chọn thông báo hiện tại.</p>
<p>2. Thành viên chọn đánh dấu đã đọc, chưa đọc, tắt hoặc bật thông báo.</p>
<p>3. Hệ thống lưu lựa chọn cho tài khoản đang thao tác.</p>
<p>4. Hệ thống cập nhật dấu chưa đọc, bộ đếm và biểu tượng tắt thông báo.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th><p>A1: Chọn trạng thái đang áp dụng — giữ nguyên.</p>
<p>A2: Bật lại thông báo — áp dụng cho sự kiện mới.</p></th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th><p>E1: Hội thoại không còn truy cập — từ chối cập nhật.</p>
<p>E2: Lưu thất bại — khôi phục trạng thái hiển thị gần nhất đã lưu.</p></th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Tùy chọn đọc và thông báo được cập nhật.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Tùy chọn đã lưu trước đó được giữ nguyên.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Trạng thái đọc và tắt thông báo lưu theo cặp tài khoản – hội thoại.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-MSG-05: Đánh dấu chưa đọc là dấu nhắc cá nhân, không thu hồi xác nhận đã đọc đã gửi. Tắt thông báo không ngăn nhận tin.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-MSG-007</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.7.6. Lưu trữ / Khôi phục hội thoại

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-MSG-06</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Lưu trữ / Khôi phục hội thoại</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Chuyển hội thoại vào hoặc ra khỏi mục lưu trữ để sắp xếp hộp thư.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Thành viên có quyền xem hội thoại.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn Lưu trữ hoặc Khôi phục trên hội thoại.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống đọc trạng thái lưu trữ của hội thoại đối với thành viên.</p>
<p>2. Thành viên chọn lưu trữ hoặc khôi phục từ mục lưu trữ.</p>
<p>3. Hệ thống cập nhật trạng thái lưu trữ riêng của thành viên.</p>
<p>4. Hệ thống chuyển hội thoại sang danh sách tương ứng và giữ toàn bộ lịch sử.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th><p>A1: Hủy thao tác — giữ nguyên vị trí.</p>
<p>A2: Hội thoại đã ở trạng thái đích — phản ánh trạng thái hiện có.</p></th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th><p>E1: Không đủ quyền — từ chối.</p>
<p>E2: Không lưu được — hội thoại ở vị trí trước đó.</p></th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Hội thoại xuất hiện đúng trong danh sách chính hoặc lưu trữ.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không xóa hay sửa nội dung tin; trạng thái của người khác không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Cờ lưu trữ thuộc hộp thư cá nhân, không phải toàn bộ cuộc trò chuyện.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-MSG-06: Lưu trữ không tương đương xóa, chặn hoặc thu hồi tin nhắn.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-MSG-008</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.7.7. Gửi yêu cầu nhắn tin

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-MSG-07</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Gửi yêu cầu nhắn tin</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Đề nghị mở liên lạc khi chưa được phép nhắn tin trực tiếp.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Thành viên nhận yêu cầu</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: UC-MSG-08 trả kết quả cần yêu cầu; hai tài khoản được phép gửi yêu cầu.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Điểm mở rộng EP-MSG-01 của UC-MSG-01 được kích hoạt.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống thông báo cần người nhận chấp nhận yêu cầu.</p>
<p>2. Thành viên nhập nội dung giới thiệu nếu có và chọn gửi yêu cầu.</p>
<p>3. Hệ thống kiểm tra lại điều kiện và trạng thái yêu cầu giữa hai tài khoản.</p>
<p>4. Hệ thống tạo yêu cầu chờ xử lý trong hộp của người nhận.</p>
<p>5. Hệ thống hiển thị trạng thái chờ cho người gửi.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th><p>A1: Đã có yêu cầu đang chờ — hiển thị yêu cầu hiện có.</p>
<p>A2: Hủy — trở về hồ sơ/hộp thư mà không gửi yêu cầu.</p></th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th><p>E1: Quan hệ chặn hoặc không đủ điều kiện — từ chối yêu cầu.</p>
<p>E2: Gửi thất bại — không thông báo thành công.</p></th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Yêu cầu được ghi nhận để người nhận xử lý bằng UC-MSG-09.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không mở quyền nhắn trực tiếp khi yêu cầu chưa được chấp nhận.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Người gửi, người nhận, thời điểm, trạng thái yêu cầu và nội dung giới thiệu.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-MSG-07: Bị chặn không được dùng yêu cầu để vượt qua hạn chế.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>UC-MSG-07 «extend» UC-MSG-01 tại EP-MSG-01.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-MSG-011</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.7.8. Kiểm tra điều kiện nhắn tin

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-MSG-08</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Kiểm tra điều kiện nhắn tin</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Xác định được nhắn trực tiếp, cần yêu cầu hay bị từ chối.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: UC-MSG-01 hoặc UC-MSG-02 cung cấp người gửi và người nhận.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Được gọi bởi UC-MSG-01 hoặc UC-MSG-02.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống kiểm tra quan hệ chặn giữa hai tài khoản.</p>
<p>2. Hệ thống xác định phạm vi liên lạc (kết nối, theo dõi, không có quan hệ).</p>
<p>3. Hệ thống kiểm tra cài đặt nhận tin của người nhận.</p>
<p>4. Hệ thống trả kết quả: Cho phép trực tiếp / Cần yêu cầu / Từ chối.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có — đây là use-case kỹ thuật không có luồng thay thế người dùng.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Thông tin tài khoản không đầy đủ — trả kết quả mặc định an toàn nhất (từ chối).</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Kết quả kiểm tra điều kiện được trả về cho use-case gọi.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Use-case gọi xử lý theo kết quả nhận được.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Mối quan hệ giữa hai tài khoản, cài đặt quyền riêng tư của người nhận.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-MSG-08: Kiểm tra điều kiện phải thực hiện lại mỗi khi bắt đầu hội thoại hoặc gửi tin, không được cache lâu dài.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Included by UC-MSG-01, UC-MSG-02.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-MSG-012</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.7.9. Chấp nhận / Từ chối yêu cầu nhắn tin

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-MSG-09</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Chấp nhận / Từ chối yêu cầu nhắn tin</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Xử lý yêu cầu nhắn tin nhận được từ người ngoài phạm vi liên lạc thông thường.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Thành viên gửi yêu cầu</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Có yêu cầu nhắn tin chờ xử lý (do UC-MSG-07 tạo).</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên mở mục yêu cầu nhắn tin và chọn thao tác.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống hiển thị danh sách yêu cầu đang chờ.</p>
<p>2. Thành viên xem nội dung giới thiệu của người gửi.</p>
<p>3. Thành viên chọn Chấp nhận hoặc Từ chối.</p>
<p>4. Nếu chấp nhận: hệ thống mở hội thoại và cấp quyền nhắn tin bình thường.</p>
<p>Nếu từ chối: yêu cầu bị đóng, người gửi không được thông báo nội dung từ chối.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Không có yêu cầu nào đang chờ — hiển thị trạng thái rỗng.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi cập nhật — giữ nguyên trạng thái yêu cầu.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Yêu cầu được xử lý; hội thoại mở (nếu chấp nhận) hoặc yêu cầu bị đóng.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Yêu cầu vẫn ở trạng thái chờ nếu xảy ra lỗi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Trạng thái yêu cầu và quyết định của người nhận.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-MSG-09: Từ chối không tiết lộ nội dung lý do cho người gửi.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-MSG-011</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.7.10. Sửa / Thu hồi tin nhắn của mình

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-MSG-10</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Sửa / Thu hồi tin nhắn của mình</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Hiệu chỉnh hoặc thu hồi tin nhắn đã gửi theo điều kiện cấu hình.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Tin nhắn thuộc hội thoại mà thành viên có quyền.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn tin nhắn của mình và chọn Sửa hoặc Thu hồi.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống xác nhận thành viên là tác giả của tin.</p>
<p>2. Nếu Sửa: thành viên chỉnh sửa nội dung và xác nhận; hệ thống lưu phiên bản mới và gắn nhãn chỉnh sửa.</p>
<p>Nếu Thu hồi: hệ thống thay nội dung bằng thông báo đã thu hồi.</p>
<p>3. UC-MSG-11 cập nhật trạng thái hiển thị cho tất cả thành viên trong hội thoại.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Hủy thao tác sửa — tin giữ nguyên nội dung gốc.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th><p>E1: Quá thời hạn cho phép sửa/thu hồi theo cấu hình — thao tác bị chặn.</p>
<p>E2: Lỗi lưu — tin giữ nguyên.</p></th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Tin được cập nhật hoặc thay bằng thông báo thu hồi.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Tin giữ nguyên trạng thái trước thao tác.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Thời hạn cho phép sửa/thu hồi và định danh tin.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-MSG-10: Thu hồi xóa nội dung nhưng giữ thông báo để người nhận biết tin đã bị thu hồi.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>UC-MSG-10 «include» UC-MSG-11 tại bước 3.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-MSG-010</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.7.11. Hiển thị trạng thái tin nhắn

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-MSG-11</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Hiển thị trạng thái tin nhắn</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cung cấp thông tin trạng thái gửi, nhận và đọc cũng như dấu chỉnh sửa/thu hồi của từng tin.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Tin nhắn đang được hiển thị trong giao diện hội thoại.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Được gọi tự động khi UC-MSG-02, UC-MSG-03 hoặc UC-MSG-10 hoàn tất.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống đọc trạng thái gửi, nhận, đọc của tin theo cấu hình xác nhận đọc.</p>
<p>2. Hệ thống hiển thị dấu hiệu tương ứng (đã gửi, đã nhận, đã đọc).</p>
<p>3. Hệ thống kiểm tra cờ chỉnh sửa và thu hồi và cập nhật hiển thị phù hợp.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Xác nhận đọc bị tắt — chỉ hiển thị đã gửi/nhận, không hiển thị đã đọc.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Không lấy được trạng thái — giữ trạng thái hiển thị gần nhất.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Trạng thái tin và dấu chỉnh sửa/thu hồi được hiển thị.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Trạng thái hiển thị trước đó được giữ nguyên.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Trạng thái gửi/nhận/đọc, cờ chỉnh sửa và thu hồi của từng tin.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-MSG-11: Không hiển thị chi tiết đã đọc lúc nào cho người gửi khi người nhận tắt xác nhận đọc.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Included by UC-MSG-02, UC-MSG-03, UC-MSG-10.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-MSG-003, FR-MSG-010</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

#### 3.3.8. Mạng lưới kết nối và theo dõi

##### 3.3.8.1. Gửi lời mời kết nối

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-NET-01</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Gửi lời mời kết nối</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Đề nghị thiết lập quan hệ kết nối hai chiều với một thành viên khác.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Thành viên đích tồn tại, không bị chặn và chưa kết nối.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên bấm Kết nối trên hồ sơ hoặc gợi ý.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống gọi UC-NET-07 để kiểm tra điều kiện gửi lời mời.</p>
<p>2. Hệ thống hiển thị tùy chọn gửi lời mời kèm lời nhắn (tùy chọn).</p>
<p>3. Thành viên xác nhận gửi.</p>
<p>4. Hệ thống tạo lời mời chờ xử lý và gửi thông báo đến người nhận.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Đã có lời mời chờ từ phía kia — hệ thống chuyển sang UC-NET-02.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Không đủ điều kiện theo UC-NET-07 — chặn và giải thích lý do.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Lời mời được tạo; người nhận được thông báo.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không có lời mời nào được tạo; trạng thái giữ nguyên.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Định danh người gửi và nhận, lời nhắn, thời điểm gửi.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-NET-01: Không gửi nhiều lời mời đến cùng người nhận trong khi lời mời trước chưa xử lý.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>UC-NET-01 «include» UC-NET-07 tại bước 1.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-NET-001, FR-NET-012</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.8.2. Chấp nhận lời mời kết nối

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-NET-02</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Chấp nhận lời mời kết nối</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Thiết lập quan hệ kết nối hai chiều sau khi người nhận đồng ý.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Có lời mời kết nối đang chờ xử lý gửi đến thành viên.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn Chấp nhận từ thông báo hoặc danh sách lời mời.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống xác nhận lời mời còn hiệu lực.</p>
<p>2. Thành viên xác nhận chấp nhận.</p>
<p>3. Hệ thống gọi UC-NET-08 để tạo quan hệ kết nối và cập nhật hai bên.</p>
<p>4. Hệ thống đóng lời mời và gửi thông báo xác nhận cho người mời.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lời mời đã bị thu hồi — thông báo, không tạo kết nối.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Quan hệ kết nối hai chiều được thiết lập; cả hai được thông báo.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Lời mời vẫn ở trạng thái chờ; không có kết nối nào được tạo.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Định danh lời mời, thời điểm chấp nhận.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-NET-02: Chỉ người nhận lời mời mới được chấp nhận.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>UC-NET-02 «include» UC-NET-08 tại bước 3.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-NET-002, FR-NET-005</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.8.3. Từ chối lời mời kết nối

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-NET-03</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Từ chối lời mời kết nối</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Từ chối một lời mời kết nối mà không tiết lộ quyết định cho người gửi.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Có lời mời kết nối đang chờ xử lý gửi đến thành viên.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn Từ chối từ thông báo hoặc danh sách lời mời.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống xác nhận lời mời còn hiệu lực.</p>
<p>2. Thành viên xác nhận từ chối.</p>
<p>3. Hệ thống đóng lời mời và ẩn khỏi danh sách của cả hai.</p>
<p>4. Người gửi không nhận thông báo về quyết định từ chối.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lời mời đã bị thu hồi trước khi từ chối — thông báo trạng thái hiện tại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Lời mời bị đóng; không có kết nối nào được tạo.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Lời mời vẫn ở trạng thái chờ nếu lỗi xảy ra.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Định danh lời mời, quyết định từ chối.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-NET-03: Từ chối không thông báo cho người gửi và không ngăn người gửi gửi lại sau một thời gian.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-NET-002</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.8.4. Thu hồi lời mời đang chờ

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-NET-04</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Thu hồi lời mời đang chờ</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Hủy lời mời kết nối chưa được xử lý do người gửi tự thu hồi.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Thành viên có lời mời đang chờ mà họ đã gửi.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn Thu hồi từ danh sách lời mời đã gửi.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống xác nhận lời mời còn đang chờ xử lý.</p>
<p>2. Thành viên xác nhận thu hồi.</p>
<p>3. Hệ thống hủy lời mời và cập nhật danh sách của cả hai.</p>
<p>4. Người nhận không còn thấy lời mời trong hộp thư.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Lời mời đã được chấp nhận trong lúc thu hồi — thông báo kết nối đã được tạo.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi thu hồi — lời mời giữ nguyên trạng thái chờ.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Lời mời bị hủy; không có kết nối nào được tạo.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Lời mời vẫn tồn tại ở trạng thái chờ.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Định danh lời mời, thời điểm thu hồi.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-NET-04: Thu hồi không gửi thông báo đến người nhận.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-NET-003</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.8.5. Xem / Lọc lời mời đã gửi, đã nhận

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-NET-05</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem / Lọc lời mời đã gửi, đã nhận</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Hiển thị và lọc danh sách lời mời kết nối theo trạng thái và hướng.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Không có điều kiện bổ sung.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên truy cập mục Lời mời kết nối.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống tải và phân loại lời mời: đã gửi đang chờ, đã nhận đang chờ, đã xử lý.</p>
<p>2. Thành viên áp dụng bộ lọc theo trạng thái hoặc thời gian.</p>
<p>3. Hệ thống cập nhật danh sách theo bộ lọc.</p>
<p>4. Thành viên có thể thao tác trực tiếp (chấp nhận, từ chối, thu hồi) từ danh sách.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Chưa có lời mời nào — hiển thị trạng thái rỗng.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Tải thất bại — giữ cache gần nhất hoặc thông báo thử lại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Danh sách lời mời hiển thị đúng và có thể thao tác.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị danh sách; không có thao tác nào được thực hiện.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Phân loại và trạng thái lời mời.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-NET-05: Danh sách phản ánh trạng thái thực tế, không cache lâu dài.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-NET-004</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.8.6. Hủy kết nối

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-NET-06</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Hủy kết nối</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Loại bỏ quan hệ kết nối hiện có giữa hai thành viên.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Quan hệ kết nối hiện có giữa thành viên và người kia.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn Hủy kết nối từ hồ sơ hoặc danh sách kết nối.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống hiển thị xác nhận hủy kết nối.</p>
<p>2. Thành viên xác nhận.</p>
<p>3. Hệ thống xóa quan hệ kết nối khỏi cả hai phía.</p>
<p>4. Hệ thống cập nhật số kết nối và trạng thái quan hệ.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Hủy trước khi xác nhận — không có thay đổi nào.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi xóa — quan hệ giữ nguyên.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Quan hệ kết nối được xóa; số kết nối cập nhật.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Quan hệ kết nối không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Định danh quan hệ kết nối, thời điểm hủy.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-NET-06: Hủy kết nối không gửi thông báo cho người kia và không tự động hủy theo dõi.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-NET-006</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.8.7. Kiểm tra điều kiện gửi lời mời

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-NET-07</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Kiểm tra điều kiện gửi lời mời</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Xác định xem việc gửi lời mời kết nối có hợp lệ theo các quy tắc nghiệp vụ không.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: UC-NET-01 cung cấp người gửi và người nhận.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Được gọi bởi UC-NET-01.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống kiểm tra quan hệ chặn giữa hai tài khoản.</p>
<p>2. Hệ thống kiểm tra lời mời trùng đang chờ.</p>
<p>3. Hệ thống kiểm tra quan hệ kết nối đã tồn tại.</p>
<p>4. Hệ thống kiểm tra giới hạn lời mời theo cấu hình hệ thống.</p>
<p>5. Trả kết quả: Cho phép / Từ chối kèm lý do.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có — đây là use-case kỹ thuật không có luồng thay thế người dùng.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Không lấy được dữ liệu kiểm tra — trả kết quả từ chối an toàn.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Kết quả kiểm tra được trả về cho UC-NET-01.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>UC-NET-01 xử lý theo kết quả nhận được.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Quan hệ giữa hai tài khoản và giới hạn lời mời.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-NET-07: Các điều kiện kiểm tra được đánh giá theo thứ tự ưu tiên: chặn &gt; trùng &gt; kết nối &gt; giới hạn.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Included by UC-NET-01.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-NET-012</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.8.8. Tạo kết nối và cập nhật hai bên

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-NET-08</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Tạo kết nối và cập nhật hai bên</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Thực hiện việc thiết lập quan hệ kết nối và đồng bộ trạng thái cho cả hai thành viên.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: UC-NET-02 xác nhận chấp nhận lời mời hợp lệ.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Được gọi bởi UC-NET-02.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống tạo bản ghi quan hệ kết nối hai chiều.</p>
<p>2. Hệ thống cập nhật số kết nối của cả hai thành viên.</p>
<p>3. Hệ thống cập nhật trạng thái hiển thị quan hệ trên hồ sơ của cả hai.</p>
<p>4. Hệ thống gửi thông báo cho người gửi lời mời ban đầu.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có — đây là use-case kỹ thuật.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi ghi dữ liệu — rollback toàn bộ; không có kết nối nào được tạo.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Quan hệ kết nối tồn tại đầy đủ trên cả hai phía.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không có quan hệ nào được tạo; dữ liệu nhất quán.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Bản ghi kết nối, bộ đếm kết nối, thời điểm thiết lập.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-NET-08: Tạo kết nối phải là thao tác nguyên tử; không để trạng thái không nhất quán giữa hai phía.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Included by UC-NET-02.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-NET-005</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.8.9. Theo dõi / Bỏ theo dõi thành viên hoặc trang doanh nghiệp

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-NET-09</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Theo dõi / Bỏ theo dõi thành viên hoặc trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Thiết lập hoặc hủy quan hệ theo dõi một chiều.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Thực thể được theo dõi tồn tại và không bị chặn.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên bấm Theo dõi hoặc Bỏ theo dõi trên hồ sơ hoặc trang.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống tiếp nhận yêu cầu theo dõi/bỏ theo dõi.</p>
<p>2. Hệ thống cập nhật trạng thái theo dõi của thành viên.</p>
<p>3. Hệ thống cập nhật số người theo dõi.</p>
<p>4. Hệ thống cập nhật bảng tin phù hợp với thay đổi theo dõi.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Bỏ theo dõi khi vẫn kết nối — kết nối vẫn giữ nguyên.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi cập nhật — trạng thái giữ nguyên.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Quan hệ theo dõi được cập nhật; bảng tin phản ánh thay đổi.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Trạng thái theo dõi không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Quan hệ theo dõi và số người theo dõi.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-NET-09: Theo dõi là quan hệ một chiều, độc lập với kết nối. Bỏ theo dõi khi kết nối được phép theo FR-NET-008.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-NET-007, FR-NET-008</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.8.10. Xem kết nối chung, mức độ quan hệ và số kết nối

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-NET-10</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem kết nối chung, mức độ quan hệ và số kết nối</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cung cấp thông tin về quan hệ mạng lưới giữa người xem và thành viên được xem.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Đang xem hồ sơ của một thành viên khác.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Người dùng xem phần mạng lưới/kết nối trên hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống xác định mức độ quan hệ (kết nối cấp 1, 2, 3+).</p>
<p>2. Hệ thống hiển thị mức độ quan hệ theo chính sách quyền riêng tư.</p>
<p>3. Hệ thống hiển thị số kết nối theo chính sách quyền riêng tư của chủ hồ sơ.</p>
<p>4. Hệ thống tìm và hiển thị kết nối chung (nếu được phép).</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Chủ hồ sơ ẩn kết nối — chỉ hiển thị mức độ quan hệ, không hiện số hay danh sách.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Không tính được mức độ quan hệ — hiển thị "Thành viên" mà không có thông tin thêm.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Thông tin mạng lưới được hiển thị theo cấu hình quyền.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị thông tin mạng lưới.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Quan hệ, số kết nối và kết nối chung theo cấu hình quyền riêng tư.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-NET-10: Không hiển thị thông tin vượt qua cài đặt quyền riêng tư của chủ hồ sơ.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-NET-009</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.8.11. Xem / Tìm kiếm kết nối của mình

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-NET-11</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem / Tìm kiếm kết nối của mình</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Duyệt và tìm kiếm trong danh sách kết nối cá nhân.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Không có điều kiện bổ sung.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên truy cập mục Kết nối của mình.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống tải danh sách kết nối hiện có.</p>
<p>2. Thành viên lọc theo bộ lọc (ngành nghề, địa điểm, công ty).</p>
<p>3. Thành viên nhập từ khóa tìm kiếm trong danh sách kết nối.</p>
<p>4. Hệ thống trả kết quả phù hợp trong danh sách kết nối của thành viên.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Chưa có kết nối — hiển thị trạng thái rỗng và gợi ý.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Tải thất bại — giữ cache gần nhất hoặc thông báo thử lại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Danh sách kết nối được hiển thị và có thể lọc/tìm kiếm.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị danh sách kết nối.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Danh sách kết nối, bộ lọc và từ khóa tìm kiếm.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-NET-11: Tìm kiếm chỉ trong danh sách kết nối của chính thành viên.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-NET-010</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.8.12. Xem gợi ý người có thể biết

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-NET-12</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem gợi ý người có thể biết</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Hiển thị danh sách người được gợi ý để kết nối dựa trên mạng lưới và hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Không có điều kiện bổ sung.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên xem mục Gợi ý kết nối hoặc hệ thống hiển thị tự động.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống phân tích mạng lưới kết nối và thông tin hồ sơ.</p>
<p>2. Hệ thống loại trừ những người đã kết nối, bị chặn hoặc đã ẩn gợi ý.</p>
<p>3. Hệ thống xếp hạng gợi ý theo mức độ liên quan.</p>
<p>4. Hệ thống hiển thị danh sách gợi ý kèm lý do gợi ý.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Không đủ dữ liệu để gợi ý — hiển thị tập gợi ý chung hoặc thông báo trống.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Tạo gợi ý thất bại — hiển thị danh sách trống, không báo lỗi người dùng.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Danh sách gợi ý được hiển thị với lý do phù hợp.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị gợi ý.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Dữ liệu mạng lưới, thông tin hồ sơ và danh sách đã ẩn gợi ý.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-NET-12: Gợi ý không hiển thị người bị chặn hoặc người đã ẩn gợi ý.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-NET-011</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.8.13. Ẩn gợi ý / Gửi phản hồi

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-NET-13</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Ẩn gợi ý / Gửi phản hồi</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép thành viên ẩn một gợi ý cụ thể để cải thiện danh sách gợi ý.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Đang xem danh sách gợi ý kết nối (UC-NET-12).</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn Ẩn trên một gợi ý cụ thể.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống tiếp nhận yêu cầu ẩn gợi ý.</p>
<p>2. Hệ thống ghi nhận phản hồi để cải thiện gợi ý sau.</p>
<p>3. Hệ thống ẩn gợi ý đó khỏi danh sách hiện tại.</p>
<p>4. Hệ thống cập nhật danh sách gợi ý.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi lưu — gợi ý có thể xuất hiện lại trong phiên sau.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Gợi ý bị ẩn khỏi danh sách; phản hồi được ghi nhận.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Gợi ý tiếp tục xuất hiện.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Định danh gợi ý và phản hồi ẩn.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-NET-13: Ẩn gợi ý không ngăn người đó gửi lời mời kết nối đến thành viên.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-NET-011</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

#### 3.3.9. Bảng tin bài đăng và tương tác

##### 3.3.9.1. Tạo bài đăng

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-01</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Tạo bài đăng</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép thành viên tạo bài viết mới với văn bản, phương tiện hoặc liên kết và chọn phạm vi hiển thị.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Không có điều kiện bổ sung.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn tạo bài đăng mới.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống hiển thị trình soạn thảo bài đăng.</p>
<p>2. Thành viên nhập nội dung văn bản và đính kèm hình ảnh, video hoặc liên kết tùy chọn.</p>
<p>3. Hệ thống gọi UC-FE-02 để thành viên chọn phạm vi hiển thị.</p>
<p>4. Thành viên xác nhận đăng.</p>
<p>5. Hệ thống gọi UC-FE-04 để kiểm tra nội dung, tệp và quyền hiển thị.</p>
<p>6. Nếu hợp lệ, hệ thống lưu bài và phân phối theo phạm vi đã chọn.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Lưu nháp — bài được lưu không công khai, không phân phối.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: UC-FE-04 trả kết quả lỗi — thông báo cụ thể, không đăng bài.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Bài đăng được lưu và phân phối đúng phạm vi.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Bài không được tạo; dữ liệu soạn thảo được giữ lại.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Nội dung, tệp đính kèm, phạm vi hiển thị và thời điểm đăng.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-01: Bài đăng trùng không được tạo trong cùng một phiên làm việc.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th><p>UC-FE-01 «include» UC-FE-02 tại bước 3.</p>
<p>UC-FE-01 «include» UC-FE-04 tại bước 5.</p></th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-012, FR-FE-014, FR-FE-015</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.2. Chọn phạm vi hiển thị bài đăng

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-02</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Chọn phạm vi hiển thị bài đăng</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép thành viên kiểm soát ai có thể xem bài đăng trước khi công khai.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Đang trong luồng tạo bài (UC-FE-01) hoặc sửa bài (UC-FE-03).</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Được gọi bởi UC-FE-01 hoặc UC-FE-03.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống hiển thị các tùy chọn phạm vi: Công khai / Kết nối / Chỉ mình tôi / Tùy chỉnh.</p>
<p>2. Thành viên chọn phạm vi.</p>
<p>3. Nếu Tùy chỉnh: thành viên chọn nhóm cụ thể.</p>
<p>4. Hệ thống ghi nhận phạm vi vào bản ghi bài đăng đang xử lý.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Không thay đổi — giữ phạm vi mặc định.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Không hỗ trợ tùy chọn Tùy chỉnh — ẩn tùy chọn đó.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Phạm vi hiển thị được lưu theo bài đăng.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Phạm vi mặc định được áp dụng.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Phạm vi hiển thị và danh sách nhóm (nếu Tùy chỉnh).</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-02: Phạm vi không mở rộng quyền xem vượt cài đặt quyền riêng tư của hồ sơ.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Included by UC-FE-01, UC-FE-03.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-014</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.3. Sửa bài đăng của mình

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-03</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Sửa bài đăng của mình</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép tác giả cập nhật nội dung bài viết đã đăng.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Thành viên là tác giả của bài đăng.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn Sửa trên bài viết của mình.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống tải nội dung hiện tại vào trình soạn thảo.</p>
<p>2. Thành viên chỉnh sửa nội dung và đính kèm.</p>
<p>3. Thành viên có thể thay đổi phạm vi hiển thị qua UC-FE-02.</p>
<p>4. Thành viên lưu thay đổi.</p>
<p>5. Hệ thống gọi UC-FE-04 để kiểm tra nội dung cập nhật.</p>
<p>6. Nếu hợp lệ, hệ thống lưu và gắn nhãn chỉnh sửa.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Hủy chỉnh sửa — bài giữ nguyên nội dung gốc.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: UC-FE-04 trả kết quả lỗi — thông báo, không lưu.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Bài được cập nhật và gắn nhãn chỉnh sửa.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Bài giữ nguyên nội dung trước khi sửa.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Nội dung cập nhật, phạm vi và thời điểm sửa.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-03: Gắn nhãn chỉnh sửa để người xem biết bài đã được sửa sau khi đăng.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th><p>UC-FE-03 «include» UC-FE-02 tại bước 3.</p>
<p>UC-FE-03 «include» UC-FE-04 tại bước 5.</p></th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-013, FR-FE-015</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.4. Kiểm tra nội dung, tệp và quyền hiển thị

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-04</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Kiểm tra nội dung, tệp và quyền hiển thị</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Xác minh bài đăng tuân thủ chính sách nội dung, định dạng tệp và quyền hiển thị trước khi lưu.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Được gọi bởi UC-FE-01 hoặc UC-FE-03.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Được gọi tự động bởi UC-FE-01 hoặc UC-FE-03.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống kiểm tra nội dung văn bản theo bộ lọc chính sách.</p>
<p>2. Hệ thống kiểm tra tệp đính kèm: định dạng, dung lượng, nội dung.</p>
<p>3. Hệ thống kiểm tra phạm vi hiển thị hợp lệ với tài khoản.</p>
<p>4. Trả kết quả: Hợp lệ / Danh sách lỗi.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có — đây là use-case kỹ thuật.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Không thực hiện được kiểm tra — trả kết quả từ chối an toàn.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Kết quả kiểm tra được trả về cho use-case gọi.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Use-case gọi xử lý theo kết quả nhận được.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Quy tắc nội dung, định dạng và dung lượng tệp cho phép.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-04: Kiểm tra nội dung không lưu cache; thực hiện lại mỗi lần đăng hoặc sửa.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Included by UC-FE-01, UC-FE-03.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-015</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.5. Xóa bài đăng của mình

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-05</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xóa bài đăng của mình</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép tác giả xóa bài viết đã đăng và gỡ khỏi bảng tin của người xem.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Thành viên là tác giả của bài đăng.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn Xóa trên bài viết của mình.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống hiển thị xác nhận xóa.</p>
<p>2. Thành viên xác nhận.</p>
<p>3. Hệ thống xóa bài và gỡ khỏi bảng tin và tìm kiếm.</p>
<p>4. Tương tác (cảm xúc, bình luận) liên quan cũng bị xóa.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Hủy — bài giữ nguyên.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi xóa — bài vẫn tồn tại; thông báo thử lại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Bài bị xóa và gỡ khỏi bảng tin.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Bài vẫn hiển thị.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Định danh bài, thời điểm xóa.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-05: Xóa bài không thu hồi thông báo đã gửi đến người nhận trước đó.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-013, FR-FE-010</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.6. Xem bảng tin

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-06</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem bảng tin</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Hiển thị luồng bài đăng cá nhân hóa từ kết nối, theo dõi và đề xuất.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Không có điều kiện bổ sung.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên truy cập trang chủ hoặc bảng tin.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống tổng hợp nội dung từ kết nối, theo dõi và đề xuất.</p>
<p>2. Hệ thống sắp xếp theo mức độ liên quan, quan hệ kết nối, sự quan tâm, độ mới và tương tác.</p>
<p>3. Hệ thống gọi UC-FE-07 để lọc nội dung không có quyền xem.</p>
<p>4. Hệ thống hiển thị tác giả, thời gian đăng, phạm vi hiển thị và số tương tác.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Bảng tin trống — hiển thị gợi ý kết nối và tìm kiếm nội dung.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Tải thất bại — hiển thị cache hoặc thông báo thử lại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Bảng tin hiển thị đúng nội dung theo quyền và xếp hạng.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị nội dung.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Danh sách kết nối, theo dõi và đề xuất; cấu hình sắp xếp.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-06: Bài bị xóa, từ tài khoản bị chặn hoặc ngoài quyền xem không xuất hiện trong bảng tin.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>UC-FE-06 «include» UC-FE-07 tại bước 3.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-001, FR-FE-002, FR-FE-004, FR-FE-010</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.7. Kiểm tra quyền truy cập nội dung

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-07</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Kiểm tra quyền truy cập nội dung</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Xác định người xem có quyền xem một bài đăng cụ thể không và hiển thị đúng trạng thái.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Được gọi bởi UC-FE-06, UC-FE-08 hoặc UC-FE-09.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Được gọi tự động khi cần hiển thị bài đăng.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống kiểm tra phạm vi hiển thị của bài so với người xem.</p>
<p>2. Hệ thống kiểm tra quan hệ chặn giữa người xem và tác giả.</p>
<p>3. Hệ thống kiểm tra tài khoản tác giả có còn hoạt động không.</p>
<p>4. Trả kết quả: Có quyền / Không có quyền kèm lý do an toàn (không lộ nội dung bị hạn chế).</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có — đây là use-case kỹ thuật.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Không kiểm tra được — trả kết quả từ chối an toàn.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Kết quả kiểm tra quyền được trả về.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Nội dung không được hiển thị.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Quyền của người xem, phạm vi bài và trạng thái tài khoản tác giả.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-07: Không tiết lộ nội dung hoặc metadata bị hạn chế trong thông báo từ chối.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Included by UC-FE-06, UC-FE-08, UC-FE-09.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-010, FR-FE-011</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.8. Tải thêm / Làm mới bảng tin

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-08</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Tải thêm / Làm mới bảng tin</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép cập nhật bảng tin hoặc tải thêm nội dung cũ hơn trong một phiên xem.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Đang xem bảng tin (UC-FE-06).</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên kéo làm mới hoặc cuộn xuống cuối bảng tin.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Nếu làm mới: hệ thống tải nội dung mới nhất và chèn vào đầu, không tạo bài trùng trong cùng phiên.</p>
<p>Nếu tải thêm: hệ thống tải nhóm bài cũ hơn và ghép vào cuối.</p>
<p>2. Hệ thống gọi UC-FE-07 để kiểm tra quyền từng bài mới tải.</p>
<p>3. Hệ thống cập nhật bảng tin.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Không có nội dung mới — thông báo bảng tin đã cập nhật mới nhất.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Tải thất bại — giữ nội dung hiện có; cho phép thử lại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Bảng tin được cập nhật với nội dung mới hoặc cũ hơn.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Bảng tin giữ nguyên nội dung đang xem.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Mốc phân trang và thời điểm tải.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-08: Làm mới không loại bỏ nội dung đang xem cho đến khi người dùng cuộn lên trên cùng.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>UC-FE-08 «include» UC-FE-07 tại bước 2.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-003</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.9. Xem danh sách nội dung đã lưu

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-09</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem danh sách nội dung đã lưu</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Hiển thị các bài viết mà thành viên đã lưu.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Không có điều kiện bổ sung.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên truy cập mục Đã lưu.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống tải danh sách bài đã lưu.</p>
<p>2. Hệ thống gọi UC-FE-07 để kiểm tra quyền xem từng bài.</p>
<p>3. Nếu bài không còn truy cập: hiển thị thông báo trạng thái phù hợp.</p>
<p>4. Hệ thống hiển thị danh sách với trạng thái cập nhật.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Chưa lưu bài nào — hiển thị trạng thái rỗng và gợi ý.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Tải thất bại — thông báo thử lại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Danh sách bài đã lưu được hiển thị với trạng thái cập nhật.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị danh sách.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Danh sách bài đã lưu và trạng thái truy cập hiện tại.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-09: Nội dung không còn truy cập được vẫn hiển thị trong danh sách kèm thông báo hạn chế, không tự xóa.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>UC-FE-09 «include» UC-FE-07 tại bước 2.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-007, FR-FE-011</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.10. Lưu / Bỏ lưu bài viết

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-10</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Lưu / Bỏ lưu bài viết</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Đánh dấu hoặc bỏ đánh dấu bài viết để xem lại sau.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Bài viết đang hiển thị và thành viên có quyền xem.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên bấm biểu tượng lưu trên bài viết.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống tiếp nhận yêu cầu lưu/bỏ lưu.</p>
<p>2. Nếu chưa lưu: thêm vào danh sách đã lưu và cập nhật biểu tượng.</p>
<p>Nếu đã lưu: xóa khỏi danh sách và cập nhật biểu tượng.</p>
<p>3. Hệ thống hiển thị xác nhận ngắn.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi lưu — trạng thái giữ nguyên.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Trạng thái lưu được cập nhật ngay lập tức.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Trạng thái không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Định danh bài và thành viên.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-10: Lưu bài không tạo thông báo cho tác giả.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-007</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.11. Ẩn bài viết / Không quan tâm

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-11</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Ẩn bài viết / Không quan tâm</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Loại bỏ một bài viết khỏi bảng tin và ghi nhận phản hồi để cải thiện đề xuất.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Bài viết đang xuất hiện trên bảng tin.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn Ẩn hoặc Không quan tâm trên bài viết.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống tiếp nhận phản hồi ẩn.</p>
<p>2. Hệ thống ghi nhận phản hồi để điều chỉnh đề xuất.</p>
<p>3. Hệ thống ẩn bài khỏi bảng tin hiện tại.</p>
<p>4. Hệ thống cập nhật bảng tin.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Bỏ theo dõi tác giả từ bài — kích hoạt UC-FE-14.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi lưu phản hồi — bài vẫn được ẩn trong phiên hiện tại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Bài bị ẩn; phản hồi được ghi nhận.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Bài tiếp tục xuất hiện.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Phản hồi ẩn và định danh bài.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-11: Ẩn bài là cá nhân, không ảnh hưởng đến người xem khác.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-005</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.12. Thêm / Gỡ cảm xúc

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-12</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Thêm / Gỡ cảm xúc</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép thành viên thêm hoặc gỡ một cảm xúc trên bài viết.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Bài viết đang hiển thị và thành viên có quyền xem.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn một cảm xúc trên bài viết.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống tiếp nhận yêu cầu.</p>
<p>2. Nếu chưa có cảm xúc hoặc khác loại: lưu cảm xúc mới, cập nhật số đếm và hiển thị.</p>
<p>Nếu cùng cảm xúc đang áp dụng: gỡ cảm xúc và cập nhật số đếm.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Đổi sang cảm xúc khác — thay thế cảm xúc cũ bằng mới.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi lưu — trạng thái cảm xúc giữ nguyên.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Cảm xúc được cập nhật và phản ánh ngay.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Cảm xúc không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Loại cảm xúc, định danh bài và thành viên.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-12: Mỗi thành viên chỉ có tối đa một cảm xúc hiện hành trên một bài viết.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-008</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.13. Bình luận / Trả lời và sửa / xóa bình luận của mình

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-13</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Bình luận / Trả lời và sửa / xóa bình luận của mình</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép thành viên tham gia thảo luận trên bài viết thông qua bình luận.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Bài viết đang hiển thị và thành viên có quyền tương tác.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn Bình luận hoặc Trả lời trên bài hoặc bình luận.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Thành viên nhập nội dung bình luận.</p>
<p>2. Hệ thống kiểm tra nội dung theo chính sách.</p>
<p>3. Hệ thống lưu bình luận và hiển thị trong luồng.</p>
<p>4. Khi sửa/xóa: hệ thống xác nhận thành viên là tác giả, cập nhật hoặc xóa bình luận.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Hủy nhập — không có bình luận nào được tạo.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Nội dung vi phạm chính sách — từ chối và thông báo lý do.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Bình luận được tạo, sửa hoặc xóa.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Bình luận không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Nội dung bình luận, định danh bài và bình luận cha.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-13: Thành viên chỉ sửa hoặc xóa bình luận của chính mình.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-009</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.14. Bỏ theo dõi tác giả từ bài viết

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-14</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Bỏ theo dõi tác giả từ bài viết</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Bỏ theo dõi tác giả của bài viết trực tiếp từ bảng tin mà không cần vào hồ sơ.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Thành viên đang theo dõi tác giả của bài viết.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn Bỏ theo dõi từ menu bài viết.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống xác nhận thành viên đang theo dõi tác giả.</p>
<p>2. Hệ thống hủy quan hệ theo dõi tương tự UC-NET-09.</p>
<p>3. Hệ thống cập nhật bảng tin để không hiển thị bài của tác giả đó.</p>
<p>4. Hệ thống giữ nguyên quan hệ kết nối (nếu có).</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Không theo dõi — thao tác không áp dụng; thông báo trạng thái hiện tại.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi hủy theo dõi — quan hệ giữ nguyên.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Quan hệ theo dõi bị hủy; bảng tin cập nhật.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Quan hệ theo dõi không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Quan hệ theo dõi giữa thành viên và tác giả.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-14: Bỏ theo dõi từ bài viết không hủy kết nối.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-006</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.15. Đăng lại bài viết

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-15</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Đăng lại bài viết</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Chia sẻ lại bài viết của người khác có tham chiếu nguồn gốc lên bảng tin của mình.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Bài gốc tồn tại và thành viên có quyền xem bài gốc.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn Đăng lại trên bài viết.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống hiển thị trình soạn thảo kèm nội dung bài gốc nhúng.</p>
<p>2. Thành viên thêm nội dung bình luận tùy chọn.</p>
<p>3. Thành viên chọn phạm vi hiển thị cho bài đăng lại qua UC-FE-02.</p>
<p>4. Hệ thống gọi UC-FE-04 để kiểm tra.</p>
<p>5. Nếu hợp lệ, hệ thống tạo bài đăng lại với tham chiếu bài gốc.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Hủy — không tạo bài đăng lại.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th><p>E1: Bài gốc bị xóa hoặc mất quyền — từ chối và thông báo.</p>
<p>E2: UC-FE-04 lỗi — không đăng.</p></th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Bài đăng lại được tạo với tham chiếu bài gốc.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không có bài đăng lại nào được tạo.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Tham chiếu bài gốc, phạm vi hiển thị bài đăng lại.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-15: Đăng lại không thay đổi phạm vi hoặc quyền xem bài gốc.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th><p>UC-FE-15 «include» UC-FE-02 tại bước 3.</p>
<p>UC-FE-15 «include» UC-FE-04 tại bước 4.</p></th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-016</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.16. UC-FE-16: Chia sẻ liên kết bài viết

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-16</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Chia sẻ liên kết bài viết</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Tạo và cung cấp liên kết bài viết để chia sẻ qua kênh bên ngoài hệ thống.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập.</p>
<p>PRE-02: Bài viết đang hiển thị và thành viên có quyền xem.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn Chia sẻ liên kết trên bài viết.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống tạo URL liên kết đến bài viết.</p>
<p>2. Hệ thống hiển thị bảng tùy chọn chia sẻ: Sao chép liên kết hoặc Mở giao diện chia sẻ của thiết bị.</p>
<p>3. Thành viên chọn cách chia sẻ.</p>
<p>4. Hệ thống phản hồi kết quả sao chép hoặc mở giao diện chia sẻ.</p>
<p>5. Khi người nhận mở liên kết, hệ thống kiểm tra quyền của người nhận trước khi hiển thị.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th><p>A1: Thiết bị không hỗ trợ bảng chia sẻ — cung cấp liên kết để sao chép.</p>
<p>A2: Người nhận chưa đăng nhập — áp dụng quy tắc truy cập và yêu cầu đăng nhập nếu cần.</p></th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th><p>E1: Sao chép bị từ chối — hiển thị liên kết để người dùng tự sao chép.</p>
<p>E2: Bài bị xóa hoặc người nhận không có quyền — hiển thị không khả dụng, không lộ nội dung bị hạn chế.</p></th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Liên kết được cung cấp; việc truy cập bài vẫn tuân theo quyền của từng người.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không thay đổi quyền hoặc nội dung bài; hủy giao diện chia sẻ không được coi là đã gửi liên kết.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>URL bài viết không chứa token cấp quyền truy cập riêng tư.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-16: Chia sẻ liên kết không tạo bài đăng lại và không bảo đảm hệ thống biết liên kết đã được gửi đến dịch vụ bên ngoài.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-017</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### 3.3.9.17. UC-FE-17: Báo cáo bài viết

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-FE-17</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Báo cáo bài viết</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép thành viên gửi báo cáo về bài viết có dấu hiệu vi phạm để quản trị viên hệ thống tiếp nhận và xem xét.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Thành viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có trong luồng gửi báo cáo. Quản trị viên tiếp nhận và xử lý báo cáo ở quy trình kiểm duyệt riêng.</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Thành viên đã đăng nhập và tài khoản được phép gửi báo cáo.</p>
<p>PRE-02: Bài viết còn tồn tại và thành viên có quyền truy cập bài viết tại thời điểm gửi.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Thành viên chọn Báo cáo bài viết trong menu thao tác của bài viết trên bảng tin hoặc trang chi tiết.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống xác định bài viết được chọn và kiểm tra quyền gửi báo cáo của thành viên.</p>
<p>2. Hệ thống hiển thị biểu mẫu với các lý do báo cáo và ô mô tả bổ sung.</p>
<p>3. Thành viên chọn lý do phù hợp, nhập mô tả nếu cần và chọn Gửi báo cáo.</p>
<p>4. Hệ thống kiểm tra lý do, nội dung nhập, tình trạng bài viết và báo cáo đang chờ của thành viên đối với bài viết đó.</p>
<p>5. Hệ thống tạo báo cáo với mã duy nhất, người báo cáo, bài viết, lý do, mô tả, thời điểm và trạng thái Chờ xử lý; đưa vào danh sách xử lý của quản trị viên.</p>
<p>6. Hệ thống thông báo đã tiếp nhận báo cáo và đưa thành viên trở lại màn hình đang xem.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th><p>A1 — Tại bước 3, chọn lý do Khác: thành viên phải nhập mô tả cụ thể trước khi gửi.</p>
<p>A2 — Tại bước 4, đã có báo cáo đang chờ của cùng thành viên đối với bài viết: hiển thị thông báo đã tiếp nhận, không tạo báo cáo trùng.</p>
<p>A3 — Thành viên đóng biểu mẫu hoặc chọn Hủy trước khi gửi: kết thúc, không tạo báo cáo.</p></th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th><p>E1 — Chưa chọn lý do, lý do không hợp lệ hoặc mô tả vượt giới hạn: chỉ rõ lỗi và cho phép sửa.</p>
<p>E2 — Bài viết đã bị xóa/gỡ, mất quyền truy cập hoặc tài khoản không còn được phép báo cáo: từ chối tạo báo cáo, hiển thị trạng thái phù hợp.</p>
<p>E3 — Không lưu được báo cáo: thông báo lỗi, không báo thành công. Nếu mất kết nối khiến kết quả chưa rõ, kiểm tra báo cáo đã tiếp nhận trước khi gửi lại.</p></th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Báo cáo được lưu ở trạng thái Chờ xử lý và có thể được quản trị viên có quyền tiếp nhận. Thành viên nhận được xác nhận đã gửi.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không tạo báo cáo mới khi hủy hoặc dữ liệu không hợp lệ. Nội dung và trạng thái hiển thị bài viết không bị thay đổi bởi thao tác thất bại.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Dữ liệu gồm mã báo cáo, mã bài viết, mã người báo cáo, lý do, mô tả, thời điểm và trạng thái. Danh mục lý do gồm spam, lừa đảo/giả mạo, quấy rối, nội dung không phù hợp và Khác theo cấu hình. Mô tả là tùy chọn, trừ lý do Khác; giới hạn độ dài theo cấu hình. Danh tính người báo cáo không hiển thị công khai hoặc cung cấp cho tác giả bài viết.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-FE-17: Mỗi thành viên có tối đa một báo cáo đang chờ xử lý đối với cùng bài viết. Gửi báo cáo không tự động xóa bài, chặn tác giả hoặc kết luận bài viết vi phạm. Chỉ người được cấp quyền kiểm duyệt được xem hồ sơ báo cáo và quyết định xử lý; bài viết bị sửa hoặc xóa sau đó không làm mất báo cáo đã tiếp nhận.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có quan hệ include hoặc extend bắt buộc. Đây là thao tác độc lập từ menu bài viết; xem bài và đăng nhập là tiền điều kiện. Xử lý báo cáo thuộc quy trình kiểm duyệt tiếp theo.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-FE-018 — Cho phép thành viên báo cáo bài viết có dấu hiệu vi phạm, chọn lý do và cung cấp mô tả; hệ thống ghi nhận báo cáo để quản trị viên xem xét.</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

#### 3.3.10 Nhóm chức năng quản trị hệ thống

##### **3.3.10.1 Đặc tả màn hình "Danh sách Người dùng"**

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ADM-01</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem danh sách người dùng và doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Hiển thị danh sách toàn bộ tài khoản Ứng viên và Doanh nghiệp trên hệ thống có phân trang và bộ lọc.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị viên (Admin)</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Admin đã đăng nhập vào Trang quản trị và có quyền Quản lý Người dùng &amp; Doanh nghiệp.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Admin chọn menu Quản lý Người dùng &amp; Doanh nghiệp từ Trang quản trị.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống lấy danh sách tài khoản (tên, email, loại tài khoản, trạng thái, ngày đăng ký) và hiển thị phân trang.<br />
2. Admin chọn điều kiện lọc theo loại tài khoản (Ứng viên/Doanh nghiệp) hoặc trạng thái (Đang hoạt động/Đã khóa).<br />
3. Hệ thống truy vấn và cập nhật danh sách theo điều kiện lọc.<br />
4. Admin chọn số trang cần chuyển.<br />
5. Hệ thống tải dữ liệu của trang được chọn và hiển thị.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Không có tài khoản nào phù hợp với bộ lọc — hiển thị thông báo "Không có kết quả phù hợp".</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi tải dữ liệu hoặc mất kết nối — hiển thị thông báo "Không tải được dữ liệu" và giữ trang hiện tại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Danh sách tài khoản được hiển thị chính xác theo điều kiện lọc và trang lựa chọn.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị dữ liệu mới; danh sách giữ nguyên trạng thái cũ.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Phân trang tối đa 20 bản ghi/trang. Điều kiện lọc loại tài khoản: Enum(Tất cả/Ứng viên/Doanh nghiệp); trạng thái: Enum(Tất cả/Đang hoạt động/Đã khóa).</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ADM-01: Chỉ tài khoản Quản trị viên hệ thống mới có quyền xem danh sách toàn bộ người dùng.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ADM-001</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### **3.3.10.2 Đặc tả chức năng "Tìm kiếm Người dùng & Doanh nghiệp"**

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ADM-02</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Tìm kiếm Người dùng &amp; Doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép Admin tìm kiếm nhanh tài khoản theo tên, email hoặc mã tài khoản.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị viên (Admin)</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Admin đang ở màn hình Danh sách Người dùng &amp; Doanh nghiệp (UC-ADM-01).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Admin nhập từ khóa vào ô tìm kiếm và nhấn nút "Tìm kiếm".</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Admin nhập từ khóa (tên, email hoặc mã tài khoản) vào ô tìm kiếm.<br />
2. Admin nhấn nút 'Tìm kiếm'.<br />
3. Hệ thống truy vấn các tài khoản khớp với từ khóa.<br />
4. Hệ thống hiển thị danh sách kết quả tìm kiếm khớp với từ khóa.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Không tìm thấy kết quả phù hợp — hệ thống hiển thị thông báo "Không tìm thấy kết quả phù hợp".</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi truy vấn cơ sở dữ liệu — hiển thị thông báo lỗi và cho phép Admin thử lại.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Kết quả tìm kiếm khớp với từ khóa được hiển thị trên bảng danh sách.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Danh sách giữ nguyên hiển thị trước đó.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Từ khóa tìm kiếm dạng chuỗi, không phân biệt hoa thường, tìm kiếm tương đối (LIKE).</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ADM-02: Cho phép tìm kiếm kết hợp với bộ lọc loại tài khoản và trạng thái hiện tại.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Extended by UC-ADM-01.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ADM-002</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### **3.3.10.3 Đặc tả màn hình "Chi tiết Tài khoản"**

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ADM-03</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem chi tiết tài khoản</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Hiển thị thông tin chi tiết và lịch sử hoạt động của một tài khoản Người dùng/Doanh nghiệp.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị viên (Admin)</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Admin đang ở màn hình Danh sách Người dùng &amp; Doanh nghiệp (UC-ADM-01).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Admin nhấn vào một tài khoản cụ thể trong danh sách.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống truy vấn thông tin chi tiết và lịch sử hoạt động của tài khoản đã chọn.<br />
2. Hệ thống hiển thị: Thông tin cơ bản (Họ tên/Tên doanh nghiệp, email, số điện thoại), Trạng thái tài khoản (Đang hoạt động/Đã khóa), Lịch sử hoạt động (đăng bài, ứng tuyển, giao dịch...).<br />
3. Nếu tài khoản "Đang hoạt động", hệ thống hiển thị nút 'Khóa tài khoản'. Nếu "Đã khóa", hiển thị nút 'Mở khóa tài khoản'.<br />
4. Admin có thể chọn 'Khóa tài khoản' (chuyển sang UC-ADM-04) hoặc 'Mở khóa tài khoản' (chuyển sang UC-ADM-05).</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Tài khoản không tồn tại hoặc đã bị xóa — hiển thị thông báo lỗi và quay lại danh sách.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Thông tin chi tiết và lịch sử hoạt động của tài khoản được hiển thị đầy đủ.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không hiển thị thông tin tài khoản.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Trạng thái tài khoản: Enum(Đang hoạt động/Đã khóa). Lịch sử hoạt động: Danh sách hành động kèm mốc thời gian.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ADM-03: Chỉ hiển thị nút thao tác tương ứng với trạng thái hiện tại của tài khoản.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ADM-003</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### **3.3.10.4 Đặc tả màn hình "Khóa Tài khoản"**

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ADM-04</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Khóa tài khoản</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép Admin khóa một tài khoản vi phạm, ngăn không cho đăng nhập hoặc sử dụng dịch vụ.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị viên (Admin)</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Admin đang ở màn hình Chi tiết Tài khoản (UC-ADM-03) và tài khoản đang ở trạng thái "Đang hoạt động".</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Admin nhấn nút 'Khóa tài khoản'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị biểu mẫu nhập lý do khóa tài khoản.<br />
2. Admin nhập lý do khóa tài khoản.<br />
3. Admin nhấn 'Xác nhận khóa'.<br />
4. Hệ thống kiểm tra lý do khóa đã được nhập.<br />
5. Hệ thống chuyển trạng thái tài khoản sang "Đã khóa", ghi nhật ký hoạt động (log) và gửi thông báo cho người dùng.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Admin nhấn nút 'Hủy' — đóng biểu mẫu, giữ nguyên trạng thái tài khoản và trở về màn hình Chi tiết Tài khoản.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Chưa nhập lý do khóa — hệ thống hiển thị thông báo "Vui lòng nhập lý do khóa tài khoản".<br />
E2: Lỗi hệ thống khi khóa — hệ thống hiển thị thông báo "Có lỗi xảy ra, vui lòng thử lại".</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Tài khoản chuyển sang trạng thái "Đã khóa", hành động được ghi log và thông báo được gửi cho chủ tài khoản.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Trạng thái tài khoản giữ nguyên là "Đang hoạt động".</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Lý do khóa: Chuỗi văn bản String(500), bắt buộc nhập.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ADM-04: Tài khoản bị khóa sẽ lập tức bị hủy phiên đăng nhập và không thể đăng nhập cho đến khi được mở khóa.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Extended by UC-ADM-03.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ADM-004</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### **3.3.10.5 Đặc tả màn hình "Mở khóa Tài khoản"**

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ADM-05</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Mở khóa tài khoản</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép Admin mở khóa một tài khoản đã bị khóa trước đó để người dùng tiếp tục truy cập dịch vụ.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị viên (Admin)</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Admin đang ở màn hình Chi tiết Tài khoản (UC-ADM-03) và tài khoản đang ở trạng thái "Đã khóa".</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Admin nhấn nút 'Mở khóa tài khoản'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị hộp thoại xác nhận mở khóa tài khoản.<br />
2. Admin nhấn 'Xác nhận mở khóa'.<br />
3. Hệ thống cập nhật trạng thái tài khoản sang "Đang hoạt động", ghi log hoạt động và gửi thông báo cho người dùng.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Admin nhấn 'Hủy' — đóng thao tác, không thay đổi trạng thái và trở về màn hình Chi tiết Tài khoản.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi hệ thống khi mở khóa — hiển thị thông báo "Có lỗi xảy ra, vui lòng thử lại".</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Trạng thái tài khoản chuyển sang "Đang hoạt động", hành động được ghi log và thông báo mở khóa được gửi đến người dùng.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Trạng thái tài khoản giữ nguyên là "Đã khóa".</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Trạng thái tài khoản cập nhật về Enum("Đang hoạt động").</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ADM-05: Người dùng có thể đăng nhập ngay sau khi tài khoản được chuyển sang "Đang hoạt động".</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Extended by UC-ADM-03.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ADM-005</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

#### 

##### **3.3.10.6 Đặc tả chức năng “Xử lý vi phạm"**

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ADM-06</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xử lý vi phạm (Hàng đợi Báo cáo vi phạm)</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Hiển thị danh sách các bài đăng/bài viết bị báo cáo hoặc bị AI tự động gắn cờ vi phạm để Admin duyệt.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị viên (Admin)</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Hệ thống AI tự động phát hiện</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Admin đã đăng nhập vào Trang quản trị và chọn menu Kiểm duyệt Nội dung.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Admin mở giao diện Hàng đợi Báo cáo vi phạm.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị danh sách báo cáo vi phạm đang chờ duyệt (nội dung, người đăng, lý do, nguồn phát hiện, thời gian).<br />
2. Admin chọn lọc theo nguồn (Tất cả/Người dùng báo cáo/AI tự động gắn cờ) hoặc loại nội dung.<br />
3. Hệ thống cập nhật danh sách theo điều kiện lọc.<br />
4. Admin chọn một mục từ danh sách để xem chi tiết và xử lý (chuyển sang UC-ADM-07).</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Không có báo cáo nào phù hợp với bộ lọc — hiển thị thông báo "Không có kết quả phù hợp".</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi tải dữ liệu — hiển thị thông báo lỗi hệ thống.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Hàng đợi báo cáo được hiển thị đúng tiêu chí lọc, sẵn sàng cho Admin kiểm duyệt.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Danh sách báo cáo không thay đổi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Bộ lọc nguồn: Enum(Tất cả/Người dùng báo cáo/AI tự động gắn cờ).</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ADM-06: Các mục bị gỡ bỏ sau khi xử lý sẽ lập tức bị ẩn trên nền tảng mạng xã hội.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ADM-006</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### **3.3.10.7 Đặc tả màn hình "Xem xét Nội dung Báo cáo" (Duyệt / Gỡ bỏ)**

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ADM-07</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem xét nội dung báo cáo (Duyệt / Gỡ bỏ)</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép Admin xem chi tiết nội dung bị báo cáo/gắn cờ và quyết định Duyệt bài hoặc Gỡ bỏ nội dung vi phạm.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị viên (Admin)</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Admin chọn một mục từ màn hình Hàng đợi Báo cáo vi phạm (UC-ADM-06).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Admin bấm chọn 'Duyệt bài đăng' hoặc 'Gỡ bỏ'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị chi tiết nội dung bị báo cáo (văn bản readonly, lý do báo cáo/gắn cờ).<br />
2. Nếu chọn 'Duyệt bài đăng': Hệ thống đánh dấu nội dung hợp lệ, cập nhật trạng thái "Đã duyệt", ghi log và đưa mục ra khỏi hàng đợi.<br />
3. Nếu chọn 'Gỡ bỏ': Hệ thống hiển thị ô nhập 'Lý do gỡ bỏ'. Admin nhập lý do và xác nhận gỡ.<br />
4. Hệ thống kiểm tra lý do đã nhập, ẩn/xóa nội dung khỏi hệ thống, thông báo cho người đăng và ghi log.</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Chọn 'Gỡ bỏ' nhưng chưa nhập lý do — hiển thị thông báo "Vui lòng nhập lý do gỡ bỏ".<br />
E2: Lỗi hệ thống khi lưu — hiển thị thông báo "Có lỗi xảy ra, vui lòng thử lại".</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Nội dung được duyệt giữ lại hoặc bị gỡ bỏ khỏi nền tảng; hàng đợi vi phạm được cập nhật.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Nội dung giữ nguyên trạng thái chờ xử lý trong hàng đợi.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Lý do gỡ bỏ: String(500), bắt buộc khi chọn Gỡ bỏ.</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ADM-07: Việc gỡ bỏ bài viết là thao tác không thể hoàn tác và sẽ gửi thông báo nêu rõ lý do cho người đăng.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Extended by UC-ADM-06.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ADM-007</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

#### 

##### **3.3.10.8 Đặc tả màn hình "Dashboard Thống kê"**

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ADM-08</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xem Dashboard Thống kê</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Hiển thị số liệu thống kê tổng quan: số người dùng mới, số việc làm được đăng, tỷ lệ ứng tuyển thành công, lượt xử lý vi phạm theo chu kỳ báo cáo.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị viên (Admin)</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Admin đã đăng nhập vào Trang quản trị.</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Admin chọn menu Thống kê &amp; Báo cáo từ Trang quản trị.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống tính toán và hiển thị các số liệu thống kê mặc định (Số người dùng mới, Số việc làm được đăng, Tỷ lệ ứng tuyển thành công, Lượt xử lý vi phạm).<br />
2. Admin chọn chu kỳ báo cáo (Ngày/Tuần/Tháng/Quý/Năm/Tùy chọn).<br />
3. Nếu chọn "Tùy chọn", Admin chọn khoảng thời gian cụ thể qua Date range picker.<br />
4. Hệ thống tính toán lại số liệu và cập nhật biểu đồ theo chu kỳ đã chọn.<br />
5. Admin có thể nhấn nút 'Xuất báo cáo' (chuyển sang UC-ADM-09).</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Không có dữ liệu trong khoảng thời gian đã chọn — hệ thống hiển thị thông báo "Không có dữ liệu trong khoảng thời gian này".</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi tính toán thống kê — hiển thị thông báo lỗi hệ thống.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Biểu đồ và số liệu thống kê được hiển thị trực quan theo chu kỳ lựa chọn.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Số liệu thống kê không được cập nhật.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Chu kỳ báo cáo: Enum(Ngày/Tuần/Tháng/Quý/Năm/Tùy chọn).</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ADM-08: Lượt xử lý vi phạm được tính từ lần xuất báo cáo gần nhất.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ADM-008</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### **3.3.10.9 Đặc tả chức năng "Xuất Báo cáo" (PDF/Excel)**

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ADM-09</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xuất Báo cáo (PDF/Excel)</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép Admin xuất số liệu thống kê hiện tại ra tệp định dạng PDF hoặc Excel (XLSX).</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị viên (Admin)</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th>PRE-01: Admin đang ở màn hình Dashboard Thống kê (UC-ADM-08).</th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Admin nhấn nút 'Xuất báo cáo'.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th>1. Hệ thống hiển thị giao diện tùy chọn xuất báo cáo.<br />
2. Admin chọn định dạng xuất file (PDF hoặc Excel - XLSX).<br />
3. Admin nhấn 'Xác nhận xuất'.<br />
4. Hệ thống khởi tạo và tạo tệp báo cáo tương ứng với số liệu và khoảng thời gian hiện tại.<br />
5. Tệp được tự động tải về thiết bị và hệ thống hiển thị thông báo "Xuất báo cáo thành công".</th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th>A1: Admin nhấn nút 'Hủy' — đóng thao tác và quay về màn hình Dashboard Thống kê mà không xuất tệp.</th>
</tr>
<tr class="odd">
<th><strong>Luồng ngoại lệ</strong></th>
<th>E1: Lỗi trong quá trình kết xuất dữ liệu hoặc tạo tệp — hiển thị thông báo "Xuất báo cáo thất bại, vui lòng thử lại".</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Tệp báo cáo được tải về thiết bị thành công.</th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Không có tệp báo cáo nào được xuất.</th>
</tr>
<tr class="header">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Định dạng file: Enum(PDF/Excel - XLSX).</th>
</tr>
<tr class="odd">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ADM-09: Tệp báo cáo chứa đầy đủ thông tin header tiêu đề, thời gian xuất, người xuất và số liệu thống kê chi tiết theo chu kỳ đang chọn.</th>
</tr>
<tr class="header">
<th><strong>Quan hệ use-case</strong></th>
<th>Extended by UC-ADM-08.</th>
</tr>
<tr class="odd">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>FR-ADM-009</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

##### **3.3.10.10 Đặc tả “Xử lý yêu cầu xác minh doanh nghiệp”**

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Mã use-case</strong></th>
<th>UC-ORG-11</th>
</tr>
<tr class="odd">
<th><strong>Tên use-case</strong></th>
<th>Xử lý yêu cầu xác minh trang doanh nghiệp</th>
</tr>
<tr class="header">
<th><strong>Mục tiêu</strong></th>
<th>Cho phép quản trị viên xem xét hồ sơ xác minh, phê duyệt hoặc từ chối yêu cầu và cập nhật trạng thái xác minh của trang doanh nghiệp.</th>
</tr>
<tr class="odd">
<th><strong>Actor chính</strong></th>
<th>Quản trị viên</th>
</tr>
<tr class="header">
<th><strong>Actor hỗ trợ</strong></th>
<th>Không có trong luồng xét duyệt. Quản trị trang doanh nghiệp là người gửi yêu cầu và nhận kết quả xử lý.</th>
</tr>
<tr class="odd">
<th><strong>Tiền điều kiện</strong></th>
<th><p>PRE-01: Quản trị viên đã đăng nhập và được cấp quyền xử lý yêu cầu xác minh doanh nghiệp.</p>
<p>PRE-02: Có yêu cầu Chờ xét duyệt được tạo từ UC-ORG-06; hồ sơ và trang liên quan còn tồn tại.</p></th>
</tr>
<tr class="header">
<th><strong>Sự kiện kích hoạt</strong></th>
<th>Quản trị viên mở một yêu cầu trong danh sách yêu cầu xác minh trang doanh nghiệp.</th>
</tr>
<tr class="odd">
<th><strong>Luồng chính</strong></th>
<th><p>1. Hệ thống kiểm tra quyền xử lý và hiển thị hồ sơ: thông tin doanh nghiệp, trang liên quan, người gửi, minh chứng, thời điểm và lịch sử yêu cầu.</p>
<p>2. Quản trị viên xem thông tin, mở các minh chứng được cấp quyền và đối chiếu với thông tin trang theo tiêu chí xác minh của hệ thống.</p>
<p>3. Khi hồ sơ đáp ứng tiêu chí, quản trị viên chọn Phê duyệt và nhập ghi chú xử lý nếu cần.</p>
<p>4. Hệ thống hiển thị quyết định dự kiến; quản trị viên xác nhận phê duyệt.</p>
<p>5. Hệ thống kiểm tra lại quyền, trạng thái Chờ xét duyệt và tình trạng hoạt động của trang; lưu quyết định, người xử lý và thời điểm, đồng thời chuyển yêu cầu sang Đã phê duyệt và trang sang Đã xác minh.</p>
<p>6. Hệ thống ghi lịch sử xử lý, hiển thị kết quả và gửi thông báo cho quản trị trang đã gửi yêu cầu.</p></th>
</tr>
<tr class="header">
<th><strong>Luồng thay thế</strong></th>
<th><p>A1 — Tại bước 3, hồ sơ không đáp ứng tiêu chí: quản trị viên chọn Từ chối và nhập lý do bắt buộc. Sau khi xác nhận, hệ thống kiểm tra lại quyền và trạng thái, lưu yêu cầu Đã từ chối, giữ trang ở trạng thái Chưa xác minh, ghi lịch sử và thông báo lý do cho người gửi.</p>
<p>A2 — Chưa đủ căn cứ để ra quyết định: quản trị viên đóng hồ sơ; yêu cầu giữ trạng thái Chờ xét duyệt.</p>
<p>A3 — Hủy tại màn hình xác nhận: không lưu quyết định.</p></th>
</tr>
</thead>
<tbody>
</tbody>
</table>

<table>
<colgroup>
<col style="width: 28%" />
<col style="width: 71%" />
</colgroup>
<thead>
<tr class="header">
<th><strong>Luồng ngoại lệ</strong></th>
<th><p>E1 — Không có quyền xử lý: không cho xem minh chứng hoặc lưu quyết định.</p>
<p>E2 — Yêu cầu đã được xử lý bởi người khác: thông báo trạng thái mới, không ghi đè quyết định.</p>
<p>E3 — Trang đã ngừng hoạt động hoặc không còn đủ điều kiện: chặn phê duyệt và yêu cầu kiểm tra lại.</p>
<p>E4 — Thiếu lý do từ chối hoặc không tải được minh chứng: yêu cầu bổ sung lý do hoặc tải lại; không phê duyệt khi chưa kiểm tra đủ hồ sơ.</p>
<p>E5 — Lưu thất bại: không cập nhật một phần quyết định và trạng thái trang. Nếu chỉ gửi thông báo thất bại sau khi lưu, giữ kết quả đã lưu và ghi nhận để gửi lại thông báo.</p></th>
</tr>
<tr class="odd">
<th><strong>Hậu điều kiện thành công</strong></th>
<th>Yêu cầu có quyết định cuối cùng, người xử lý, thời điểm và lịch sử. Phê duyệt thì trang được xác minh; từ chối thì trang chưa được xác minh và người gửi có thể biết lý do.</th>
</tr>
<tr class="header">
<th><strong>Hậu điều kiện thất bại / hủy</strong></th>
<th>Khi hủy hoặc kiểm tra/lưu thất bại, không ghi nhận quyết định mới và không thay đổi trạng thái xác minh. Nếu có quyết định được người khác lưu trước đó, giữ nguyên quyết định đó.</th>
</tr>
<tr class="odd">
<th><strong>Dữ liệu và ràng buộc</strong></th>
<th>Dữ liệu gồm mã yêu cầu, mã trang, hồ sơ minh chứng, quyết định, lý do từ chối, ghi chú nội bộ, người xử lý và thời điểm. Lý do từ chối được gửi cho người yêu cầu; ghi chú nội bộ chỉ dành cho người có quyền. Hồ sơ minh chứng không công khai trên trang.</th>
</tr>
<tr class="header">
<th><strong>Quy tắc nghiệp vụ</strong></th>
<th>BR-ORG-11: Chỉ xử lý yêu cầu đang Chờ xét duyệt. Phê duyệt phải cập nhật đồng thời yêu cầu và trạng thái xác minh của trang; từ chối bắt buộc có lý do. Mọi quyết định phải được ghi lịch sử, không cho sửa đè qua thao tác xét duyệt thông thường. Xác minh không tự cấp thêm quyền quản trị trang cho người gửi.</th>
</tr>
<tr class="odd">
<th><strong>Quan hệ use-case</strong></th>
<th>Tiếp nhận yêu cầu do UC-ORG-06 tạo. Không có quan hệ include hoặc extend trực tiếp; gửi yêu cầu và xét duyệt là hai quy trình độc lập.</th>
</tr>
<tr class="header">
<th><strong>Yêu cầu chức năng liên quan</strong></th>
<th>Xử lý yêu cầu xác minh trang doanh nghiệp (yêu cầu bổ sung; chưa gán mã FR).</th>
</tr>
</thead>
<tbody>
</tbody>
</table>

### 4. Các yêu cầu phi chức năng

> ● **Tính nhất quán dữ liệu (Data Consistency):** Đảm bảo tính nhất quán trên hệ thống phân tán; ưu tiên Eventual Consistency thông qua Message Broker và áp dụng Saga Pattern cho các giao dịch phức tạp.
>
> ● **Giao tiếp liên dịch vụ:** Kết hợp linh hoạt giao tiếp đồng bộ (ưu tiên độ trễ thấp) và bất đồng bộ (tăng tính độc lập).
>
> ● **Khả năng chịu lỗi (Fault Tolerance):** Ngăn chặn lỗi dây chuyền bằng cách áp dụng các pattern như Circuit Breaker và Fallback.
>
> ● **Bảo mật & API Gateway:** Kiểm soát lưu lượng tập trung, chống DDoS, và xác thực request trước khi định tuyến vào các services.
>
> ● **Khả năng mở rộng:** Kiến trúc Microservices cho phép mở rộng độc lập các dịch vụ có tải cao như Newsfeed, Tìm kiếm và Notification.

##### 
