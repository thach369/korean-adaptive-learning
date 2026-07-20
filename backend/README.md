# Korean Adaptive Learning Backend

Spring Boot backend skeleton cho Korean Adaptive Learning Platform.

## Công nghệ

- Java 21
- Spring Boot 3
- Spring Web
- Spring Data JPA
- PostgreSQL
- Flyway
- Spring Security + JWT
- Validation
- Lombok
- springdoc-openapi / Swagger UI
- JUnit 5, Mockito, Spring Boot Test

## Yêu cầu môi trường

- JDK 21 trở lên
- Maven 3.9 trở lên
- PostgreSQL

## Biến môi trường

| Biến | Giá trị mặc định | Ý nghĩa |
|---|---|---|
| `KAL_DB_URL` | `jdbc:postgresql://localhost:15432/korean_learning` | JDBC URL |
| `KAL_DB_USERNAME` | `postgres` | Tài khoản PostgreSQL |
| `KAL_DB_PASSWORD` | `postgres` | Mật khẩu PostgreSQL |
| `SERVER_PORT` | `8080` | Cổng backend |

PowerShell:

```powershell
$env:KAL_DB_URL="jdbc:postgresql://localhost:15432/korean_learning"
$env:KAL_DB_USERNAME="postgres"
$env:KAL_DB_PASSWORD="postgres"
```

## Chạy backend

Từ thư mục `backend`:

```powershell
mvn spring-boot:run
```

Backend cần kết nối được PostgreSQL khi khởi động vì JPA và Flyway đang được bật.

## Chạy test

```powershell
mvn test
```

## API lộ trình TOPIK MVP

Các API dưới đây yêu cầu JWT của tài khoản `STUDENT` hoặc `ADMIN`:

| Method | Endpoint | Mục đích |
|---|---|---|
| `GET` | `/api/v1/learning/me/level` | Kiểm tra người học đã chọn trình độ chưa |
| `PUT` | `/api/v1/learning/me/level` | Chọn trình độ; MVP chỉ kích hoạt `TOPIK_1` |
| `GET` | `/api/v1/learning/me/roadmap` | Lấy khóa học, chương, trạng thái bài và tiến độ |
| `GET` | `/api/v1/learning/me/lessons/{lessonId}` | Lấy bài được phép truy cập |
| `POST` | `/api/v1/learning/me/lessons/{lessonId}/start` | Bắt đầu hoặc tiếp tục bài |
| `PUT` | `/api/v1/learning/me/lessons/{lessonId}/progress` | Lưu bước hiện tại và kết quả tạm |
| `POST` | `/api/v1/learning/me/lessons/{lessonId}/complete` | Hoàn thành bài và lưu kết quả cuối |

Migration V13 tạo dữ liệu Khóa học ban đầu; migration V14 tách Khóa học khỏi Lộ trình, mở miễn phí toàn bộ năm bài của Chương 1 theo thứ tự prerequisite và thêm metadata Premium cho Chương 2–3.

Migration V18 bổ sung lesson engine theo dữ liệu với `lesson_steps` và `user_lesson_step_progress`. Bài 1 có 9 bước từ giới thiệu đến tổng kết; API lesson trả nội dung step, còn API progress lưu step hiện tại, câu trả lời và trạng thái hoàn thành từng step. Course progress vẫn độc lập với Roadmap progress.

## API lộ trình ôn tập TOPIK I trong 7 ngày

Tiến độ lộ trình ôn tập được lưu độc lập với `user_lesson_progress` của Khóa học.

| Method | Endpoint | Mục đích |
|---|---|---|
| `GET` | `/api/v1/roadmaps/topik-i-7-day` | Xem giới thiệu và tiến độ nếu đã bắt đầu |
| `POST` | `/api/v1/roadmaps/topik-i-7-day/start` | Bắt đầu lộ trình, thao tác có tính idempotent |
| `GET` | `/api/v1/roadmaps/me/current` | Xem lộ trình hiện tại |
| `GET` | `/api/v1/roadmaps/me/days/{dayNumber}` | Mở ngày đã được phép truy cập |
| `POST` | `/api/v1/roadmaps/me/days/{dayNumber}/start` | Bắt đầu hoặc tiếp tục một ngày |
| `POST` | `/api/v1/roadmaps/me/days/{dayNumber}/complete` | Hoàn thành ngày và mở khóa ngày kế tiếp |
| `GET` | `/api/v1/roadmaps/me/days/{dayNumber}/questions` | Lấy câu hỏi mà không trả trước đáp án đúng |
| `POST` | `/api/v1/roadmaps/me/days/{dayNumber}/answers` | Gửi đáp án luyện tập và nhận phản hồi |
| `POST` | `/api/v1/roadmaps/me/mini-test/submit` | Nộp đủ Mini Test và nhận điểm nghe/đọc |
| `GET` | `/api/v1/roadmaps/me/mini-test/result` | Lấy kết quả Mini Test đã lưu của người học |

Migration `V15__create_seven_day_roadmap_tables.sql` tạo một template miễn phí gồm 7 ngày và 9 nhiệm vụ demo. Backend trả `403 Forbidden` nếu truy cập ngày chưa được mở khóa.

Migration V16 tạo question engine dùng chung và 40 câu demo tự biên soạn. Ngày 6 ưu tiên câu từng sai, nếu không có sẽ dùng bộ câu hỏi hỗn hợp dự phòng. Mini Test gồm đúng 5 câu nghe và 5 câu đọc, chỉ trả lời giải sau khi nộp đủ bài.

Migration V17 cho phép Error Notebook nhận nguồn `ROADMAP` và phân loại thêm lỗi nghe/đọc. Mỗi đáp án sai trong lộ trình được ghi vào Error Notebook; sau khi nộp Mini Test, Recommendation Engine tự làm mới kế hoạch từ các lỗi đang cần ôn.

Migration V19 bổ sung hệ thống tổng hợp năng lực Nghe, Nói, Đọc, Viết, Từ vựng, Ngữ pháp và Phát âm. Migration V20 kết nối Recommendation với Smart Review và quy tắc cần hai lượt ôn đúng để xử lý một lỗi. Migration V21 cho phép lỗi phát sinh trong lesson engine dùng nguồn `LESSON` và liên kết trở lại bài học.

Health controller test là web-slice test và không yêu cầu PostgreSQL.

## Endpoint hiện có

- Health check: `GET http://localhost:8080/api/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Cấu trúc package

Base package: `com.koreanlearning`

- `common`
- `config`
- `user`
- `goal`
- `skill`
- `lesson`
- `question`
- `quiz`
- `learnerprofile`
- `errornotebook`
- `recommendation`
- `review`
- `writing`
- `dashboard`
- `ai`

Các module MVP, JWT và vòng lặp học thích nghi đã được triển khai. AI Writing hiện vẫn dùng mock service; chưa tích hợp LLM thật.
