# 05. Thuật toán thích nghi MVP

## 1. Mục tiêu

Thuật toán MVP cần minh bạch, dễ giải thích và có kết quả xác định để phục vụ kiểm thử. Đây chưa phải mô hình machine learning hoàn chỉnh. Các công thức là baseline có phiên bản (`algorithmVersion`) và có thể điều chỉnh sau khi thu thập dữ liệu.

Mọi score trong công thức đặc tả được chuẩn hóa trong `[0, 1]`.

> **Quy ước của backend MVP hiện tại:** các trường score thuộc Learner Profile, Dashboard, Smart Review và Recommendation được lưu và trả qua API theo thang `[0, 100]` (`api_score = normalized_score * 100`). Frontend hiển thị trực tiếp các giá trị này dưới dạng phần trăm và không nhân thêm `100`. Riêng `WritingCorrection.confidence` vẫn theo thang `[0, 1]` vì đây là độ tin cậy do AI/mock provider trả về. Khi hiện thực các công thức trong tài liệu này, backend phải chuyển score API về `[0, 1]` hoặc dùng công thức tương đương trên thang `[0, 100]`.

## 2. Dữ liệu đầu vào

- Kết quả câu hỏi: đúng/sai hoặc điểm phần trăm.
- Độ khó câu hỏi.
- Trọng số kỹ năng của câu hỏi.
- Nguồn bằng chứng: quiz, review hoặc writing.
- Thời gian kể từ lần luyện cuối.
- Số lượng và độ mới của lỗi.
- Mục tiêu học tập.
- Quan hệ prerequisite trong Skill Graph.

## 3. `mastery_score`

### 3.1. Ý nghĩa

`mastery_score` biểu diễn ước lượng hiện tại về mức làm chủ một kỹ năng:

- `0.00–0.39`: yếu.
- `0.40–0.59`: cần luyện thêm.
- `0.60–0.79`: đạt mức sử dụng cơ bản.
- `0.80–1.00`: tốt trong phạm vi dữ liệu đã quan sát.

Ngưỡng chỉ phục vụ UI và rule MVP, không phải chuẩn ngôn ngữ chính thức.

### 3.2. Giá trị khởi tạo

- Skill chưa có bằng chứng: `mastery_score = 0.30`.
- Nếu có diagnostic quiz, giá trị khởi tạo có thể được cập nhật từ kết quả.
- Không nên coi `0.30` là thất bại; confidence ban đầu thấp cho biết hệ thống chưa chắc chắn.

### 3.3. Cập nhật từ một evidence

Đặt:

- `m_old`: mastery hiện tại.
- `r`: kết quả trong `[0,1]`, đúng = 1, sai = 0.
- `d`: độ khó trong `[0,1]`.
- `w_skill`: trọng số skill trong câu hỏi.
- `w_source`: trọng số nguồn.
- `alpha`: learning rate cơ sở, đề xuất `0.25`.

Điểm evidence điều chỉnh theo độ khó:

```text
adjusted_result = clamp(r + (d - 0.5) * difficulty_bonus, 0, 1)
```

Với `difficulty_bonus = 0.20`:

- Làm đúng câu khó được tăng nhẹ.
- Làm sai câu dễ bị giảm mạnh hơn tương đối.

Hệ số cập nhật:

```text
effective_alpha = alpha * w_skill * w_source
```

Cập nhật:

```text
m_new = clamp(m_old + effective_alpha * (adjusted_result - m_old), 0, 1)
```

Trọng số nguồn đề xuất:

- Adaptive quiz: `1.00`.
- Smart review: `0.90`.
- Writing error mock: `0.60`.

Writing dùng trọng số thấp hơn vì việc mapping lỗi và độ tin cậy của AI/mock có thể không chính xác bằng câu hỏi có đáp án chuẩn.

### 3.4. Nhiều skill trong một câu

Với mỗi skill liên quan, tạo một evidence riêng. `w_skill` quyết định mức ảnh hưởng. Ví dụ:

- Skill chính `에서`: `0.8`.
- Trật tự câu: `0.2`.

Tổng trọng số nên bằng 1 hoặc được chuẩn hóa trước khi cập nhật.

## 4. `confidence_score`

### 4.1. Ý nghĩa

`confidence_score` cho biết mức tin cậy của `mastery_score`, không phải năng lực:

- Mastery thấp + confidence cao: có bằng chứng rõ người học đang yếu.
- Mastery cao + confidence thấp: chưa đủ bằng chứng để kết luận.

### 4.2. Công thức baseline

Đặt:

- `n_eff`: tổng trọng số evidence hiệu dụng, giới hạn tại `N_CAP`.
- `consistency`: mức nhất quán của các kết quả gần đây.
- `recency_factor`: mức độ mới của evidence gần nhất.

```text
quantity = min(n_eff / N_CAP, 1)
confidence = clamp(
    0.60 * quantity
  + 0.25 * consistency
  + 0.15 * recency_factor,
  0,
  1
)
```

Đề xuất:

- `N_CAP = 10`.
- `consistency = 1 - 4 * p * (1 - p)`, với `p` là tỷ lệ đúng có trọng số trong 10 evidence gần nhất. Giá trị cao khi bằng chứng nhất quán; tuy nhiên cần đọc cùng mastery.
- `recency_factor = exp(-days_since_last_evidence / 30)`.

Để tránh confidence cao giả tạo khi chỉ có một evidence, `quantity` luôn là thành phần lớn nhất.

Giá trị ban đầu: `confidence_score = 0.10`.

## 5. `forgetting_risk`

### 5.1. Ý nghĩa

`forgetting_risk` biểu diễn khả năng kỹ năng cần được ôn do thời gian trôi qua. Risk không trực tiếp ghi đè mastery; nó dùng để xếp lịch review và recommendation.

### 5.2. Công thức baseline

Đặt:

- `days`: số ngày từ lần luyện cuối.
- `m`: mastery.
- `c`: confidence.
- `stability_days`: khoảng ổn định ước lượng.

```text
stability_days = 2 + 28 * m * (0.5 + 0.5 * c)
forgetting_risk = clamp(1 - exp(-days / stability_days), 0, 1)
```

Ý nghĩa:

- Mastery và confidence cao làm `stability_days` dài hơn.
- Skill yếu hoặc chưa chắc chắn sẽ đến hạn sớm hơn.
- Skill chưa từng luyện có risk mặc định `0.50`, nhưng được phân biệt bằng confidence thấp.

Ngưỡng MVP:

- `< 0.35`: chưa cần ôn.
- `0.35–0.64`: nên ôn sớm.
- `>= 0.65`: ưu tiên ôn.

## 6. `recommendation_score`

### 6.1. Candidate

Các candidate trong MVP:

- Lesson gắn với skill yếu.
- Practice set gắn với lỗi gần đây.
- Smart review cho skill có forgetting risk cao.

Candidate bị loại nếu:

- Nội dung không published.
- Prerequisite bắt buộc chưa đạt và candidate không phải bài prerequisite.
- Recommendation tương tự vừa bị dismiss và còn trong cooldown.
- Không có đủ câu hỏi để tạo practice.

### 6.2. Thành phần điểm

Tất cả thành phần trong `[0,1]`:

```text
mastery_gap      = 1 - mastery_score
low_confidence   = 1 - confidence_score
forgetting_risk  = công thức mục 5
error_urgency    = min(
    0.5 * recent_error_count_normalized
  + 0.3 * severity_score
  + 0.2 * due_status,
  1
)
goal_relevance   = mức liên quan tới Learning Goal
prerequisite_fit = 1 nếu đủ prerequisite; thấp hơn nếu cần học prerequisite trước
```

Điểm:

```text
recommendation_score =
    0.30 * mastery_gap
  + 0.15 * low_confidence
  + 0.20 * forgetting_risk
  + 0.25 * error_urgency
  + 0.10 * goal_relevance
```

Sau đó:

```text
final_score = clamp(recommendation_score * prerequisite_fit, 0, 1)
```

Với lesson prerequisite cần học trước, engine nên tạo recommendation cho prerequisite thay vì chỉ hạ điểm skill đích.

### 6.3. Giải thích đề xuất

Engine lưu `scoreBreakdown`, `reasonCode`, `reasonText`. Rule chọn reason:

1. Nếu có lỗi gần đây lặp lại: `RECENT_REPEATED_ERROR`.
2. Nếu forgetting risk cao: `HIGH_FORGETTING_RISK`.
3. Nếu mastery thấp và confidence đủ: `LOW_MASTERY`.
4. Nếu confidence thấp: `NEED_MORE_EVIDENCE`.
5. Nếu prerequisite yếu: `PREREQUISITE_REQUIRED`.

Ví dụ:

> Bạn vừa nhầm `에/에서` hai lần và mastery của kỹ năng `에서` giảm còn 0.47. Hãy học lại bài “Phân biệt 에 và 에서”.

## 7. Update mastery sau quiz

Với mỗi `QuizSessionItem`:

1. Chấm `resultScore`.
2. Lấy các `QuestionSkill`.
3. Tạo `SkillEvidence` với source `QUIZ`.
4. Với từng skill, áp dụng công thức mastery.
5. Cập nhật counts, consecutive correct, last practiced.
6. Tính lại confidence.
7. Nếu sai, tạo/gộp Error Entry.
8. Sau toàn bộ session, tính recommendation.

Ví dụ sai câu dễ về `에서`:

```text
m_old = 0.62
r = 0
d = 0.30
w_skill = 1
w_source = 1
alpha = 0.25

adjusted_result = clamp(0 + (0.30 - 0.50) * 0.20, 0, 1) = 0
m_new = 0.62 + 0.25 * (0 - 0.62) = 0.465
```

Nếu mức giảm này quá mạnh khi triển khai, có thể giảm alpha xuống `0.15–0.20`; giá trị phải được cố định theo algorithm version và test.

## 8. Update mastery sau writing error

Writing Correction trả:

- skill mapping;
- severity;
- provider confidence;
- lỗi hay không.

Với lỗi viết:

```text
severity_weight:
LOW = 0.4
MEDIUM = 0.7
HIGH = 1.0

error_result = 1 - severity_weight
w_source = 0.60 * provider_confidence
```

Sau đó dùng công thức mastery chung:

```text
m_new = m_old + alpha * w_skill * w_source * (error_result - m_old)
```

Ví dụ lỗi `에/에서` severity medium, mock confidence `0.95`:

```text
error_result = 0.30
w_source = 0.60 * 0.95 = 0.57
```

Mức giảm sẽ nhẹ hơn quiz sai hoàn toàn. Writing đúng không nên tự động tăng mastery mạnh trong MVP, trừ khi mock/provider trả bằng chứng skill rõ ràng; có thể dùng `w_source = 0.30`.

## 9. Xử lý Error Notebook

Khi phát hiện lỗi:

1. Chuẩn hóa error type và primary skill.
2. Tìm lỗi mở tương tự của cùng user.
3. Nếu có, tăng `occurrenceCount`, cập nhật `lastOccurredAt`, severity và `nextReviewAt`.
4. Nếu không, tạo Error Entry mới.
5. Lịch ôn cơ bản:
   - Lỗi mới: sau 1 ngày.
   - Lặp lần 2: ôn ngay hoặc trong ngày.
   - Luyện đúng 2 lần liên tiếp: chuyển `RESOLVED`.
   - Sai lại sau resolved: mở lại và tăng occurrence.

## 10. Chọn câu hỏi cho Adaptive Quiz

Phân bổ 5 câu đề xuất:

- 40% kỹ năng mastery thấp.
- 30% lỗi gần đây hoặc skill có error urgency cao.
- 20% skill có forgetting risk cao.
- 10% skill mới hợp prerequisite.

Quy tắc:

- Không lặp cùng question trong một session.
- Độ khó mục tiêu gần mastery hiện tại, ví dụ `difficulty ∈ [m - 0.2, m + 0.2]`.
- Nếu không đủ candidate, nới khoảng độ khó.
- Seed ngẫu nhiên có thể cố định trong test.

## 11. Boundary và tính ổn định

- Mọi score phải `clamp(0,1)`.
- Không chia cho 0 khi chưa có evidence.
- `days_since_last_evidence` không âm.
- Không cập nhật hai lần từ cùng source item.
- Dùng decimal hoặc làm tròn nhất quán, ví dụ 4 chữ số thập phân trong DB.
- Lưu `algorithmVersion`, ví dụ `baseline-v1`.
- Test các ngưỡng `0`, `0.39`, `0.40`, `0.59`, `0.60`, `0.79`, `0.80`, `1`.

## 12. Giới hạn của baseline

- Công thức chưa được hiệu chỉnh bằng dữ liệu người học thật.
- Confidence là heuristic, không phải xác suất thống kê chuẩn.
- Forgetting risk chưa dùng mô hình spaced repetition tiên tiến.
- Writing mock chỉ chứng minh integration contract.
- Không nên tuyên bố score tương đương TOPIK hoặc CEFR.
