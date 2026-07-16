# 03. Bản nháp cơ sở dữ liệu

## 1. Nguyên tắc thiết kế

- PostgreSQL, schema quản lý bằng Flyway.
- Entity dùng Spring Data JPA/Hibernate.
- Khóa chính dùng `BIGINT` identity cho MVP.
- Thời gian dùng `Instant`/`TIMESTAMP WITH TIME ZONE`.
- Enum có thể lưu dạng chuỗi bằng `@Enumerated(EnumType.STRING)`.
- Quan hệ `ManyToMany` có metadata phải dùng entity trung gian.
- API không trả trực tiếp entity JPA.
- Các entity thay đổi thường xuyên nên có `@Version` khi cần chống cập nhật đồng thời.
- Tránh cascade xóa rộng; ưu tiên trạng thái hoặc soft delete cho dữ liệu học tập.

## 2. Quan hệ tổng quát

```text
User 1 ── * LearningGoal
User 1 ── * LearnerSkillProfile * ── 1 Skill
Skill 1 ── * SkillPrerequisite * ── 1 Skill
Lesson 1 ── * LessonSkill * ── 1 Skill
Question 1 ── * QuestionSkill * ── 1 Skill
QuizSession 1 ── * QuizSessionItem * ── 1 Question
User 1 ── * SkillEvidence * ── 1 Skill
User 1 ── * ErrorEntry * ── 1 Skill
User 1 ── * Recommendation
User 1 ── * WritingSubmission
QuizSession.purpose = REVIEW/ERROR_PRACTICE cho Smart Review
```

## 3. Phân kỳ entity

### 3.1. Entity bắt buộc giai đoạn đầu

- `User`, `LearningGoal`
- `Skill`, `SkillPrerequisite`
- `Lesson`, `LessonSkill`
- `Question`, `QuestionOption`, `QuestionSkill`
- `QuizSession`, `QuizSessionItem`
- `LearnerSkillProfile`, `SkillEvidence`
- `ErrorEntry`
- `Recommendation`
- `WritingSubmission`

Đây là tập entity tối thiểu để chạy được vòng lặp quiz/writing → profile → error notebook → recommendation.

### 3.2. Entity có thể để phase sau

- `ReviewSession`, `ReviewSessionItem`: phase đầu tái sử dụng `QuizSession` và `QuizSessionItem`.
- `WritingError`: chỉ cần khi muốn lưu nhiều lỗi chi tiết riêng biệt trong một bài viết.
- `ErrorEntrySkill`: chỉ cần khi một Error Entry phải liên kết nhiều skill thay vì một primary skill.

## 4. Entity theo module

### 4.1. User & Learning Goal

#### `User`

| Trường | Kiểu Java gợi ý | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `Long` | PK | Định danh |
| `email` | `String` | unique, not null | Email |
| `displayName` | `String` | not null | Tên hiển thị |
| `status` | `UserStatus` | not null | `ACTIVE`, `INACTIVE` |
| `createdAt` | `Instant` | not null | Ngày tạo |
| `updatedAt` | `Instant` | not null | Ngày cập nhật |

JPA: `@Entity`, bảng `users`; không dùng tên bảng `user` vì có thể xung đột từ khóa.

#### `LearningGoal`

| Trường | Kiểu Java gợi ý | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `Long` | PK | Định danh |
| `user` | `User` | many-to-one, not null | Người học |
| `goalType` | `GoalType` | not null | Giao tiếp cơ bản, ngữ pháp sơ cấp... |
| `initialLevel` | `String` | not null | Ví dụ `BEGINNER` |
| `dailyMinutes` | `Integer` | 5–180 | Thời lượng/ngày |
| `targetDate` | `LocalDate` | nullable | Ngày mục tiêu |
| `status` | `GoalStatus` | not null | `ACTIVE`, `COMPLETED`, `CANCELLED` |
| `createdAt` | `Instant` | not null | Ngày tạo |
| `updatedAt` | `Instant` | not null | Ngày cập nhật |

Ràng buộc nghiệp vụ: mỗi user chỉ có tối đa một goal `ACTIVE`; có thể đảm bảo ở service và partial unique index PostgreSQL.

**API liên quan:** tạo user, tạo/cập nhật/lấy active goal.

**Quan hệ module:** Learning Goal là tín hiệu cho Recommendation và Dashboard.

### 4.2. Skill Graph

#### `Skill`

| Trường | Kiểu Java gợi ý | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `Long` | PK | Định danh |
| `code` | `String` | unique, not null | Ví dụ `PARTICLE_E_LOCATION` |
| `nameVi` | `String` | not null | Tên tiếng Việt |
| `nameKo` | `String` | nullable | Tên tiếng Hàn |
| `description` | `String`/`Text` | not null | Mô tả |
| `category` | `SkillCategory` | not null | `VOCABULARY`, `GRAMMAR`, `READING`, `WRITING` |
| `level` | `Integer` | not null | Mức 1..N trong phạm vi sơ cấp |
| `active` | `Boolean` | not null | Có được dùng hay không |

#### `SkillPrerequisite`

| Trường | Kiểu Java gợi ý | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `Long` | PK | Định danh |
| `skill` | `Skill` | many-to-one, not null | Kỹ năng đích |
| `prerequisiteSkill` | `Skill` | many-to-one, not null | Kỹ năng tiên quyết |
| `requiredMastery` | `BigDecimal` | 0..1 | Mastery tối thiểu đề nghị |
| `mandatory` | `Boolean` | not null | Có bắt buộc không |

Unique: `(skill_id, prerequisite_skill_id)`. Service phải ngăn self-reference và chu trình.

**API liên quan:** đọc skill và prerequisites.

**Quan hệ module:** là trục liên kết Question, Lesson, Profile, Error và Recommendation.

### 4.3. Lesson & Question Bank

#### `Lesson`

| Trường | Kiểu Java gợi ý | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `Long` | PK | Định danh |
| `code` | `String` | unique | Mã bài |
| `title` | `String` | not null | Tiêu đề |
| `summary` | `String` | nullable | Tóm tắt |
| `content` | `Text` | not null | Nội dung Markdown/HTML đã kiểm soát |
| `level` | `Integer` | not null | Độ khó |
| `estimatedMinutes` | `Integer` | positive | Thời gian học |
| `status` | `ContentStatus` | not null | `DRAFT`, `PUBLISHED`, `ARCHIVED` |

#### `LessonSkill`

| Trường | Kiểu Java gợi ý | Ràng buộc |
|---|---|---|
| `id` | `Long` | PK |
| `lesson` | `Lesson` | many-to-one |
| `skill` | `Skill` | many-to-one |
| `role` | `SkillRole` | `PRIMARY`, `SECONDARY` |

Unique: `(lesson_id, skill_id)`.

#### `Question`

| Trường | Kiểu Java gợi ý | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `Long` | PK | Định danh |
| `code` | `String` | unique | Mã câu |
| `type` | `QuestionType` | not null | MVP: `SINGLE_CHOICE`, `SHORT_ANSWER` |
| `prompt` | `Text` | not null | Nội dung câu hỏi |
| `correctAnswer` | `Text` | not null | Đáp án chuẩn hóa |
| `explanation` | `Text` | not null | Giải thích tiếng Việt |
| `difficulty` | `BigDecimal` | 0..1 | Độ khó |
| `status` | `ContentStatus` | not null | Trạng thái |

#### `QuestionOption`

| Trường | Kiểu Java gợi ý | Ràng buộc |
|---|---|---|
| `id` | `Long` | PK |
| `question` | `Question` | many-to-one |
| `optionKey` | `String` | Ví dụ A, B, C, D |
| `content` | `Text` | not null |
| `correct` | `Boolean` | not null |
| `displayOrder` | `Integer` | not null |

#### `QuestionSkill`

| Trường | Kiểu Java gợi ý | Ràng buộc |
|---|---|---|
| `id` | `Long` | PK |
| `question` | `Question` | many-to-one |
| `skill` | `Skill` | many-to-one |
| `weight` | `BigDecimal` | 0..1 |
| `primarySkill` | `Boolean` | not null |

Unique: `(question_id, skill_id)`. Tổng weight của một question nên gần 1.

**API liên quan:** đọc lesson, question; nội dung ban đầu seed bằng Flyway.

**Quan hệ module:** Quiz/Review dùng Question; Recommendation đề xuất Lesson.

### 4.4. Adaptive Quiz

#### `QuizSession`

| Trường | Kiểu Java gợi ý | Ràng buộc |
|---|---|---|
| `id` | `Long` | PK |
| `user` | `User` | many-to-one |
| `purpose` | `QuizPurpose` | `DIAGNOSTIC`, `PRACTICE`, `ADAPTIVE`, `REVIEW`, `ERROR_PRACTICE` |
| `status` | `SessionStatus` | `IN_PROGRESS`, `SUBMITTED`, `EXPIRED` |
| `startedAt` | `Instant` | not null |
| `submittedAt` | `Instant` | nullable |
| `totalScore` | `BigDecimal` | nullable, 0..1 |
| `selectionSnapshot` | `Json`/`Text` | nullable | Lý do/chỉ số lúc chọn câu |
| `version` | `Long` | `@Version` | Chống submit đồng thời |

#### `QuizSessionItem`

| Trường | Kiểu Java gợi ý | Ràng buộc |
|---|---|---|
| `id` | `Long` | PK |
| `quizSession` | `QuizSession` | many-to-one |
| `question` | `Question` | many-to-one |
| `displayOrder` | `Integer` | not null |
| `learnerAnswer` | `Text` | nullable |
| `correct` | `Boolean` | nullable trước submit |
| `score` | `BigDecimal` | nullable, 0..1 |
| `responseTimeMs` | `Long` | nullable, non-negative |
| `answeredAt` | `Instant` | nullable |

Unique: `(quiz_session_id, display_order)`.

**API liên quan:** tạo session, lưu answer, submit, result.

**Quan hệ module:** sinh `SkillEvidence`; lỗi sai sinh `ErrorEntry`.

### 4.5. Learner Profile

#### `LearnerSkillProfile`

| Trường | Kiểu Java gợi ý | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `id` | `Long` | PK | Định danh |
| `user` | `User` | many-to-one | Người học |
| `skill` | `Skill` | many-to-one | Kỹ năng |
| `masteryScore` | `BigDecimal` | 0..1 | Mức làm chủ |
| `confidenceScore` | `BigDecimal` | 0..1 | Độ tin cậy của ước lượng |
| `correctCount` | `Integer` | >= 0 | Số bằng chứng đúng |
| `incorrectCount` | `Integer` | >= 0 | Số bằng chứng sai |
| `consecutiveCorrect` | `Integer` | >= 0 | Chuỗi đúng |
| `lastPracticedAt` | `Instant` | nullable | Lần luyện gần nhất |
| `nextReviewAt` | `Instant` | nullable | Lần ôn gợi ý |
| `version` | `Long` | `@Version` | Optimistic locking |
| `updatedAt` | `Instant` | not null | Ngày cập nhật |

Unique: `(user_id, skill_id)`.

#### `SkillEvidence`

| Trường | Kiểu Java gợi ý | Ràng buộc |
|---|---|---|
| `id` | `Long` | PK |
| `user` | `User` | many-to-one |
| `skill` | `Skill` | many-to-one |
| `sourceType` | `EvidenceSourceType` | `QUIZ`, `REVIEW`, `WRITING` |
| `sourceId` | `Long` | not null |
| `resultScore` | `BigDecimal` | 0..1 |
| `weight` | `BigDecimal` | 0..1 |
| `difficulty` | `BigDecimal` | 0..1 |
| `occurredAt` | `Instant` | not null |
| `metadata` | `Json`/`Text` | nullable |

Index: `(user_id, skill_id, occurred_at desc)`.

**API liên quan:** xem profile tổng quan và theo skill.

**Quan hệ module:** nhận evidence từ Quiz/Review/Writing; cấp tín hiệu cho Recommendation.

### 4.6. Error Notebook

#### `ErrorEntry`

| Trường | Kiểu Java gợi ý | Ràng buộc |
|---|---|---|
| `id` | `Long` | PK |
| `user` | `User` | many-to-one |
| `primarySkill` | `Skill` | many-to-one, not null |
| `sourceType` | `ErrorSourceType` | `QUIZ`, `WRITING`, `REVIEW` |
| `sourceId` | `Long` | not null |
| `errorType` | `ErrorType` | Ví dụ `PARTICLE_CONFUSION` |
| `originalText` | `Text` | not null |
| `learnerAnswer` | `Text` | nullable |
| `correctedAnswer` | `Text` | not null |
| `explanation` | `Text` | not null |
| `severity` | `ErrorSeverity` | `LOW`, `MEDIUM`, `HIGH` |
| `status` | `ErrorStatus` | `OPEN`, `REVIEWING`, `RESOLVED` |
| `occurrenceCount` | `Integer` | >= 1 |
| `firstOccurredAt` | `Instant` | not null |
| `lastOccurredAt` | `Instant` | not null |
| `nextReviewAt` | `Instant` | nullable |
| `resolvedAt` | `Instant` | nullable |

#### `ErrorEntrySkill` — mở rộng phase sau

| Trường | Kiểu Java gợi ý | Ràng buộc |
|---|---|---|
| `id` | `Long` | PK |
| `errorEntry` | `ErrorEntry` | many-to-one |
| `skill` | `Skill` | many-to-one |
| `primarySkill` | `Boolean` | not null |

Unique: `(error_entry_id, skill_id)`.

Lỗi có thể được gộp theo user + error type + primary skill + mẫu chuẩn hóa, thay vì tạo vô hạn bản ghi giống nhau.

**API liên quan:** danh sách/chi tiết lỗi, đổi trạng thái, tạo practice.

**Quan hệ module:** nhận lỗi từ Quiz/Writing; Review dùng lỗi đến hạn.

### 4.7. Recommendation Engine

#### `Recommendation`

| Trường | Kiểu Java gợi ý | Ràng buộc |
|---|---|---|
| `id` | `Long` | PK |
| `user` | `User` | many-to-one |
| `type` | `RecommendationType` | `LESSON`, `PRACTICE`, `REVIEW` |
| `targetType` | `TargetType` | `SKILL`, `LESSON`, `ERROR`, `PRACTICE_SET` |
| `targetId` | `Long` | not null |
| `score` | `BigDecimal` | 0..1 |
| `reasonCode` | `String` | not null |
| `reasonText` | `String` | not null |
| `status` | `RecommendationStatus` | `ACTIVE`, `ACCEPTED`, `DISMISSED`, `COMPLETED`, `EXPIRED` |
| `generatedAt` | `Instant` | not null |
| `expiresAt` | `Instant` | nullable |
| `algorithmVersion` | `String` | not null |
| `scoreBreakdown` | `Json`/`Text` | nullable |

Index: `(user_id, status, score desc)`.

**API liên quan:** refresh, lấy top recommendation, cập nhật trạng thái.

**Quan hệ module:** đọc profile/error/goal/skill; trỏ tới lesson, skill hoặc practice.

### 4.8. Smart Review

Trong phase đầu, Smart Review tái sử dụng `QuizSession` và `QuizSessionItem`:

- `purpose = REVIEW`: ôn theo forgetting risk.
- `purpose = ERROR_PRACTICE`: luyện một hoặc nhiều Error Entry.
- Có thể thêm `sourceRecommendationId` hoặc metadata snapshot vào Quiz Session nếu cần truy vết.

`ReviewSession` và `ReviewSessionItem` chỉ là lựa chọn mở rộng phase sau khi review có lifecycle khác biệt rõ với quiz.

**API liên quan:** dùng API tạo, trả lời và submit Quiz Session.

**Quan hệ module:** chọn item từ Question Bank/Error Notebook; cập nhật Profile.

### 4.9. AI Writing Correction mock

#### `WritingSubmission`

| Trường | Kiểu Java gợi ý | Ràng buộc |
|---|---|---|
| `id` | `Long` | PK |
| `user` | `User` | many-to-one |
| `prompt` | `Text` | nullable |
| `learnerText` | `Text` | not null |
| `correctedText` | `Text` | nullable |
| `overallFeedback` | `Text` | nullable |
| `correctionDetails` | `Json`/`Text` | nullable | Chi tiết correction có cấu trúc ở phase đầu |
| `provider` | `String` | MVP: `MOCK` |
| `status` | `WritingStatus` | `PROCESSING`, `COMPLETED`, `FAILED` |
| `submittedAt` | `Instant` | not null |
| `completedAt` | `Instant` | nullable |

Trong MVP, `WritingSubmission` lưu cả input và output correction. Các lỗi cần tham gia vòng lặp học được chuẩn hóa thành `ErrorEntry`.

#### `WritingError` — mở rộng phase sau

| Trường | Kiểu Java gợi ý | Ràng buộc |
|---|---|---|
| `id` | `Long` | PK |
| `writingSubmission` | `WritingSubmission` | many-to-one |
| `skill` | `Skill` | nullable, many-to-one |
| `errorType` | `ErrorType` | not null |
| `originalFragment` | `Text` | not null |
| `correctedFragment` | `Text` | not null |
| `explanation` | `Text` | not null |
| `severity` | `ErrorSeverity` | not null |
| `confidence` | `BigDecimal` | 0..1 |

**API liên quan:** nộp câu viết và lấy kết quả.

**Quan hệ module:** Writing Submission sinh Skill Evidence và Error Entry. Writing Error chỉ bổ sung khi cần lưu nhiều lỗi chi tiết độc lập.

### 4.10. Dashboard

Dashboard không cần entity riêng trong MVP. `DashboardService` tổng hợp read model từ:

- active Learning Goal;
- Learner Skill Profile;
- Error Entry;
- Recommendation;
- Quiz/Review/Writing activity.

Nếu truy vấn chậm ở giai đoạn sau mới cân nhắc materialized view hoặc bảng snapshot.

## 5. Chỉ mục và ràng buộc quan trọng

- Unique `users.email`.
- Unique `skills.code`, `lessons.code`, `questions.code`.
- Unique `(user_id, skill_id)` trên learner profile.
- Index evidence theo `(user_id, skill_id, occurred_at)`.
- Index error theo `(user_id, status, next_review_at)`.
- Index recommendation theo `(user_id, status, score)`.
- Check score trong khoảng `[0, 1]`.
- Check count không âm và `daily_minutes` trong giới hạn.
- Không hard delete quiz, evidence, error hoặc writing submission đã dùng để tính hồ sơ.

## 6. Dữ liệu seed tối thiểu cho demo

- Hai skill riêng biệt cho `에` và `에서`, cộng một skill cha về trợ từ chỉ địa điểm.
- Quan hệ tiên quyết phù hợp.
- Một lesson giải thích `에/에서`.
- Tối thiểu 8–12 câu hỏi, gồm câu gây nhầm `에/에서`.
- Một user demo và goal sơ cấp.
- Mock writing fixture cho câu sai như `학교에 공부해요` → `학교에서 공부해요`.
