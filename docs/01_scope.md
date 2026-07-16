# 01. Phạm vi MVP

## 1. Tổng quan

Korean Adaptive Learning Platform là nền tảng học tiếng Hàn sơ cấp dành cho người Việt. Giá trị cốt lõi của hệ thống không nằm ở việc quản lý bài học theo kiểu CRUD, mà ở vòng lặp học thích nghi:

1. Người học làm quiz hoặc viết câu.
2. Hệ thống phân tích kết quả và lỗi sai theo kỹ năng.
3. Hệ thống cập nhật `Learner Profile`.
4. Lỗi có ý nghĩa được lưu vào `Error Notebook`.
5. `Recommendation Engine` đề xuất nội dung phù hợp.
6. Người học luyện lại và hệ thống tiếp tục cập nhật hồ sơ.

MVP cần chứng minh được vòng lặp trên hoạt động xuyên suốt, giải thích được nguyên nhân của đề xuất và có thể kiểm thử.

## 2. Đối tượng và giả định

- Đối tượng chính: người Việt mới học tiếng Hàn, trình độ sơ cấp.
- Phạm vi kiến thức: một tập kỹ năng nhỏ, đủ để minh họa quan hệ tiên quyết và học thích nghi.
- Ngôn ngữ giao diện và giải thích lỗi: tiếng Việt.
- Một người học có một mục tiêu học tập đang hoạt động tại một thời điểm.
- AI Writing Correction trong MVP là dịch vụ mock, trả kết quả có cấu trúc và xác định trước.
- Xác thực JWT được thiết kế để bổ sung sau, chưa triển khai trong bước đầu.

## 3. Tiêu chí thành công của MVP

- Có thể thiết lập mục tiêu học tập.
- Có Skill Graph tiếng Hàn sơ cấp với quan hệ tiên quyết.
- Quiz chọn câu hỏi dựa trên hồ sơ kỹ năng thay vì chỉ chọn ngẫu nhiên.
- Sau khi nộp quiz, kết quả làm thay đổi `mastery_score` và `confidence_score`.
- Lỗi trợ từ hoặc lỗi viết được phân loại và lưu vào Error Notebook.
- Recommendation Engine sinh được đề xuất có lý do.
- Smart Review ưu tiên lỗi chưa khắc phục và kỹ năng có nguy cơ quên cao.
- Dashboard thể hiện tiến độ, kỹ năng yếu, lỗi gần đây và đề xuất.
- Có kiểm thử chứng minh luồng dữ liệu từ kết quả học đến đề xuất.

## 4. Các module trong MVP

### 4.1. User & Learning Goal

**Mục tiêu**

Quản lý thông tin người học và mục tiêu để cá nhân hóa mức độ, nội dung ưu tiên và nhịp học.

**Dữ liệu chính**

- User: tên hiển thị, email, trạng thái.
- Learning Goal: mục tiêu, trình độ đầu vào, số phút học mỗi ngày, ngày mục tiêu, trạng thái.

**API dự kiến**

- `POST /api/v1/users`
- `GET /api/v1/users/{userId}`
- `POST /api/v1/users/{userId}/learning-goals`
- `GET /api/v1/users/{userId}/learning-goals/active`
- `PUT /api/v1/learning-goals/{goalId}`

**Quan hệ với module khác**

- Cung cấp người sở hữu Learner Profile, Error Notebook và lịch sử học.
- Learning Goal ảnh hưởng trọng số Recommendation Engine và nội dung Dashboard.

### 4.2. Skill Graph tiếng Hàn sơ cấp

**Mục tiêu**

Mô hình hóa năng lực thành các kỹ năng nhỏ và quan hệ tiên quyết để hệ thống biết người học yếu ở đâu và nên học gì trước.

**Dữ liệu chính**

- Skill: mã, tên, loại, mô tả, cấp độ.
- Skill Prerequisite: kỹ năng trước, kỹ năng sau, mức độ bắt buộc.
- Ví dụ kỹ năng: bảng chữ cái, trật tự SOV, trợ từ `은/는`, `이/가`, `을/를`, `에`, `에서`.

**API dự kiến**

- `GET /api/v1/skills`
- `GET /api/v1/skills/{skillId}`
- `GET /api/v1/skills/{skillId}/prerequisites`
- API quản trị tạo/sửa skill được để sau hoặc nạp bằng migration/seed data.

**Quan hệ với module khác**

- Lesson, Question và Writing Error được gắn với Skill.
- Learner Profile lưu năng lực theo Skill.
- Quiz và Recommendation Engine dùng quan hệ tiên quyết để chọn nội dung hợp lệ.

### 4.3. Lesson & Question Bank

**Mục tiêu**

Cung cấp nội dung học và câu hỏi có gắn kỹ năng, độ khó, đáp án và giải thích.

**Dữ liệu chính**

- Lesson: tiêu đề, nội dung, cấp độ, trạng thái xuất bản.
- Lesson Skill: kỹ năng được dạy và vai trò chính/phụ.
- Question: loại câu hỏi, nội dung, độ khó, đáp án, giải thích.
- Question Option: các lựa chọn cho câu trắc nghiệm.
- Question Skill: kỹ năng được đánh giá và trọng số.

**API dự kiến**

- `GET /api/v1/lessons`
- `GET /api/v1/lessons/{lessonId}`
- `GET /api/v1/questions/{questionId}`
- API quản trị ngân hàng câu hỏi không phải trọng tâm giao diện MVP.

**Quan hệ với module khác**

- Skill Graph xác định kỹ năng của bài học và câu hỏi.
- Adaptive Quiz lấy câu từ Question Bank.
- Recommendation Engine đề xuất Lesson hoặc tập câu hỏi.

### 4.4. Adaptive Quiz

**Mục tiêu**

Tạo phiên quiz phù hợp với kỹ năng yếu, kỹ năng cần ôn và độ khó hiện tại; chấm điểm và phát sinh sự kiện cập nhật hồ sơ.

**Dữ liệu chính**

- Quiz Session: người học, mục đích, trạng thái, thời điểm.
- Quiz Attempt Item: câu hỏi, đáp án đã chọn, đúng/sai, thời gian trả lời, điểm.
- Skill Evidence: bằng chứng đúng/sai sinh ra từ từng câu hỏi.

**API dự kiến**

- `POST /api/v1/users/{userId}/quiz-sessions`
- `GET /api/v1/quiz-sessions/{sessionId}`
- `POST /api/v1/quiz-sessions/{sessionId}/answers`
- `POST /api/v1/quiz-sessions/{sessionId}/submit`
- `GET /api/v1/quiz-sessions/{sessionId}/result`

**Quan hệ với module khác**

- Dùng Learner Profile, Skill Graph và Question Bank để tạo quiz.
- Khi nộp bài, cập nhật Learner Profile và Error Notebook.
- Kết quả mới kích hoạt việc tính lại Recommendation.

### 4.5. Learner Profile

**Mục tiêu**

Lưu trạng thái năng lực hiện tại của từng người học theo từng kỹ năng, kèm mức độ tin cậy và thông tin ôn tập.

**Dữ liệu chính**

- Learner Skill Profile: `mastery_score`, `confidence_score`, lần luyện gần nhất, số lần đúng/sai, chuỗi đúng liên tiếp.
- Learner Profile Summary: tiến độ tổng quan và kỹ năng yếu.
- Skill Evidence Log: nguồn bằng chứng từ quiz, writing hoặc review.

**API dự kiến**

- `GET /api/v1/users/{userId}/learner-profile`
- `GET /api/v1/users/{userId}/learner-profile/skills`
- `GET /api/v1/users/{userId}/learner-profile/skills/{skillId}`

**Quan hệ với module khác**

- Nhận bằng chứng từ Adaptive Quiz và Writing Correction.
- Là đầu vào chính của Recommendation Engine, Smart Review và Dashboard.

### 4.6. Error Notebook

**Mục tiêu**

Lưu các lỗi có ý nghĩa để người học hiểu mẫu lỗi lặp lại, xem giải thích và luyện lại.

**Dữ liệu chính**

- Error Entry: loại lỗi, câu gốc, câu trả lời, đáp án/sửa đúng, giải thích tiếng Việt, trạng thái.
- Error Skill: kỹ năng liên quan.
- Số lần tái diễn, lần xuất hiện gần nhất, lần ôn tiếp theo.

**API dự kiến**

- `GET /api/v1/users/{userId}/errors`
- `GET /api/v1/errors/{errorId}`
- `PATCH /api/v1/errors/{errorId}/status`
- `POST /api/v1/errors/{errorId}/practice`

**Quan hệ với module khác**

- Nhận lỗi từ quiz và Writing Correction.
- Cung cấp dữ liệu cho Smart Review và Recommendation Engine.
- Bài luyện lại tạo ra bằng chứng mới cho Learner Profile.

### 4.7. Recommendation Engine

**Mục tiêu**

Xếp hạng nội dung phù hợp tiếp theo và cung cấp lý do dễ hiểu, có thể kiểm thử.

**Dữ liệu chính**

- Recommendation: loại nội dung, nội dung đích, điểm, lý do, trạng thái, thời hạn.
- Recommendation Candidate: skill, lesson hoặc practice set được xem xét.
- Các tín hiệu: mastery, confidence, forgetting risk, lỗi gần đây, mục tiêu học.

**API dự kiến**

- `POST /api/v1/users/{userId}/recommendations/refresh`
- `GET /api/v1/users/{userId}/recommendations`
- `PATCH /api/v1/recommendations/{recommendationId}`

**Quan hệ với module khác**

- Đọc Learner Profile, Error Notebook, Skill Graph và Learning Goal.
- Đề xuất Lesson, Smart Review hoặc Practice Set.
- Trạng thái tương tác được hiển thị trên Dashboard.

### 4.8. Smart Review cơ bản

**Mục tiêu**

Tạo tập ôn ngắn dựa trên lỗi chưa khắc phục và kỹ năng có nguy cơ quên cao.

**Dữ liệu chính**

- Tái sử dụng Quiz Session với `purpose = REVIEW` hoặc `ERROR_PRACTICE`.
- Quiz Session Item: câu hỏi hoặc lỗi cần luyện.
- Lịch ôn: thời điểm đến hạn và mức ưu tiên.

**API dự kiến**

- `POST /api/v1/users/{userId}/quiz-sessions` với purpose `REVIEW` hoặc `ERROR_PRACTICE`
- `GET /api/v1/quiz-sessions/{sessionId}`
- `POST /api/v1/quiz-sessions/{sessionId}/answers`
- `POST /api/v1/quiz-sessions/{sessionId}/submit`

**Quan hệ với module khác**

- Dùng Error Notebook, forgetting risk và Question Bank.
- Kết quả ôn cập nhật Learner Profile và trạng thái lỗi.

### 4.9. AI Writing Correction bản mock

**Mục tiêu**

Mô phỏng quy trình nhận câu tiếng Hàn, phân tích lỗi có cấu trúc và đưa bằng chứng vào vòng lặp thích nghi mà chưa phụ thuộc LLM thật.

**Dữ liệu chính**

- Writing Submission: đề bài, câu người học, câu sửa, phản hồi tổng quát và trạng thái xử lý.
- Error Entry: bản ghi lỗi chuẩn hóa được đưa vào Error Notebook.
- Writing Error: entity mở rộng ở phase sau nếu cần lưu nhiều lỗi chi tiết trong một bài viết.

**API dự kiến**

- `POST /api/v1/users/{userId}/writing-submissions`
- `GET /api/v1/writing-submissions/{submissionId}`

**Quan hệ với module khác**

- Mapping lỗi viết sang Skill.
- Cập nhật Learner Profile với trọng số thận trọng hơn quiz.
- Lưu lỗi phù hợp vào Error Notebook và kích hoạt Recommendation.

### 4.10. Dashboard người học

**Mục tiêu**

Tóm tắt tình trạng học và đưa hành động tiếp theo rõ ràng.

**Dữ liệu chính**

- Tiến độ mục tiêu.
- Kỹ năng mạnh/yếu.
- Lỗi gần đây và lỗi đến hạn ôn.
- Đề xuất ưu tiên.
- Hoạt động gần đây.

**API dự kiến**

- `GET /api/v1/users/{userId}/dashboard`

**Quan hệ với module khác**

- Tổng hợp dữ liệu từ Learning Goal, Learner Profile, Error Notebook, Recommendation và lịch sử quiz/review.

## 5. Ngoài phạm vi MVP

- Đánh giá phát âm và giọng nói thời gian thực.
- Mobile app native.
- Thanh toán và gói thuê bao.
- Nội dung đầy đủ TOPIK 1–6.
- Teacher dashboard nâng cao.
- Microservices, message broker hoặc hạ tầng phân tán phức tạp.
- LLM thật và prompt orchestration nâng cao.
- Gamification phức tạp, mạng xã hội hoặc lớp học trực tuyến.

## 6. Nguyên tắc kiểm soát phạm vi

- Ưu tiên một luồng dọc hoàn chỉnh hơn nhiều chức năng rời rạc.
- Thuật toán MVP phải minh bạch, xác định được và dễ kiểm thử.
- Chỉ thêm entity hoặc API khi phục vụ trực tiếp vòng lặp thích nghi.
- Dữ liệu nội dung có thể seed ở mức nhỏ, tập trung vào trợ từ và ngữ pháp sơ cấp.
- Mọi đề xuất phải có `reason` để giải thích cho người học và phục vụ kiểm thử.
