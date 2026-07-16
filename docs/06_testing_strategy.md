# 06. Chiến lược kiểm thử và đảm bảo chất lượng

## 1. Mục tiêu

Chiến lược kiểm thử tập trung chứng minh tính đúng đắn của vòng lặp:

```text
Adaptive Quiz / Writing Error
        ↓
Learner Profile
        ↓
Error Notebook
        ↓
Recommendation Engine
        ↓
Practice / Review
        ↓
Learner Profile được cập nhật lại
```

Không chỉ kiểm tra từng API CRUD; cần xác nhận quan hệ nguyên nhân–kết quả và tính nhất quán dữ liệu xuyên module.

## 2. Mục tiêu chất lượng

- **Functional correctness:** chấm điểm và cập nhật đúng.
- **Data integrity:** không tạo profile trùng, không submit hai lần, không mất evidence.
- **Explainability:** recommendation có reason và breakdown phù hợp.
- **Reliability:** lỗi AI mock hoặc recommendation không làm mất kết quả quiz.
- **Security baseline:** validation, ownership, không lộ đáp án hoặc dữ liệu người khác.
- **Maintainability:** thuật toán có unit test và algorithm version.

## 3. Phạm vi theo module

### User & Learning Goal

- Mục tiêu: dữ liệu người học và goal hợp lệ.
- Dữ liệu: User, LearningGoal.
- API: tạo/lấy user, tạo/cập nhật active goal.
- Quan hệ: goal được Recommendation/Dashboard sử dụng.

### Skill Graph

- Mục tiêu: graph không self-loop/cycle và prerequisite hoạt động.
- Dữ liệu: Skill, SkillPrerequisite.
- API: danh sách/chi tiết/prerequisite.
- Quan hệ: điều kiện chọn lesson/question/recommendation.

### Lesson & Question Bank

- Mục tiêu: câu hỏi có đáp án, skill và difficulty hợp lệ.
- Dữ liệu: Lesson, Question, Option, mappings.
- API: đọc lesson/question.
- Quan hệ: nguồn cho Quiz/Review.

### Adaptive Quiz

- Mục tiêu: chọn câu thích nghi, chấm đúng, submit đúng một lần.
- Dữ liệu: QuizSession, Items, Evidence.
- API: create, answer, submit, result.
- Quan hệ: tác nhân chính cập nhật Profile/Error/Recommendation.

### Learner Profile

- Mục tiêu: score đúng công thức và luôn trong biên.
- Dữ liệu: LearnerSkillProfile, SkillEvidence.
- API: profile summary/skill detail.
- Quan hệ: đầu vào cho adaptive selection và recommendation.

### Error Notebook

- Mục tiêu: tạo/gộp lỗi, lên lịch ôn và resolve đúng.
- Dữ liệu: ErrorEntry; ErrorEntrySkill là mở rộng phase sau.
- API: list/detail/status/practice.
- Quan hệ: nhận lỗi, cấp dữ liệu cho review.

### Recommendation Engine

- Mục tiêu: candidate hợp lệ, xếp hạng đúng và có lý do.
- Dữ liệu: Recommendation, breakdown.
- API: refresh/list/update status.
- Quan hệ: tổng hợp goal/profile/error/skill/lesson/question.

### Smart Review

- Mục tiêu: ưu tiên lỗi đến hạn và cập nhật lại vòng lặp.
- Dữ liệu: QuizSession/Items với purpose `REVIEW` hoặc `ERROR_PRACTICE`.
- API: create/answer/submit.
- Quan hệ: Error → Quiz Session dạng practice/review → Profile/Error status.

### Writing Correction mock

- Mục tiêu: contract ổn định, mapping lỗi đúng.
- Dữ liệu: WritingSubmission và ErrorEntry; WritingError là mở rộng phase sau.
- API: submit/get.
- Quan hệ: tạo evidence/error/recommendation.

### Dashboard

- Mục tiêu: số liệu tổng hợp khớp nguồn.
- Dữ liệu: read model.
- API: dashboard.
- Quan hệ: đọc từ các module, không tự thay đổi nghiệp vụ.

## 4. Kim tự tháp kiểm thử

### 4.1. Unit test

Công cụ: JUnit 5, Mockito, AssertJ.

Đối tượng:

- `MasteryCalculator`
- `ConfidenceCalculator`
- `ForgettingRiskCalculator`
- `RecommendationScorer`
- `AdaptiveQuestionSelector`
- `ErrorMergePolicy`
- `ReviewSchedulePolicy`
- service orchestration với repository/provider mock

Ca kiểm thử tiêu biểu:

- Mastery tăng khi trả lời đúng và giảm khi sai.
- Câu khó đúng tăng nhiều hơn câu dễ đúng.
- Writing error ảnh hưởng nhẹ hơn quiz sai.
- Score luôn thuộc `[0,1]`.
- Confidence tăng khi có thêm bằng chứng.
- Forgetting risk tăng theo số ngày.
- Repeated error làm recommendation score tăng.
- Candidate thiếu prerequisite bị loại hoặc chuyển sang prerequisite lesson.
- Error giống nhau được merge và tăng occurrence.

Mục tiêu coverage tham khảo:

- Lớp thuật toán lõi: branch coverage ≥ 90%.
- Service nghiệp vụ quan trọng: line coverage ≥ 80%.
- Không dùng coverage làm tiêu chí duy nhất; assertion phải kiểm tra outcome nghiệp vụ.

### 4.2. Integration test

Công cụ: `@SpringBootTest`, `@DataJpaTest`, PostgreSQL Testcontainers nếu điều kiện cho phép; tránh chỉ dùng H2 vì khác PostgreSQL.

Phạm vi:

- JPA mapping và constraint.
- Flyway migration từ database rỗng.
- Transaction submit quiz.
- Repository query chọn skill yếu, error đến hạn, recommendation active.
- Optimistic locking trên LearnerSkillProfile.
- Luồng Writing Service với mock provider thật trong context.

Kịch bản trọng tâm:

1. Seed user, skills, questions và profile.
2. Tạo quiz.
3. Trả lời sai `에/에서`.
4. Submit.
5. Xác nhận:
   - session `SUBMITTED`;
   - có đúng một evidence cho item/skill;
   - mastery giảm;
   - confidence/count thay đổi;
   - Error Entry được tạo;
   - recommendation phù hợp xuất hiện.

Rollback hoặc database riêng cho từng test để tránh phụ thuộc thứ tự.

### 4.3. API test

Công cụ:

- MockMvc hoặc RestAssured trong automated tests.
- Postman collection + environment cho demo và regression thủ công.

Kiểm tra:

- Status code.
- JSON schema và field bắt buộc.
- Validation message.
- Không trả correct answer trước submit.
- Submit result chứa `skillChanges`, `createdErrorIds`.
- Error list phản ánh lỗi vừa tạo.
- Recommendation list phản ánh profile mới.
- Endpoint phân trang/filter hoạt động.

Postman collection nên chia folder:

1. Setup demo.
2. Skill, lesson & question.
3. Adaptive quiz.
4. Learner profile.
5. Error notebook.
6. Recommendation.
7. Writing correction.
8. Smart review.
9. Negative/security.

### 4.4. Boundary test

Các biên bắt buộc:

- `questionCount`: 2, 3, 20, 21 nếu giới hạn hợp lệ là 3–20.
- Score: `0`, `1`, và giá trị ngay sát ngưỡng.
- Mastery classification tại `0.39/0.40`, `0.59/0.60`, `0.79/0.80`.
- Confidence khi chưa có, có 1, 10 và hơn 10 evidence.
- Forgetting risk tại `days = 0`, ngày rất lớn, mastery/confidence bằng 0 hoặc 1.
- `dailyMinutes`: 4, 5, 180, 181.
- Empty answer, answer rất dài, Unicode tiếng Hàn/tiếng Việt.
- Error occurrence từ 1 sang 2; số lần đúng liên tiếp trước khi resolve.
- Recommendation limit: 0, 1, 20, 21.

### 4.5. Negative test

- Tạo goal cho user không tồn tại.
- Tạo active goal thứ hai.
- Tạo quiz khi không có đủ question.
- Gửi answer cho item không thuộc session.
- Gửi answer sau submit.
- Submit session chưa có câu trả lời theo policy.
- Submit cùng session hai lần.
- Lấy result trước submit.
- Writing text rỗng hoặc vượt giới hạn.
- Mock AI trả skill code không tồn tại.
- Recommendation target đã archived.
- Chuyển status không hợp lệ.
- ID âm, JSON sai kiểu, enum không tồn tại.
- Database conflict/optimistic locking.

Mỗi negative test phải xác nhận cả HTTP response và việc database không bị cập nhật một phần.

### 4.6. E2E test cơ bản

Công cụ có thể chọn Playwright/Cypress sau khi có frontend; trước đó dùng Postman/Newman cho API E2E.

#### E2E-01: Sai quiz và nhận đề xuất

1. Mở dashboard user demo.
2. Bắt đầu adaptive quiz.
3. Chọn `에` cho câu cần `에서`.
4. Submit.
5. Thấy giải thích lỗi.
6. Mở skill profile và thấy mastery giảm.
7. Mở Error Notebook và thấy lỗi mới.
8. Dashboard hiển thị lesson/practice `에/에서`.

#### E2E-02: Writing error

1. Nhập `저는 학교에 공부해요.`
2. Mock correction trả `저는 학교에서 공부해요.`
3. Xác nhận lỗi được lưu.
4. Xác nhận mastery skill `에서` giảm nhẹ.
5. Xác nhận recommendation được cập nhật.

#### E2E-03: Luyện lại và phục hồi

1. Chọn recommendation practice.
2. Làm đúng các câu `에/에서`.
3. Submit review.
4. Mastery tăng.
5. Error chuyển `REVIEWING` hoặc `RESOLVED` theo rule.
6. Recommendation cũ hoàn tất hoặc giảm ưu tiên.

### 4.7. Security test cơ bản

JWT chưa triển khai ở bước đầu, nhưng thiết kế test phải sẵn sàng:

- Validation và giới hạn độ dài mọi input.
- Không lộ đáp án trước submit.
- Không trả stack trace hoặc SQL trong error response.
- Chống IDOR: user A không đọc quiz/error/profile của user B khi auth được bật.
- Endpoint quản trị lesson/question không mở cho learner.
- JWT thiếu/sai/hết hạn trả `401`; sai role trả `403` khi triển khai.
- Kiểm tra SQL injection qua filter/search; JPA parameter binding phải được dùng.
- Kiểm tra XSS với lesson content, writing input và error explanation khi render.
- CORS chỉ cho origin cấu hình.
- Rate limit hoặc giới hạn request được ghi nhận cho writing endpoint ở giai đoạn nối LLM.
- Không log JWT, email đầy đủ nếu không cần, hoặc nội dung viết nhạy cảm.

Các kiểm thử OWASP cơ bản có thể thực hiện bằng Postman và OWASP ZAP ở môi trường test.

## 5. Ma trận truy vết yêu cầu–kiểm thử

| Yêu cầu | Unit | Integration | API | E2E |
|---|---:|---:|---:|---:|
| Quiz sai làm mastery giảm | Có | Có | Có | Có |
| Quiz sai tạo Error Entry | Policy | Có | Có | Có |
| Writing error cập nhật profile | Có | Có | Có | Có |
| Recommendation phản ánh lỗi | Có | Có | Có | Có |
| Session `REVIEW`/`ERROR_PRACTICE` đúng làm mastery tăng | Có | Có | Có | Có |
| Error được resolve đúng rule | Có | Có | Có | Có |
| Không submit hai lần | Service | Có | Có | Có thể |
| Không lộ đáp án | Không | Có | Có | Có |

## 6. Test data

Dùng fixture có định danh ổn định:

- User A và User B để test ownership.
- Skill `PARTICLE_E_DESTINATION_TIME`.
- Skill `PARTICLE_ESEO_ACTION_LOCATION`.
- Lesson “Phân biệt 에 và 에서”.
- Câu hỏi đúng/sai ở difficulty thấp, trung bình, cao.
- Profile có mastery 0.62 trước lỗi.
- Writing fixture `학교에 공부해요` → `학교에서 공부해요`.

Không phụ thuộc dữ liệu production. Test phải tự tạo hoặc seed dữ liệu cần thiết.

## 7. Kiểm thử phi chức năng mức MVP

- API đọc dashboard mục tiêu dưới 1 giây với dữ liệu demo.
- Submit quiz 20 câu mục tiêu dưới 2 giây trong môi trường local.
- Thử 20–50 request đồng thời để phát hiện lost update cơ bản.
- Verify Docker Compose có thể khởi động từ database rỗng.
- Verify migration chạy lặp qua các version mà không sửa migration đã phát hành.

## 8. Quy trình defect và regression

Mỗi defect nên ghi:

- ID, mô tả, bước tái hiện.
- Expected/actual result.
- Severity và priority.
- Module và requirement liên quan.
- Evidence: request/response, log đã làm sạch, screenshot.
- Test case regression được bổ sung sau khi sửa.

Severity gợi ý:

- Critical: mất dữ liệu hoặc sai profile diện rộng.
- High: vòng lặp không tạo error/recommendation.
- Medium: score/reason sai nhưng vẫn tiếp tục được.
- Low: lỗi hiển thị hoặc wording.

## 9. Tiêu chí hoàn thành kiểm thử MVP

- Tất cả test vòng lặp cốt lõi pass.
- Không còn defect Critical/High mở.
- Migration chạy thành công trên PostgreSQL sạch.
- Postman collection chạy được theo thứ tự độc lập đã mô tả.
- Ba E2E chính pass trên Docker Compose.
- Báo cáo test có ma trận truy vết, kết quả và defect summary.
