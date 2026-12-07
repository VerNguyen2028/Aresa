Trong luồn đăng nhập này, Redis lưu trữ hai nhóm dữ liệu chính, tương ứng với 2 luồng OIDC BFF (tức có Backend tham gia, ngoài Client and Google Server).
## 1. Giao dịch ghi nhận sự đăng nhập tạm (Được quản lý bởi RedisOAuth2AuthorizationRequestRepository.java)
    - Key: oidc:auth-tx:<txId>: 32 Bytes ngẫu nhiên Base64URL, được gắn trong cookie OIDC_AUTH_TX
    - TTL: 300s
    - Type: String
    Một số thuộc tính quan trọng:
    - state + key: chống Login CSRF
    - code_verifier: cho phép Keycloak có thể đối chiếu
    - nonce: chống replay id_token
    - 
    
    # Giải thích lý do cần các trường đó:
### 1.1 state: Ép nạn nhân truy cập vào tài khoản của kẻ tấn công
    - Kẻ tấn công lấy được Keycloak redirect từ Google Server, rồi thực hiện các thao tác sao cho người bị tấn công thực hiện redirect đó.
    - Nếu bên Backend không kiểm tra state (tức kiểm tra chính người dùng đã thực hiện luông đăng nhập đó) thì người dùng có thể đang đăng nhập với tài khoản của kẻ tấn công.
    - Đối chiếu trường state trong trình duyệt với cookie OIDC_AUTH_TX mà không chỉ đối chiếu giá trị state đã tồn tại trên Redis.
    - Bởi vì cookie chỉ tồn tại trên trình duyệt của kẻ tấn công nên điều này có thể ngăn chặn khả năng bị tấn công.

### 1.2 code_verifier: Cướp tài khoản của nạn nhân mà không cần biết client_secret.
    - Nạn nhân đăng nhập Google -> Keycloak redirect trình duyệt về /login/oauth2/code/keycloak?code=AUTHORIZATION_CODE&kc_state=State1.
    - Kẻ tấn công lấy được AUTHORIZATION_CODE bằng cách nào đó như browser extension, proxy/log, lịch sử trình duyệt hay Referer.
    - Kẻ tấn công đăng nhập bằng tài khoản của chính hắn để ghi nhận giao dịch vào Redis và có OIDC_AUTH_TX hợp lệ. Sau khi Google gửi trả về Keycloak redirect, kẻ tấn công chèn mã authorization code của hắn để trình duyệt nạn nhân đăng nhập vào tài khoản của chính hắn. 
    - Việc kiểm tra code_verifier được thực hiện ở Keycloak. Kẻ tấn công không thể thay đổi code_verifier ánh xạ với authorization_code cỉa chính hắn.

### 1.3 attribute.nonce: Tấn công Replay/ Đánh tráo id_token.
    Mục tiêu: Tái sử dụng một id_token hợp lệ cũ để giả mạo danh tính trong một phiên đăng nhập mới.
    Cách kẻ tấn công thực hiện:
    - Kẻ tấn công lấy được một id_token cũ của nạn nhân, mà vẫn còn thời gian sử dụng hợp lệ.

### 1.4 Không dùng GETDEL nguyên tử & Không tách khỏi Session chính -> Race Condition Replay & Session Flooding DoS
    - Race Condition: Trong trường hợp có nhiều Pod của IAM Service. Giả sử khi có 2 pod, thì trong trường hợp cả 2 pod đọc được callback hợp lệ trước khi xóa thì nó sẽ gửi cả authorization_code tận 2 lần cho Keycloak. Điều này có thể bị chặn, gây ra các ngoại lệ không được kiểm soát.
    

    
## 2. Phiên đăng nhập và OAuth2Token
Được quản lý tự động bởi Spring Session Data Redis (application.yaml) kết hợp với HttpSessionOAuth2AuthorizedClientRepository
    - Key: oidc-bff:session:sessions:<sessionId> : sessionId nằm trong cookie APP_SESSION với cờ HttpOnly (chống đọc từ trình duyệt).
    - Type: Hash
    - TTL: 30m
    Các trường chính trong Hash:
    - sessionAttr:SPRING_SECURITY_CONTEXT
    - sessionAttr: AUTHORIZED_CLIENTS: chứa access_token và refresh id_token

### 2.1 Lý do lựa chọn Redis Hash
    - Thu hồi tức thì
    - Mở rộng ngang
    - Cập nhật từng phần

---
1. Kiểm tra state cho id_token tại Backend Redis
2. Thực hiện các bài kiểm thử
