# Aresa: sơ đồ code của fe-service và net-service

Sơ đồ lớp (UML class) cho từng service, dựng trực tiếp từ mã nguồn Java/Spring Boot trong `services/`. Mỗi service được tách theo tầng để dễ đọc: controller và service, repository, mô hình dữ liệu, và messaging.

[Tổng quan](#tong-quan) [fe-service](#fe) [net-service](#net) [Ghi chú](#ghi-chu)

## Hai service giao tiếp thế nào

Cả hai cùng một khung: `controller → service → repository → entity`, cộng bảng outbox để phát sự kiện qua RabbitMQ. Hai chiều trao đổi: REST đồng bộ từ FE sang NET để hỏi quan hệ, và sự kiện bất đồng bộ qua exchange `domain.events.v1`.

```mermaid
classDiagram
direction LR
class NetworkQueryController_NET {
  <<RestController>>
  +relationships() POST /network/relationships/batch
  +relationship() GET /network/userId/relationship
}
class NetworkClientService_FE {
  <<Service>>
  +getRelationship()
  +getRelationships()
}
class OutboxWriter_NET {
  +append(ConnectionAccepted)
}
class OutboxWriter_FE {
  +append(PostRemoved)
}
class Exchange {
  <<TopicExchange>>
  domain.events.v1
}
class NetworkEventConsumer_FE {
  <<RabbitListener fe.events.v1>>
  +onEvent(body)
}
NetworkClientService_FE --> NetworkQueryController_NET : REST, timeout 200/300ms, retry
OutboxWriter_NET ..> Exchange : network.connection.accepted.v1
OutboxWriter_FE ..> Exchange : feed.post.removed.v1
Exchange ..> NetworkEventConsumer_FE : binding cả hai route
  
```

Sơ đồ này chỉ nêu các điểm tiếp xúc giữa hai service; chi tiết từng lớp nằm ở hai phần dưới. Hậu tố \_FE và \_NET chỉ để phân biệt nơi lớp thuộc về, tên thật là `NetworkQueryController`, `NetworkClientService`, `OutboxWriter`, `NetworkEventConsumer`.

services/fe-service · port 8084 · package com.aresa

## fe-service (bài đăng, bảng tin, tương tác)

Quản lý bài đăng, repost, bình luận, reaction, lưu và ẩn bài, và bảng tin phân trang theo cursor. Quyền xem bài phụ thuộc quan hệ kết nối nên service gọi sang net-service.

**Controller**PostController, FeedController, EngagementController

**Service**PostService, CommentService, EngagementService, FeedService, PostAccessService, NetworkClientService, PublishingGuard, OutboxWriter, RabbitOutboxRelay

**Dữ liệu**PostgreSQL `fedb`, 9 repository, 11 entity và enum

### FE-1. Controller và Service

```mermaid
classDiagram
direction LR
class PostController {
  <<RestController /api/v1/posts>>
  +create() POST
  +repost() POST id/reposts
  +get() GET id
  +update() PATCH id
  +delete() DELETE id
}
class FeedController {
  <<RestController /api/v1>>
  +scroll() GET feed/scroll
  +feed() GET feed
}
class EngagementController {
  <<RestController /api/v1>>
  +reaction() PUT posts/id/reaction
  +removeReaction() DELETE
  +save() PUT me/saved-posts/id
  +savedPosts() GET me/saved-posts
  +unsave() DELETE
  +hide() PUT me/hidden-posts/id
  +comment() POST posts/id/comments
  +comments() GET
  +updateComment() PATCH comments/id
  +deleteComment() DELETE
}
class PostService {
  <<Service>>
  +create(userId, CreatePostRequest) PostResponse
  +get(userId, postId) PostResponse
  +repost(userId, sourcePostId, CreateRepostRequest) PostResponse
  +update(...) PostResponse
  +delete(...) void
  -replay(existing, hash) PostResponse
  -findPost(...) Post
}
class CommentService {
  <<Service>>
  +create(...) Comment
  +getComments(userId, postId) List~Comment~
  +update(userId, commentId, UpdateCommentRequest) Comment
  +delete(...) void
}
class EngagementService {
  <<Service>>
  +react(...) ReactionResponse
  +removeReaction(...) void
  +savePost(...) SavedStateResponse
  +unsavePost(...) SavedStateResponse
  +hidePost(...) HiddenPost
  +getSavedPosts(userId, cursor, size) SavedPostPageResponse
  -reactionCounts(postId) Map
}
class FeedService {
  <<Service>>
  +getFeed(userId) List~PostResponse~
  +getFeedPage(userId, cursor, size) FeedPageResponse
}
class PostAccessService {
  <<Service>>
  +assertCanView(viewerId, postId) Post
  +assertCanInteract(viewerId, postId) Post
  +canView(viewerId, postId) boolean
  -assertCanViewRecursive(...) Post
}
class NetworkClientService {
  <<Service>>
  -RestClient client
  +getRelationship(currentUserId, targetUserId) RelationshipResponse
  +getRelationships(...) Map~String,RelationshipResponse~
  -withRetry(Supplier) T
  -isUnavailable(ex) boolean
}
class PublishingGuard {
  <<Component>>
  -boolean bypass
  +beforePublish() void
}
class OutboxWriter {
  <<Component, Tx MANDATORY>>
  +append(type, route, aggregateId, payload) void
}
PostController --> PostService
FeedController --> FeedService
EngagementController --> EngagementService
EngagementController --> CommentService
PostService --> PostAccessService
PostService --> PublishingGuard
PostService --> OutboxWriter
CommentService --> PostAccessService
EngagementService --> PostAccessService
EngagementService --> NetworkClientService
FeedService --> PostAccessService
FeedService --> NetworkClientService
PostAccessService --> NetworkClientService
  
```

`PostAccessService` là điểm kiểm tra quyền xem và tương tác dùng chung cho cả bốn service nghiệp vụ. Chỉ `PostService` ghi outbox (sự kiện PostRemoved) và đi qua `PublishingGuard`.

### FE-2. Service và Repository

```mermaid
classDiagram
direction LR
class PostService
class CommentService
class EngagementService
class FeedService
class PostAccessService
class NetworkEventConsumer
class OutboxWriter
class RabbitOutboxRelay
class PostRepository { <<JpaRepository>> }
class PostAudienceRepository {
  <<JpaRepository>>
  +findByPostId(postId) Optional
  +deleteByPostId(postId) void
}
class RepostReferenceRepository {
  <<JpaRepository>>
  +findByRepostPostId(id) Optional
}
class CommentRepository { <<JpaRepository>> }
class ReactionRepository {
  <<JpaRepository>>
  +countByPostIdAndReactionType(postId, type) long
}
class SavedPostRepository { <<JpaRepository>> }
class HiddenPostRepository { <<JpaRepository>> }
class OutboxEventRepository { <<JpaRepository>> }
class ProcessedEventRepository { <<JpaRepository>> }
PostService --> PostRepository
PostService --> PostAudienceRepository
PostService --> RepostReferenceRepository
CommentService --> CommentRepository
CommentService --> PostRepository
EngagementService --> PostRepository
EngagementService --> ReactionRepository
EngagementService --> SavedPostRepository
EngagementService --> HiddenPostRepository
EngagementService --> PostAudienceRepository
EngagementService --> RepostReferenceRepository
FeedService --> PostRepository
FeedService --> PostAudienceRepository
FeedService --> HiddenPostRepository
FeedService --> RepostReferenceRepository
PostAccessService --> PostRepository
PostAccessService --> PostAudienceRepository
PostAccessService --> RepostReferenceRepository
OutboxWriter --> OutboxEventRepository
NetworkEventConsumer --> ProcessedEventRepository
RabbitOutboxRelay ..> OutboxEventRepository : đọc qua JdbcTemplate
  
```

Mỗi service chỉ phụ thuộc repository qua constructor injection. `RabbitOutboxRelay` không dùng repository mà truy vấn bảng outbox bằng SQL trực tiếp để giành lease theo lô.

### FE-3. Mô hình dữ liệu (entity và enum)

```mermaid
classDiagram
direction LR
class Post {
  <<Entity>>
  -String id
  -String authorId
  -String body
  -PostState state
  -boolean edited
  -Long version
  -String clientOperationId
  -String requestHash
  -LocalDateTime publishedAt
  -LocalDateTime createdAt
  -LocalDateTime updatedAt
}
class PostAudience {
  <<Entity>>
  -String id
  -String postId
  -AudienceType audienceType
}
class RepostReference {
  <<Entity>>
  -String id
  -String repostPostId
  -String sourcePostId
}
class Comment {
  <<Entity>>
  -String id
  -String postId
  -String parentId
  -String authorId
  -String body
  -CommentState state
  -Long version
  -String clientOperationId
  -String requestHash
}
class Reaction {
  <<Entity>>
  -String id
  -String postId
  -String userId
  -ReactionType reactionType
  -LocalDateTime updatedAt
}
class SavedPost {
  <<Entity>>
  -String id
  -String userId
  -String postId
  -LocalDateTime createdAt
}
class HiddenPost {
  <<Entity>>
  -String id
  -String userId
  -String postId
  -String reason
  -LocalDateTime createdAt
}
class OutboxEvent {
  <<Entity outbox_events>>
  -String id
  -String routingKey
  -String envelope
  -Instant occurredAt
  -Instant leaseUntil
  -Instant sentAt
  -int attempts
}
class ProcessedEvent {
  <<Entity processed_events>>
  -String eventId
  -String eventType
  -Instant processedAt
}
class PostState { <<enum>> DRAFT PUBLISHED REMOVED }
class AudienceType { <<enum>> PUBLIC CONNECTIONS SELF }
class CommentState { <<enum>> ACTIVE REMOVED }
class ReactionType { <<enum>> LIKE CELEBRATE SUPPORT LOVE INSIGHTFUL }
Post "1" --> "1" PostAudience : postId
Post "1" --> "0..*" Comment : postId
Post "1" --> "0..*" Reaction : postId
Post "1" --> "0..*" SavedPost : postId
Post "1" --> "0..*" HiddenPost : postId
Post "1" --> "0..1" RepostReference : repostPostId
RepostReference "0..*" --> "1" Post : sourcePostId
Comment "0..1" --> "0..*" Comment : parentId
Post --> PostState
PostAudience --> AudienceType
Comment --> CommentState
Reaction --> ReactionType
  
```

Các quan hệ giữa entity là khóa logic theo `postId` (kiểu String), không khai báo `@ManyToOne` JPA. `Post` và `Comment` có `clientOperationId` và `requestHash` để tạo mới idempotent.

### FE-4. Messaging, Outbox và cấu hình

```mermaid
classDiagram
direction LR
class RabbitConfig {
  <<Configuration>>
  +String DOMAIN_EXCHANGE
  +String FE_QUEUE
  +String ROUTE_CONNECTION_ACCEPTED
  +String ROUTE_POST_REMOVED
  +domainExchange() TopicExchange
  +feQueue() Queue
  +feConnectionAcceptedBinding() Binding
  +fePostRemovedBinding() Binding
}
class NetworkEventConsumer {
  <<Component, app.consumer.enabled>>
  -Set SUPPORTED
  +onEvent(String body) void
}
class RabbitOutboxRelay {
  <<Component>>
  -JdbcTemplate jdbc
  -RabbitTemplate rabbit
  -TransactionTemplate transaction
  +relay() void
}
class BatchItem {
  <<record>>
  id
  route
  envelope
}
class OutboxWriter {
  +append(type, route, aggregateId, payload) void
}
class OutboxEventRepository
class ProcessedEventRepository
class OutboxEvent
class ProcessedEvent
class PostService
OutboxWriter --> OutboxEventRepository
OutboxEventRepository ..> OutboxEvent
PostService --> OutboxWriter : PostRemoved
RabbitOutboxRelay --> BatchItem
RabbitOutboxRelay ..> OutboxEvent : lease, publish, sentAt
RabbitOutboxRelay ..> RabbitConfig : DOMAIN_EXCHANGE
NetworkEventConsumer ..> RabbitConfig : FE_QUEUE
NetworkEventConsumer --> ProcessedEventRepository : khử trùng eventId
ProcessedEventRepository ..> ProcessedEvent
  
```

Gửi: `PostService.delete` ghi outbox cùng transaction, `relay()` chạy mỗi 5 giây (`app.outbox.poll-ms`) để đẩy lên exchange. Nhận: consumer chấp nhận `ConnectionAccepted` và `PostRemoved`, bỏ qua eventId đã xử lý, từ chối không requeue (DLQ) khi envelope hỏng. Cả hai mặc định tắt bằng cờ cấu hình.

### Lớp hỗ trợ

| Gói | Lớp | Vai trò |
| --- | --- | --- |
| `common` | `ApiResponse<T>` | Vỏ phản hồi chuẩn, `ok()` và `created()` |
| `common` | `Cursor` | `encode(createdAt, id)` và `decode(raw)` cho phân trang cursor |
| `common` | `Idempotency` | `resolveKey(header, body)`, `hash(parts...)`, giới hạn khóa 128 ký tự |
| `exception` | BadRequest, Conflict, Forbidden, IdempotencyConflict, ResourceNotFound, ServiceUnavailable | Lỗi nghiệp vụ, `GlobalExceptionHandler` ánh xạ sang HTTP, gồm cả lỗi khóa lạc quan và vi phạm ràng buộc DB |
| `dto` | CreatePostRequest, UpdatePostRequest, CreateRepostRequest, CreateCommentRequest, UpdateCommentRequest, ReactionRequest, PostResponse, ReactionResponse, FeedPageResponse, SavedPost\*, SavedStateResponse, RelationshipResponse, BatchRelationship\*, NetEnvelope | Đối tượng vào ra của API và của lời gọi sang net-service |

services/net-service · port 8080 · package com.aresa

## net-service (kết nối, theo dõi, gợi ý)

Quản lý lời mời kết nối, kết nối hai chiều, theo dõi người dùng và công ty, chặn, gợi ý kết nối, và các truy vấn quan hệ mà fe-service gọi tới. Khóa theo cặp người dùng chống tranh chấp khi hai người cùng thao tác.

**Controller**ConnectionController, FollowController, MeController, NetworkQueryController

**Service**InvitationService, ConnectionService, FollowService, NetworkQueryService, SuggestionService, IdempotencyService, InvitationPairLockService, OutboxWriter, RabbitOutboxRelay

**Dữ liệu**7 repository, 8 entity, 4 enum

### NET-1. Controller và Service

```mermaid
classDiagram
direction LR
class ConnectionController {
  <<RestController /api/v1/connections>>
  +create() POST invitations
  +accept() POST
  +reject() POST
  +withdraw() POST
  +received() GET invitations/received
  +sent() GET invitations/sent
  +page() GET page
  +list() GET
  +remove() DELETE id
}
class FollowController {
  <<RestController /api/v1/follows>>
  +follow() PUT type/targetId
  +unfollow() DELETE type/targetId
}
class MeController {
  <<RestController /api/v1/me>>
  +invitations() GET connection-invitations
  +connections() GET connections
  +hideSuggestion() PUT hidden-suggestions/userId
}
class NetworkQueryController {
  <<RestController /api/v1/network>>
  +suggestions() GET
  +relationships() POST relationships/batch
  +mutual() GET userId/mutual
  +stats() GET userId/stats
  +relationship() GET userId/relationship
}
class InvitationService {
  <<Service>>
  +create(senderId, CreateInvitationRequest) InvitationResponse
  +accept(actor, invitationId, expectedVersion) InvitationResponse
  +reject(actor, invitationId, expectedVersion) InvitationResponse
  +withdraw(actor, invitationId, expectedVersion) InvitationResponse
  +received(userId) List
  +sent(userId) List
  +list(userId, direction, ...) InvitationPageResponse
  -loadAndLock(id, actor, recipient, ...) ConnectionInvitation
  -requirePending(row, expectedVersion) void
  -checkBlocked(a, b) void
}
class ConnectionService {
  <<Service>>
  -EntityManager entityManager
  +getConnections(...) List~Connection~
  +getConnectionsPage(userId, page, size) Page~Connection~
  +getConnectionsByCursor(userId, cursor, size) ConnectionPageResponse
  +removeConnection(...) void
}
class FollowService {
  <<Service>>
  +follow(...) FollowEdge
  +unfollow(...) void
  +state(currentUserId, targetType, targetId) FollowStateResponse
}
class NetworkQueryService {
  <<Service>>
  +connectionCount(currentUserId, targetUserId) long
  +mutualConnections(currentUserId, targetUserId) List~String~
  +relationships(...) List~RelationshipFact~
  +relationship(currentUserId, targetUserId) Map
  -relationshipFact(viewerId, targetId) RelationshipFact
  -checkNoBlock(a, b) void
}
class SuggestionService {
  <<Service>>
  +hide(userId, targetUserId, feedback) void
  +suggestions(userId, limit) List~SuggestionResponse~
  -other(Connection, viewer) String
}
class IdempotencyService {
  <<Service>>
  +execute(principalId, action, target, key, ...) T
}
class InvitationPairLockService {
  <<Service, Tx MANDATORY>>
  -JdbcTemplate jdbc
  +lock(a, b) void
  +lockCompanyFollow(followerId, companyId) void
  +bumpVersion(a, b) long
  +currentVersion(a, b) long
}
class OutboxWriter {
  <<Component, Tx MANDATORY>>
  +append(type, route, aggregateId, payload) void
}
ConnectionController --> InvitationService
ConnectionController --> ConnectionService
ConnectionController --> IdempotencyService
FollowController --> FollowService
FollowController --> IdempotencyService
MeController --> InvitationService
MeController --> ConnectionService
MeController --> SuggestionService
NetworkQueryController --> NetworkQueryService
InvitationService --> InvitationPairLockService
InvitationService --> OutboxWriter : ConnectionAccepted
ConnectionService --> InvitationPairLockService
FollowService --> InvitationPairLockService
NetworkQueryService --> InvitationPairLockService
  
```

Các thao tác ghi quan hệ đều đi qua `InvitationPairLockService` để khóa cặp (hoặc cặp người dùng và công ty). Chấp nhận lời mời là nơi duy nhất phát sự kiện (`ConnectionAccepted`). `IdempotencyService.execute` bọc các lời gọi POST và PUT từ controller.

### NET-2. Service và Repository

```mermaid
classDiagram
direction LR
class InvitationService
class ConnectionService
class FollowService
class NetworkQueryService
class SuggestionService
class IdempotencyService
class OutboxWriter
class ConnectionInvitationRepository {
  <<JpaRepository>>
  +countBySenderIdAndStatus(senderId, status) long
  +findBySenderIdOrderByCreatedAtDescIdDesc(id) List
  +findByReceiverIdOrderByCreatedAtDescIdDesc(id) List
}
class ConnectionRepository {
  <<JpaRepository>>
  +findPageByUser(userId, Pageable) Page~Connection~
}
class BlockEdgeRepository { <<JpaRepository>> }
class FollowEdgeRepository {
  <<JpaRepository>>
  +countByTargetTypeAndTargetId(type, targetId) long
}
class HiddenConnectionSuggestionRepository {
  <<JpaRepository>>
  +findByUserId(userId) List
}
class IdempotencyRecordRepository { <<JpaRepository>> }
class OutboxEventRepository { <<JpaRepository>> }
InvitationService --> ConnectionInvitationRepository
InvitationService --> ConnectionRepository
InvitationService --> BlockEdgeRepository
ConnectionService --> ConnectionRepository
FollowService --> FollowEdgeRepository
FollowService --> BlockEdgeRepository
NetworkQueryService --> ConnectionRepository
NetworkQueryService --> FollowEdgeRepository
NetworkQueryService --> BlockEdgeRepository
SuggestionService --> ConnectionRepository
SuggestionService --> BlockEdgeRepository
SuggestionService --> ConnectionInvitationRepository
SuggestionService --> HiddenConnectionSuggestionRepository
IdempotencyService --> IdempotencyRecordRepository
OutboxWriter --> OutboxEventRepository
  
```

`SuggestionService` còn dùng `JdbcTemplate` cho truy vấn gợi ý, và `InvitationPairLockService` dùng `JdbcTemplate` để khóa hàng trong bảng `connection_pairs`.

### NET-3. Mô hình dữ liệu (entity và enum)

```mermaid
classDiagram
direction LR
class ConnectionInvitation {
  <<Entity>>
  -String id
  -String senderId
  -String receiverId
  -String pairLowId
  -String pairHighId
  -String message
  -InvitationStatus status
  -Long version
  -LocalDateTime createdAt
  -LocalDateTime updatedAt
}
class Connection {
  <<Entity>>
  -String id
  -String userLowId
  -String userHighId
  -Long version
  -LocalDateTime createdAt
}
class ConnectionPair {
  <<Entity connection_pairs>>
  khóa theo cặp low, high
}
class FollowEdge {
  <<Entity>>
  -String id
  -String followerId
  -TargetType targetType
  -String targetId
  -LocalDateTime createdAt
}
class BlockEdge {
  <<Entity>>
  -String id
  -String blockerId
  -String blockedUserId
  -LocalDateTime createdAt
}
class HiddenConnectionSuggestion {
  <<Entity>>
  -String id
  -String userId
  -String targetUserId
  -String feedback
  -LocalDateTime createdAt
}
class IdempotencyRecord {
  <<Entity>>
  -String id
  -String principalId
  -String action
  -String target
  -String idempotencyKey
  -String requestHash
  -String responseJson
  -LocalDateTime createdAt
}
class OutboxEvent {
  <<Entity outbox_events>>
  -String id
  -String routingKey
  -String envelope
  -Instant occurredAt
  -Instant leaseUntil
  -Instant sentAt
  -int attempts
}
class InvitationStatus { <<enum>> PENDING ACCEPTED REJECTED WITHDRAWN }
class InvitationDirection { <<enum>> SENT RECEIVED }
class TargetType { <<enum>> USER COMPANY }
class CanonicalPair { <<record>> lowUserId highUserId }
class RelationshipFact { <<record DTO>> }
ConnectionInvitation --> InvitationStatus
FollowEdge --> TargetType
ConnectionInvitation ..> ConnectionPair : khóa cặp
Connection ..> ConnectionPair : khóa cặp
ConnectionInvitation "0..*" ..> "0..1" Connection : accept tạo ra
FollowEdge ..> BlockEdge : kiểm tra chặn
CanonicalPair ..> ConnectionPair
  
```

Cặp người dùng luôn được chuẩn hóa thành `(low, high)` theo thứ tự để một cặp chỉ có một bản ghi kết nối và một khóa. Tên cột đã xác nhận từ các trường entity; `ConnectionPair` chỉ là bảng khóa nên không có trường nghiệp vụ.

### NET-4. Outbox và cấu hình

```mermaid
classDiagram
direction LR
class RabbitConfig {
  <<Configuration>>
  +String DOMAIN_EXCHANGE
  +domainExchange() TopicExchange
}
class OutboxWriter {
  +append(type, route, aggregateId, payload) void
}
class RabbitOutboxRelay {
  <<Component>>
  -JdbcTemplate jdbc
  -RabbitTemplate rabbit
  -TransactionTemplate transaction
  +relay() void
}
class BatchItem {
  <<record>>
  id
  route
  envelope
}
class OutboxEventRepository
class OutboxEvent
class InvitationService
InvitationService --> OutboxWriter : accept
OutboxWriter --> OutboxEventRepository
OutboxEventRepository ..> OutboxEvent
RabbitOutboxRelay --> BatchItem
RabbitOutboxRelay ..> OutboxEvent : lease, publish, sentAt
RabbitOutboxRelay ..> RabbitConfig : DOMAIN_EXCHANGE
  
```

net-service chỉ phát sự kiện, không có consumer. Route phát ra: `network.connection.accepted.v1`. Cơ chế outbox giống fe-service.

### Lớp hỗ trợ

| Gói | Lớp | Vai trò |
| --- | --- | --- |
| `common` | `ApiResponse`, `Cursor`, `Idempotency` | Giống fe-service: vỏ phản hồi, cursor, khóa và băm idempotency |
| `exception` | BadRequest, Conflict, Forbidden, IdempotencyConflict, QuotaExceeded, ResourceNotFound | `QuotaExceededException` dành riêng cho giới hạn lời mời đang chờ; `GlobalExceptionHandler` ánh xạ sang HTTP |
| `dto` | CreateInvitationRequest, InvitationResponse, InvitationPageResponse, ConnectionResponse, ConnectionPageResponse, FollowStateResponse, HiddenSuggestionRequest, SuggestionResponse, BatchRelationshipRequest/Response, RelationshipFact, CanonicalPair | Đối tượng vào ra của API |

## Ghi chú về cách đọc và phạm vi

`+` là public, `-` là private. Mũi tên liền là phụ thuộc qua constructor, mũi tên đứt là phụ thuộc gián tiếp hoặc theo khóa logic. Tham số dài được rút gọn bằng `...`.

Sơ đồ dựa trên chữ ký phương thức, trường và phụ thuộc đã trích từ mã nguồn. Phần thân phương thức không được đọc kỹ từng dòng, nên các nhãn như "chỉ PostService ghi outbox" và "chỉ chấp nhận lời mời phát sự kiện" dựa trên các lời gọi `outbox.append` tìm thấy trong code. Thư mục `src/test` và `target` không được vẽ.