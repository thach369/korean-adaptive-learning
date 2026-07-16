# 07. Kịch bản demo MVP

## 1. Mục tiêu demo

Chứng minh hệ thống là nền tảng học thích nghi, không phải website CRUD. Demo phải làm rõ chuỗi nguyên nhân–kết quả:

```text
Sai trợ từ 에/에서
→ tạo bằng chứng sai
→ mastery kỹ năng 에서 giảm
→ lỗi được lưu vào Error Notebook
→ Recommendation Engine đề xuất bài học/luyện tập
→ hệ thống tạo bài luyện
→ kết quả luyện lại cập nhật hồ sơ
```

Thời lượng đề xuất: 8–12 phút.

## 2. Dữ liệu chuẩn bị

- User demo: Nguyễn Minh.
- Goal: giao tiếp tiếng Hàn cơ bản, 20 phút/ngày.
- Skill:
  - `PARTICLE_E_DESTINATION_TIME`
  - `PARTICLE_ESEO_ACTION_LOCATION`
- Mastery ban đầu của skill `에서`: `0.62`.
- Confidence ban đầu: khoảng `0.55`.
- Lesson: “Phân biệt 에 và 에서”.
- Adaptive quiz 5 câu, có câu:

> 저는 학교___ 공부해요.  
> A. 에  
> B. 에서

- Đáp án đúng: `에서`.
- Không có Error Entry mở về lỗi này trước demo.

## 3. Các module xuất hiện

| Module | Mục tiêu trong demo | Dữ liệu chính | API dự kiến | Quan hệ |
|---|---|---|---|---|
| User & Goal | Xác định ngữ cảnh | User, Goal | dashboard/active goal | Tạo tín hiệu mục tiêu |
| Skill Graph | Chỉ rõ kỹ năng bị ảnh hưởng | Skill `에서` | skill detail | Liên kết question/profile/error |
| Adaptive Quiz | Tạo lỗi có kiểm soát | Session, answer | create/answer/submit | Sinh evidence |
| Learner Profile | Thể hiện thay đổi năng lực | mastery/confidence | profile skill | Đầu vào recommendation |
| Error Notebook | Lưu lỗi và giải thích | Error Entry | list/detail | Nguồn cho review |
| Recommendation | Đề xuất hành động | score/reason | refresh/list | Chọn lesson/practice |
| Smart Review | Tạo bài luyện lại | Quiz Session purpose `ERROR_PRACTICE` | create/submit quiz session | Tạo evidence mới |
| Dashboard | Tổng hợp kết quả | Read model | dashboard | Hiển thị toàn vòng lặp |

## 4. Kịch bản chi tiết

### Bước 1: Giới thiệu Dashboard ban đầu

**Thao tác**

Mở Dashboard của Nguyễn Minh.

**Nói**

> Người học có mục tiêu giao tiếp cơ bản và hồ sơ năng lực theo từng kỹ năng. Trước khi làm bài, mastery của kỹ năng dùng `에서` là 0.62, chưa phải kỹ năng yếu nhất.

**Kết quả mong đợi**

- Goal hiển thị 20 phút/ngày.
- Skill `에서` có mastery 0.62.
- Chưa có lỗi mở về `에/에서`.

**Ý nghĩa**

Thiết lập trạng thái trước để so sánh sau lỗi.

### Bước 2: Bắt đầu Adaptive Quiz

**Thao tác**

Chọn “Làm quiz thích nghi”.

**API minh họa**

`POST /api/v1/users/1/quiz-sessions`

```json
{
  "purpose": "ADAPTIVE",
  "questionCount": 5
}
```

**Nói**

> Câu hỏi được chọn dựa trên Learner Profile, lỗi trước đây và nguy cơ quên; không chỉ lấy ngẫu nhiên toàn bộ ngân hàng câu hỏi.

**Kết quả mong đợi**

- Tạo Quiz Session `IN_PROGRESS`.
- Có câu kiểm tra phân biệt `에/에서`.

### Bước 3: Cố ý trả lời sai `에/에서`

**Thao tác**

Với câu `저는 학교___ 공부해요`, chọn `에`.

**Nói**

> Người học nhầm `에`, thường dùng cho đích đến hoặc thời điểm, với `에서`, dùng cho nơi diễn ra hành động.

**Kết quả mong đợi**

- Answer được lưu nhưng chưa cập nhật profile trước khi submit.

### Bước 4: Submit quiz

**Thao tác**

Nộp quiz.

**API minh họa**

`POST /api/v1/quiz-sessions/100/submit`

**Kết quả mong đợi**

- Câu được đánh dấu sai.
- Hiển thị đáp án `에서`.
- Giải thích: `공부하다` là hành động diễn ra ở trường nên dùng `에서`.
- Response có `skillChanges`.

**Nói**

> Khi submit, hệ thống biến kết quả câu hỏi thành bằng chứng cho skill tương ứng. Vì đây là câu có đáp án chuẩn, evidence từ quiz có trọng số cao.

### Bước 5: Quan sát Learner Profile thay đổi

**Thao tác**

Mở chi tiết skill `PARTICLE_ESEO_ACTION_LOCATION`.

**Trạng thái trước**

```text
mastery_score    = 0.62
confidence_score = 0.55
```

**Trạng thái sau minh họa**

```text
mastery_score    ≈ 0.47–0.52
confidence_score tăng hoặc được tính lại theo evidence
incorrect_count  tăng 1
last_practiced_at được cập nhật
```

**Nói**

> Sai câu hỏi là nguyên nhân trực tiếp làm mastery của skill `에서` giảm. Confidence không đồng nghĩa với năng lực; nó chỉ cho biết hệ thống có bao nhiêu bằng chứng để tin vào ước lượng.

**Kết quả mong đợi**

- Có evidence trỏ về quiz item.
- Không ảnh hưởng sai sang skill không liên quan.

### Bước 6: Mở Error Notebook

**Thao tác**

Mở danh sách lỗi.

**Kết quả mong đợi**

Một Error Entry mới:

```text
Loại lỗi: Nhầm trợ từ
Câu: 저는 학교___ 공부해요.
Đã trả lời: 에
Đáp án: 에서
Giải thích: Dùng 에서 cho nơi diễn ra hành động.
Skill: PARTICLE_ESEO_ACTION_LOCATION
Trạng thái: OPEN
Số lần: 1
```

**Nói**

> Hệ thống không chỉ báo sai rồi bỏ qua. Lỗi được lưu cùng skill, lời giải thích và lịch ôn để có thể xử lý lại.

### Bước 7: Quan sát Recommendation

**Thao tác**

Quay lại Dashboard hoặc mở danh sách đề xuất.

**Kết quả mong đợi**

Đề xuất đứng đầu:

- Học lại lesson “Phân biệt 에 và 에서”; hoặc
- Tạo bài luyện lỗi `에/에서`.

Reason:

> Bạn vừa nhầm `에/에서` và mastery của kỹ năng này đang thấp.

Score breakdown có:

- mastery gap tăng;
- error urgency cao do lỗi mới;
- goal relevance;
- forgetting risk hiện tại.

**Nói**

> Recommendation Engine đọc profile vừa cập nhật và Error Notebook. Vì vậy đề xuất mới là kết quả của lỗi vừa xảy ra, không phải nội dung gắn cứng trên giao diện.

### Bước 8: Tạo bài luyện

**Thao tác**

Nhấn “Luyện lỗi này”.

**API minh họa**

`POST /api/v1/users/1/quiz-sessions`

```json
{
  "purpose": "ERROR_PRACTICE",
  "errorId": 301,
  "questionCount": 3
}
```

**Kết quả mong đợi**

- Tạo Quiz Session purpose `ERROR_PRACTICE` gồm 3 câu phân biệt `에/에서`.
- Các câu lấy từ Question Bank và gắn với cùng skill.
- Error chuyển sang `REVIEWING` nếu policy áp dụng.

**Nói**

> Smart Review biến lỗi đã lưu thành một hành động học cụ thể.

### Bước 9: Làm đúng bài luyện

**Thao tác**

Trả lời đúng các câu và submit.

**Kết quả mong đợi**

- Review score cao.
- Tạo evidence source `REVIEW`.
- Mastery `에서` tăng.
- Error được cập nhật tiến độ; sau đủ số lần đúng có thể chuyển `RESOLVED`.
- Recommendation cũ chuyển `COMPLETED` hoặc giảm ưu tiên.

**Nói**

> Bài luyện lại đóng vòng lặp. Kết quả mới tiếp tục thay đổi hồ sơ, lỗi và đề xuất.

### Bước 10: Tổng kết Dashboard

**Thao tác**

Mở lại Dashboard.

**Kết quả mong đợi**

- Activity có quiz và review.
- Mastery skill `에서` phản ánh cả lỗi và lần luyện đúng.
- Error status mới.
- Recommendation tiếp theo được tính từ trạng thái mới.

**Thông điệp kết thúc**

> Điểm chính của hệ thống là mỗi hành động học tạo bằng chứng, bằng chứng cập nhật mô hình người học, và mô hình đó quyết định nội dung tiếp theo.

## 5. Nhánh demo Writing Correction mock

Nếu còn thời gian, thực hiện thêm:

1. Nhập `저는 학교에 공부해요.`
2. Mock AI sửa thành `저는 학교에서 공부해요.`
3. Hiển thị lỗi trợ từ và giải thích tiếng Việt.
4. Writing evidence làm mastery giảm nhẹ hơn quiz.
5. Error được tạo/gộp với lỗi trước, `occurrenceCount` tăng.
6. Recommendation tăng ưu tiên vì lỗi lặp lại từ hai nguồn.

Thông điệp:

> Quiz và writing dùng hai nguồn bằng chứng khác nhau nhưng cùng cập nhật một Learner Profile và Error Notebook.

## 6. Checklist trước demo

- Docker Compose khởi động được từ trạng thái sạch.
- Flyway seed đủ user, skill, lesson và question.
- Score ban đầu đã biết để so sánh.
- Mock AI fixture trả kết quả ổn định.
- Không có lỗi cũ làm sai occurrence count.
- API Swagger và Postman sẵn sàng làm phương án dự phòng.
- Có dữ liệu dự phòng nếu UI gặp sự cố.
- Kiểm tra tiếng Hàn hiển thị đúng font/encoding.

## 7. Các lỗi cần tránh khi trình bày

- Chỉ demo CRUD lesson/question mà không cho thấy profile thay đổi.
- Nói “AI đề xuất” trong khi MVP dùng rule-based engine.
- Không giải thích vì sao recommendation xuất hiện.
- Dùng score thay đổi ngẫu nhiên, không khớp công thức.
- Tạo sẵn recommendation cố định không liên hệ với lỗi.
- Mở rộng sang phát âm, payment hoặc TOPIK đầy đủ làm loãng mục tiêu.
