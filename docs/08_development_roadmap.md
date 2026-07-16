# 08. Lộ trình phát triển

## 1. Nguyên tắc

- Làm theo lát cắt dọc, ưu tiên vòng lặp thích nghi chạy được sớm.
- Mỗi phase có đầu ra và tiêu chí hoàn thành rõ ràng.
- Không triển khai JWT, LLM thật, pronunciation hoặc microservices trong MVP hiện tại.
- Thuật toán phải có test trước khi phụ thuộc vào UI.
- Dữ liệu demo được chuẩn bị cùng backend, không để đến cuối.

## 2. Thứ tự phase

```text
Docs
→ Backend skeleton
→ Database
→ Skill graph
→ Learner profile
→ Quiz
→ Error notebook
→ Recommendation
→ AI mock
→ Frontend
→ Testing
→ Demo
```

## Phase 0 — Docs

**Mục tiêu**

Chốt phạm vi, thuật ngữ, entity, API, thuật toán và chiến lược test.

**Công việc**

- Hoàn thiện 8 tài liệu trong `docs`.
- Thống nhất tên module, enum, score và luồng nghiệp vụ.
- Chọn bộ skill, lesson và question demo nhỏ.
- Review chéo database–API–algorithm–test.

**Đầu ra**

- Bộ tài liệu kỹ thuật baseline.
- Danh sách requirement MVP và out-of-scope.

**Tiêu chí hoàn thành**

- Mọi module có mục tiêu, dữ liệu, API và quan hệ.
- Demo `에/에서` truy vết được từ API tới database và test.

## Phase 1 — Backend skeleton

**Mục tiêu**

Tạo nền Spring Boot có cấu trúc module và công cụ phát triển.

**Công việc**

- Khởi tạo Spring Boot với Java 17 hoặc 21.
- Dependency: Web, Validation, Data JPA, PostgreSQL, Flyway, springdoc, Test.
- Cấu hình profile local/test.
- Global error response và health endpoint `GET /api/health`.
- Cấu trúc package theo module.
- Swagger UI.

**Dữ liệu/API chính**

- Chưa có nghiệp vụ đầy đủ.
- Health và OpenAPI hoạt động.

**Quan hệ**

- Nền cho mọi phase backend sau.

**Tiêu chí hoàn thành**

- App khởi động.
- Test context pass.
- Swagger truy cập được.

## Phase 2 — Database

**Mục tiêu**

Thiết lập PostgreSQL, Flyway và entity nền.

**Công việc**

- Docker Compose cho PostgreSQL.
- Migration bảng User, Goal, Skill, Lesson, Question và các bảng lõi theo thứ tự.
- Audit fields và enum conventions.
- Repository smoke tests.
- Seed user/skill/lesson/question demo.

**Dữ liệu/API chính**

- Entity JPA theo `03_database_draft.md`.
- API chưa cần đầy đủ.

**Quan hệ**

- Cung cấp persistence cho tất cả module.

**Tiêu chí hoàn thành**

- Migration chạy trên database sạch.
- Constraint/index quan trọng hoạt động.
- Không dùng `ddl-auto=create` thay Flyway.

## Phase 3 — Skill Graph

**Mục tiêu**

Xây taxonomy kỹ năng sơ cấp làm trục của hệ thống.

**Công việc**

- Entity/repository/service/controller cho Skill đọc dữ liệu.
- Prerequisite query và validation cycle ở mức cần thiết.
- Seed `에`, `에서` và các skill nền.
- Test graph và prerequisite.

**Dữ liệu chính**

- Skill, SkillPrerequisite.

**API chính**

- `GET /skills`
- `GET /skills/{id}`
- `GET /skills/{id}/prerequisites`

**Quan hệ**

- Chuẩn bị mapping cho Question, Profile và Error.

**Tiêu chí hoàn thành**

- Có thể truy vấn graph demo.
- Không có self-loop/duplicate.

## Phase 4 — Learner Profile

**Mục tiêu**

Xây lõi lưu năng lực và thuật toán score độc lập.

**Công việc**

- LearnerSkillProfile và SkillEvidence.
- Mastery/Confidence/Forgetting calculators.
- API đọc profile.
- Unit test boundary và algorithm version.
- Service nhận evidence theo contract chung.

**Dữ liệu chính**

- LearnerSkillProfile, SkillEvidence.

**API chính**

- `GET /users/{id}/learner-profile`
- `GET /users/{id}/learner-profile/skills/{skillId}`

**Quan hệ**

- Cung cấp điểm đích để Quiz/Writing cập nhật.

**Tiêu chí hoàn thành**

- Có thể thêm evidence và quan sát profile thay đổi đúng công thức.
- Score luôn trong `[0,1]`.

## Phase 5 — Adaptive Quiz

**Mục tiêu**

Tạo luồng quiz hoàn chỉnh và cập nhật profile.

**Công việc**

- Lesson/Question Bank read flow.
- Quiz Session/Item.
- Candidate selection baseline.
- Answer, submit, scoring.
- Tạo SkillEvidence và cập nhật profile trong transaction.
- Test submit lặp và concurrent update.

**Dữ liệu chính**

- Lesson, Question, Options, mappings, QuizSession/Item.

**API chính**

- Create/get quiz.
- Save answer.
- Submit/result.

**Quan hệ**

- Đọc Skill Graph/Profile; ghi Evidence/Profile.

**Tiêu chí hoàn thành**

- Sai câu `에/에서` làm mastery đúng skill giảm.
- Không lộ đáp án trước submit.

## Phase 6 — Error Notebook

**Mục tiêu**

Biến lỗi quiz thành dữ liệu có thể theo dõi và luyện lại.

**Công việc**

- ErrorEntry với primary skill; ErrorEntrySkill để phase sau nếu cần liên kết nhiều skill.
- Error mapper từ quiz item.
- Merge repeated error.
- Review scheduling baseline.
- API list/detail/status.

**Dữ liệu chính**

- ErrorEntry.

**API chính**

- List/detail error.
- Update status.

**Quan hệ**

- Nhận từ Quiz; chuẩn bị đầu vào cho Recommendation/Review.

**Tiêu chí hoàn thành**

- Lỗi quiz tạo đúng entry.
- Lỗi lặp làm tăng occurrence thay vì nhân bản sai.

## Phase 7 — Recommendation

**Mục tiêu**

Sinh đề xuất có xếp hạng và lý do từ trạng thái người học.

**Công việc**

- Candidate generation.
- Recommendation scoring/breakdown.
- Prerequisite filtering.
- Refresh/list/status API.
- Tạo lesson/practice recommendation cho `에/에서`.
- Unit/integration test ranking.

**Dữ liệu chính**

- Recommendation.

**API chính**

- Refresh/list/update recommendation.

**Quan hệ**

- Đọc Goal/Profile/Error/Skill/Lesson/Question.

**Tiêu chí hoàn thành**

- Sau lỗi demo, đề xuất `에/에서` lên top với reason đúng.
- Kết quả xác định với cùng input.

## Phase 8 — AI mock

**Mục tiêu**

Thêm nguồn lỗi writing mà không phụ thuộc LLM thật.

**Công việc**

- `WritingCorrectionProvider` interface.
- Mock provider với fixture.
- WritingSubmission lưu input/output correction; ErrorEntry lưu lỗi chuẩn hóa.
- Mapping error → skill/evidence/error notebook.
- Test failure và unknown skill code.

**Dữ liệu chính**

- WritingSubmission, ErrorEntry. WritingError để phase sau nếu cần nhiều lỗi chi tiết.

**API chính**

- Submit/get writing correction.

**Quan hệ**

- Dùng cùng Profile/Error/Recommendation pipeline với quiz.

**Tiêu chí hoàn thành**

- `학교에 공부해요` được sửa ổn định.
- Mastery giảm với trọng số thấp hơn quiz.
- Lỗi được tạo hoặc merge.

## Phase 9 — Frontend

**Mục tiêu**

Xây giao diện tối thiểu để sử dụng và demo vòng lặp.

**Thứ tự màn hình**

1. Dashboard.
2. Adaptive Quiz.
3. Quiz Result.
4. Learner Skill Detail.
5. Error Notebook.
6. Recommendation cards.
7. Smart Review.
8. Writing Correction.
9. Learning Goal cơ bản.

**Công việc**

- React + Vite + Tailwind.
- API client và error/loading states.
- Không tính score ở frontend.
- Hiển thị reason của recommendation.
- Responsive web cơ bản, không làm mobile app.

**Quan hệ**

- Tích hợp các REST API đã ổn định.

**Tiêu chí hoàn thành**

- Chạy được ba luồng E2E.
- UI hiển thị rõ trạng thái trước/sau.

## Phase 10 — Testing và QA

**Mục tiêu**

Hoàn thiện bằng chứng chất lượng cho môn Kiểm thử và Đảm bảo chất lượng phần mềm.

**Công việc**

- Hoàn thiện unit/integration/API tests.
- Postman collection và environment.
- Boundary/negative/security tests.
- E2E cơ bản.
- Test report, defect log, traceability matrix.
- Docker Compose verification.

**Quan hệ**

- Kiểm tra xuyên tất cả module, đặc biệt loop cốt lõi.

**Tiêu chí hoàn thành**

- Không còn lỗi Critical/High.
- Core loop tests pass ổn định.
- Migration và deployment local tái lập được.

## Phase 11 — Demo

**Mục tiêu**

Chuẩn hóa dữ liệu và cách trình bày nguyên nhân–kết quả.

**Công việc**

- Seed/reset demo data an toàn.
- Diễn tập script `07_demo_script.md`.
- Chuẩn bị Swagger/Postman fallback.
- Chụp evidence test và sơ đồ kiến trúc.
- Kiểm tra thời lượng.

**Quan hệ**

- Tổng hợp thành quả của mọi phase.

**Tiêu chí hoàn thành**

- Demo sai `에/에서` → profile → error → recommendation → practice chạy xuyên suốt.
- Có thể giải thích công thức và test tương ứng.

## 3. Mốc ưu tiên

### Milestone A — Adaptive core

Hoàn thành Phase 0–5. Có quiz cập nhật learner profile.

### Milestone B — Closed learning loop

Hoàn thành Phase 6–7 và Smart Review tối thiểu. Có error và recommendation.

### Milestone C — MVP usable

Hoàn thành Phase 8–9. Có writing mock và frontend.

### Milestone D — Submission ready

Hoàn thành Phase 10–11. Có test evidence, Docker Compose và demo ổn định.

## 4. Những việc cố ý hoãn

- Spring Security + JWT: bổ sung sau khi core API ổn định, nhưng thiết kế ownership ngay từ đầu.
- LLM thật: chỉ thay provider sau khi mock contract và test ổn định.
- Tối ưu recommendation bằng ML: cần dữ liệu thật.
- Microservices: không cần cho quy mô đồ án MVP.
- Pronunciation, voice, payment, mobile và teacher dashboard nâng cao: ngoài scope.

## 5. Definition of Done chung cho một module

- Yêu cầu và API khớp tài liệu hoặc tài liệu được cập nhật.
- Entity/migration và validation hoàn chỉnh.
- Có unit test cho rule chính.
- Có integration/API test cho happy path và negative path.
- Không lộ entity trực tiếp qua API.
- Error response nhất quán.
- Dữ liệu demo và Swagger mô tả được.
- Quan hệ với vòng lặp thích nghi đã được kiểm tra.
