# 02. Kiến trúc hệ thống

## 1. Mục tiêu kiến trúc

Kiến trúc MVP cần:

- Hỗ trợ trọn vẹn vòng lặp học thích nghi.
- Dễ phát triển, demo, kiểm thử và triển khai bằng Docker Compose.
- Giữ ranh giới module rõ ràng nhưng không tạo microservices sớm.
- Cho phép thay Mock AI Service bằng LLM thật sau này.
- Cho phép bổ sung Spring Security + JWT mà không phải thay đổi nghiệp vụ lõi.

## 2. Kiểu kiến trúc

MVP sử dụng **modular monolith**:

- Frontend React là một ứng dụng riêng.
- Backend Spring Boot là một ứng dụng duy nhất, chia package/module theo nghiệp vụ.
- PostgreSQL là cơ sở dữ liệu duy nhất.
- Giao tiếp frontend–backend qua REST JSON.
- Flyway quản lý schema và seed data.

Modular monolith phù hợp với đồ án vì giảm chi phí vận hành nhưng vẫn thể hiện được thiết kế có ranh giới.

## 3. Sơ đồ mức cao

```text
React + Vite + Tailwind
          |
          | REST/JSON
          v
Spring Boot API
  ├── User & Goal
  ├── Skill Graph
  ├── Lesson
  ├── Question Bank
  ├── Adaptive Quiz
  ├── Learner Profile
  ├── Error Notebook
  ├── Recommendation
  ├── Smart Review
  ├── Writing Correction
  └── Dashboard
          |
          v
 PostgreSQL + Flyway

Writing Correction ──> Mock AI Service (internal interface)
```

## 4. Cấu trúc backend dự kiến

Mỗi module nên có các lớp theo trách nhiệm:

```text
com.koreanlearning
  ├── common
  ├── config
  ├── user
  ├── goal
  ├── skill
  ├── lesson
  ├── question
  ├── quiz
  ├── learnerprofile
  ├── errornotebook
  ├── recommendation
  ├── review
  ├── writing
  ├── dashboard
  └── ai
```

Trong từng module:

- `controller`: nhận request, validate dữ liệu cơ bản, trả DTO.
- `service`: điều phối use case và transaction.
- `domain` hoặc `entity`: entity JPA và quy tắc nghiệp vụ gần dữ liệu.
- `repository`: Spring Data JPA.
- `dto`: request/response, không trả entity trực tiếp.
- `mapper`: chuyển đổi entity và DTO khi cần.

Không bắt buộc tạo đủ thư mục nếu module nhỏ; quan trọng là không đặt toàn bộ nghiệp vụ trong controller.

## 5. Luồng nghiệp vụ cốt lõi

### 5.1. Luồng Adaptive Quiz

1. Frontend yêu cầu tạo quiz.
2. Quiz Service đọc Learning Goal, Learner Skill Profile và Skill Graph.
3. Candidate Selector tìm kỹ năng yếu/đến hạn và câu hỏi phù hợp.
4. Quiz Session được lưu ở trạng thái `IN_PROGRESS`.
5. Người học gửi câu trả lời và nộp bài.
6. Quiz Scoring chấm từng câu, tạo `SkillEvidence`.
7. Learner Profile Service cập nhật mastery và confidence trong cùng use case.
8. Error Notebook Service tạo hoặc gộp lỗi sai.
9. Recommendation Service tính lại các đề xuất.
10. API trả kết quả kèm thay đổi kỹ năng và hành động tiếp theo.

### 5.2. Luồng Writing Correction

1. Người học gửi đề bài và câu tiếng Hàn.
2. Writing Service gọi `WritingCorrectionProvider`.
3. Trong MVP, `MockWritingCorrectionProvider` trả lỗi có cấu trúc.
4. Writing Service lưu input/output correction trong `WritingSubmission`.
5. Skill Mapper ánh xạ lỗi sang kỹ năng.
6. Learner Profile được cập nhật bằng bằng chứng có trọng số thấp hơn quiz.
7. Error Notebook chuẩn hóa lỗi thành `ErrorEntry` và lưu hoặc gộp lỗi.
8. Recommendation Engine tính lại đề xuất.

### 5.3. Luồng Smart Review

1. Hệ thống lấy lỗi đến hạn và kỹ năng có `forgetting_risk` cao.
2. Review Service tạo `QuizSession` với purpose `REVIEW` hoặc `ERROR_PRACTICE`.
3. Người học hoàn thành session qua cùng cơ chế answer/submit của quiz.
4. Kết quả tạo bằng chứng mới.
5. Learner Profile và trạng thái Error Notebook được cập nhật.
6. Nếu người học đã khắc phục lỗi đủ điều kiện, lỗi chuyển sang `RESOLVED`.

## 6. Giao dịch và tính nhất quán

Trong MVP, các bước sau nên nằm trong một transaction ở tầng service khi nộp quiz/review:

- Khóa hoặc kiểm tra trạng thái session.
- Lưu kết quả.
- Tạo bằng chứng kỹ năng.
- Cập nhật Learner Skill Profile.
- Tạo/gộp Error Entry.
- Đánh dấu session hoàn thành.

Recommendation có thể tính đồng bộ sau transaction chính hoặc ngay trong use case MVP. Nếu tính đề xuất thất bại, kết quả học vẫn không được mất; có thể cho phép gọi API `refresh`.

Các biện pháp tránh lỗi:

- Dùng `@Version` cho `LearnerSkillProfile` để optimistic locking.
- Chỉ cho submit một session một lần.
- Tạo unique constraint phù hợp để tránh hồ sơ skill trùng.
- Dùng idempotency logic theo `sessionId` khi submit.

## 7. Thiết kế module

### 7.1. User & Learning Goal

**Mục tiêu:** cung cấp ngữ cảnh người học và mục tiêu cá nhân hóa.

**Dữ liệu chính:** `User`, `LearningGoal`.

**API dự kiến:** user CRUD tối thiểu, tạo/cập nhật/lấy mục tiêu đang hoạt động.

**Quan hệ:** sở hữu mọi dữ liệu học; mục tiêu ảnh hưởng recommendation.

### 7.2. Skill Graph

**Mục tiêu:** biểu diễn kỹ năng và quan hệ tiên quyết.

**Dữ liệu chính:** `Skill`, `SkillPrerequisite`.

**API dự kiến:** đọc danh sách, chi tiết và prerequisite.

**Quan hệ:** là taxonomy chung cho lesson, question, profile, error và recommendation.

### 7.3. Lesson & Question Bank

**Mục tiêu:** quản lý nội dung có metadata phục vụ chọn thích nghi.

**Dữ liệu chính:** `Lesson`, `LessonSkill`, `Question`, `QuestionOption`, `QuestionSkill`.

**API dự kiến:** đọc lesson/question; dữ liệu quản trị có thể seed.

**Quan hệ:** cung cấp tài nguyên cho quiz, review và recommendation.

### 7.4. Adaptive Quiz

**Mục tiêu:** chọn, chấm và ghi nhận bằng chứng học tập.

**Dữ liệu chính:** `QuizSession`, `QuizSessionItem`, `SkillEvidence`.

**API dự kiến:** tạo session, trả lời, submit, xem result.

**Quan hệ:** đọc profile, lesson và question; ghi profile/error; kích hoạt recommendation.

### 7.5. Learner Profile

**Mục tiêu:** duy trì trạng thái năng lực theo skill.

**Dữ liệu chính:** `LearnerSkillProfile`, `SkillEvidence`.

**API dự kiến:** xem tổng quan và chi tiết skill.

**Quan hệ:** trung tâm dữ liệu cho adaptive quiz, review, recommendation và dashboard.

### 7.6. Error Notebook

**Mục tiêu:** theo dõi và khắc phục mẫu lỗi.

**Dữ liệu chính:** `ErrorEntry`; `ErrorEntrySkill` là mở rộng phase sau nếu một lỗi cần gắn nhiều skill.

**API dự kiến:** danh sách, chi tiết, đổi trạng thái, tạo practice.

**Quan hệ:** nhận lỗi từ quiz/writing; cấp dữ liệu cho review/recommendation.

### 7.7. Recommendation Engine

**Mục tiêu:** xếp hạng hành động học tiếp theo có giải thích.

**Dữ liệu chính:** `Recommendation`.

**API dự kiến:** refresh, lấy danh sách, cập nhật trạng thái.

**Quan hệ:** tổng hợp goal, profile, errors, skills, lesson và question.

### 7.8. Smart Review

**Mục tiêu:** ôn tập lỗi và kiến thức có nguy cơ quên.

**Dữ liệu chính:** tái sử dụng `QuizSession`, `QuizSessionItem` với purpose `REVIEW` hoặc `ERROR_PRACTICE`. `ReviewSession`, `ReviewSessionItem` không bắt buộc ở phase đầu.

**API dự kiến:** dùng API quiz session để tạo, trả lời và submit review.

**Quan hệ:** nối Error Notebook/forgetting risk với Question Bank và Profile.

### 7.9. AI Writing Correction mock

**Mục tiêu:** mô phỏng tích hợp AI bằng abstraction thay thế được.

**Dữ liệu chính:** `WritingSubmission` lưu input/output correction; lỗi chuẩn hóa được lưu bằng `ErrorEntry`. `WritingError` là entity mở rộng phase sau.

**API dự kiến:** submit và xem correction.

**Quan hệ:** tạo evidence và error tương tự quiz.

### 7.10. Dashboard

**Mục tiêu:** tạo read model cho màn hình tổng quan.

**Dữ liệu chính:** DTO tổng hợp, không nhất thiết có bảng riêng.

**API dự kiến:** lấy dashboard theo user.

**Quan hệ:** đọc từ các module, không sở hữu nghiệp vụ cập nhật.

## 8. Tích hợp Mock AI Service

Tạo interface nghiệp vụ:

```text
WritingCorrectionProvider
  correct(prompt, learnerText) -> StructuredCorrection
```

Mock provider có thể nhận diện một số input fixture như:

- Dùng `에` thay vì `에서` cho nơi diễn ra hành động.
- Thiếu trợ từ chủ ngữ.
- Sai trật tự từ cơ bản.

Kết quả chuẩn hóa gồm:

- correctedText
- overallFeedback
- errors: errorType, originalFragment, correctedFragment, explanation, skillCode, severity

Service nghiệp vụ chỉ phụ thuộc interface, không phụ thuộc SDK của LLM.

## 9. Kiến trúc frontend dự kiến

```text
src/
  ├── app/
  ├── api/
  ├── components/
  ├── features/
  │   ├── dashboard/
  │   ├── quiz/
  │   ├── errors/
  │   ├── recommendations/
  │   ├── review/
  │   └── writing/
  └── pages/
```

Frontend chỉ giữ UI state và server state cần thiết. Công thức mastery, chọn câu hỏi và recommendation phải nằm ở backend để nhất quán và kiểm thử được.

## 10. API và xử lý lỗi

- Business API dùng base path: `/api/v1`.
- Health check dùng `GET /api/health`, không đặt dưới `/api/v1`.
- JSON sử dụng `camelCase`.
- Thời gian trả theo ISO-8601 UTC.
- Phân trang dùng `page`, `size`, `sort`.
- Validation trả HTTP `400`.
- Không tìm thấy trả `404`.
- Xung đột trạng thái, ví dụ submit hai lần, trả `409`.
- Lỗi nghiệp vụ trả cấu trúc thống nhất:

```json
{
  "timestamp": "2026-07-16T08:30:00Z",
  "status": 409,
  "code": "QUIZ_ALREADY_SUBMITTED",
  "message": "Phiên quiz đã được nộp.",
  "path": "/api/v1/quiz-sessions/101/submit"
}
```

## 11. Triển khai MVP

Docker Compose dự kiến gồm:

- `frontend`
- `backend`
- `postgres`

Swagger UI được cung cấp bởi springdoc-openapi. Cấu hình môi trường qua biến môi trường, không commit secret. Logging cần chứa request correlation ID ở mức cơ bản nhưng không ghi nội dung nhạy cảm hoặc token.
