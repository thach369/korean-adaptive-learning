# 04. Bản nháp REST API

## 1. Quy ước chung

- Business API base URL: `/api/v1`
- Health check: `GET /api/health`
- Content-Type: `application/json`
- JSON dùng `camelCase`.
- ID trong ví dụ là số nguyên.
- Thời gian dùng ISO-8601.
- Phản hồi lỗi thống nhất:

```json
{
  "timestamp": "2026-07-16T08:30:00Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "Dữ liệu không hợp lệ.",
  "fieldErrors": {
    "dailyMinutes": "Phải nằm trong khoảng 5 đến 180."
  },
  "path": "/api/v1/users/1/learning-goals"
}
```

## 2. User & Learning Goal

**Mục tiêu:** tạo ngữ cảnh người học và mục tiêu cá nhân hóa.  
**Dữ liệu chính:** user, active goal.  
**Quan hệ:** sở hữu profile/errors; goal ảnh hưởng recommendation.

| Method | Endpoint | Request body | Response body | Ghi chú |
|---|---|---|---|---|
| `POST` | `/users` | `{"email":"demo@example.com","displayName":"Minh"}` | `201` + `{"id":1,"email":"...","displayName":"Minh","status":"ACTIVE"}` | Chưa yêu cầu JWT trong bước đầu |
| `GET` | `/users/{userId}` | Không | `200` + thông tin user | `404` nếu không tồn tại |
| `POST` | `/users/{userId}/learning-goals` | `{"goalType":"BASIC_COMMUNICATION","initialLevel":"BEGINNER","dailyMinutes":20,"targetDate":"2026-12-31"}` | `201` + goal | `409` nếu đã có goal active |
| `GET` | `/users/{userId}/learning-goals/active` | Không | `200` + active goal | `404` nếu chưa thiết lập |
| `PUT` | `/learning-goals/{goalId}` | Các trường goal được phép sửa | `200` + goal mới | Validate thời lượng/ngày và target date |

## 3. Skill Graph

**Mục tiêu:** cung cấp taxonomy kỹ năng và prerequisite.  
**Dữ liệu chính:** skill, skill prerequisite.  
**Quan hệ:** được tham chiếu bởi lesson, question, profile, error và recommendation.

| Method | Endpoint | Request body | Response body | Ghi chú |
|---|---|---|---|---|
| `GET` | `/skills?category=GRAMMAR&level=1` | Không | `200` + danh sách skill | Hỗ trợ filter đơn giản |
| `GET` | `/skills/{skillId}` | Không | `200` + skill | Có thể kèm số lesson/question |
| `GET` | `/skills/{skillId}/prerequisites` | Không | `200` + danh sách prerequisite và required mastery | Dùng cho giải thích lộ trình |

Ví dụ response:

```json
{
  "id": 12,
  "code": "PARTICLE_ESEO_ACTION_LOCATION",
  "nameVi": "Trợ từ 에서 chỉ nơi diễn ra hành động",
  "category": "GRAMMAR",
  "level": 1,
  "prerequisites": [
    {
      "skillId": 10,
      "code": "BASIC_SENTENCE_ORDER",
      "requiredMastery": 0.6
    }
  ]
}
```

## 4. Lesson & Question Bank

**Mục tiêu:** cung cấp nội dung và câu hỏi có metadata.  
**Dữ liệu chính:** lesson, question, option, skill mapping.  
**Quan hệ:** được Quiz/Review lựa chọn và Recommendation đề xuất.

| Method | Endpoint | Request body | Response body | Ghi chú |
|---|---|---|---|---|
| `GET` | `/lessons?skillId=12&status=PUBLISHED` | Không | `200` + danh sách lesson rút gọn | Có phân trang |
| `GET` | `/lessons/{lessonId}` | Không | `200` + nội dung lesson và skills | Chỉ trả bài published cho learner |
| `GET` | `/questions/{questionId}` | Không | `200` + prompt/options | Không trả đáp án đúng khi đang làm bài |

## 5. Adaptive Quiz

**Mục tiêu:** tạo quiz thích nghi, nhận câu trả lời và chấm bài.  
**Dữ liệu chính:** quiz session, session item, evidence.  
**Quan hệ:** đọc profile/question; cập nhật profile/error/recommendation.

| Method | Endpoint | Request body | Response body | Ghi chú |
|---|---|---|---|---|
| `POST` | `/users/{userId}/quiz-sessions` | `{"purpose":"ADAPTIVE","questionCount":5}` | `201` + session và items | Chọn câu dựa trên profile; giới hạn 3–20 câu |
| `GET` | `/quiz-sessions/{sessionId}` | Không | `200` + session hiện tại | Không lộ correct answer |
| `POST` | `/quiz-sessions/{sessionId}/answers` | `{"itemId":501,"answer":"에","responseTimeMs":8500}` | `200` + trạng thái item đã lưu | Có thể sửa trước submit |
| `POST` | `/quiz-sessions/{sessionId}/submit` | `{}` | `200` + kết quả tổng hợp | Idempotent theo trạng thái; lần hai trả cùng result hoặc `409` theo quyết định triển khai |
| `GET` | `/quiz-sessions/{sessionId}/result` | Không | `200` + kết quả chi tiết | Chỉ có sau submit |

Ví dụ tạo quiz:

```json
{
  "purpose": "ADAPTIVE",
  "questionCount": 5,
  "focusSkillIds": [11, 12]
}
```

Ví dụ kết quả:

```json
{
  "sessionId": 100,
  "score": 0.6,
  "status": "SUBMITTED",
  "items": [
    {
      "itemId": 501,
      "correct": false,
      "learnerAnswer": "에",
      "correctAnswer": "에서",
      "explanation": "에서 dùng cho nơi diễn ra hành động."
    }
  ],
  "skillChanges": [
    {
      "skillId": 12,
      "masteryBefore": 0.62,
      "masteryAfter": 0.51,
      "confidenceAfter": 0.58
    }
  ],
  "createdErrorIds": [301],
  "recommendationsRefreshed": true
}
```

## 6. Learner Profile

**Mục tiêu:** hiển thị trạng thái năng lực theo skill.  
**Dữ liệu chính:** mastery, confidence, counts, review date.  
**Quan hệ:** nhận evidence từ quiz/writing/review; cấp dữ liệu cho adaptive logic.

| Method | Endpoint | Request body | Response body | Ghi chú |
|---|---|---|---|---|
| `GET` | `/users/{userId}/learner-profile` | Không | `200` + summary, strongest/weakest skills | Read-only |
| `GET` | `/users/{userId}/learner-profile/skills` | Không | `200` + danh sách skill profile | Filter theo weak/due có thể bổ sung |
| `GET` | `/users/{userId}/learner-profile/skills/{skillId}` | Không | `200` + profile và evidence gần đây | Không cho client tự sửa score |

Ví dụ response skill:

```json
{
  "skillId": 12,
  "skillCode": "PARTICLE_ESEO_ACTION_LOCATION",
  "masteryScore": 0.51,
  "confidenceScore": 0.58,
  "correctCount": 3,
  "incorrectCount": 3,
  "lastPracticedAt": "2026-07-16T08:30:00Z",
  "forgettingRisk": 0.12,
  "levelLabel": "NEEDS_PRACTICE"
}
```

## 7. Error Notebook

**Mục tiêu:** cho phép xem, theo dõi và luyện lại lỗi.  
**Dữ liệu chính:** error entry, skills, occurrence, review schedule.  
**Quan hệ:** nhận lỗi từ quiz/writing; tạo đầu vào cho review/recommendation.

| Method | Endpoint | Request body | Response body | Ghi chú |
|---|---|---|---|---|
| `GET` | `/users/{userId}/errors?status=OPEN&page=0&size=20` | Không | `200` + trang lỗi | Có filter `skillId`, `sourceType`, `dueOnly` |
| `GET` | `/errors/{errorId}` | Không | `200` + chi tiết lỗi | Kiểm tra quyền sở hữu khi có auth |
| `PATCH` | `/errors/{errorId}/status` | `{"status":"REVIEWING"}` | `200` + error mới | Không cho `RESOLVED` tùy tiện nếu chọn auto-resolution |
| `POST` | `/errors/{errorId}/practice` | `{"questionCount":3}` | `201` + quiz session có purpose `ERROR_PRACTICE` | Endpoint tiện ích; nội bộ tái sử dụng Quiz Session |

## 8. Recommendation Engine

**Mục tiêu:** trả danh sách hành động học tiếp theo có xếp hạng và lý do.  
**Dữ liệu chính:** type, target, score, reason, breakdown.  
**Quan hệ:** tổng hợp goal/profile/error/skill/lesson/question.

| Method | Endpoint | Request body | Response body | Ghi chú |
|---|---|---|---|---|
| `POST` | `/users/{userId}/recommendations/refresh` | `{}` | `200` + danh sách recommendation mới | Dùng sau thay đổi profile hoặc thao tác demo |
| `GET` | `/users/{userId}/recommendations?limit=5` | Không | `200` + danh sách active đã xếp hạng | Limit 1–20 |
| `PATCH` | `/recommendations/{recommendationId}` | `{"status":"ACCEPTED"}` | `200` + recommendation | Status hợp lệ: accepted/dismissed/completed |

Ví dụ response:

```json
{
  "items": [
    {
      "id": 401,
      "type": "LESSON",
      "target": {
        "type": "LESSON",
        "id": 21,
        "title": "Phân biệt 에 và 에서"
      },
      "score": 0.86,
      "reasonCode": "RECENT_REPEATED_ERROR",
      "reasonText": "Bạn vừa nhầm 에/에서 và kỹ năng này đang có mastery thấp.",
      "scoreBreakdown": {
        "masteryGap": 0.49,
        "errorUrgency": 1.0,
        "forgettingRisk": 0.12,
        "goalRelevance": 0.8
      }
    }
  ]
}
```

## 9. Smart Review

**Mục tiêu:** tạo bài ôn từ lỗi đến hạn và forgetting risk.  
**Dữ liệu chính:** tái sử dụng quiz session và items với purpose `REVIEW` hoặc `ERROR_PRACTICE`.  
**Quan hệ:** dùng Error Notebook/Question Bank; cập nhật Profile. Phase đầu dùng resource `quiz-sessions`.

| Method | Endpoint | Request body | Response body | Ghi chú |
|---|---|---|---|---|
| `POST` | `/users/{userId}/quiz-sessions` | `{"purpose":"REVIEW","questionCount":5}` hoặc `{"purpose":"ERROR_PRACTICE","questionCount":3,"errorId":301}` | `201` + quiz session | Tái sử dụng session; có thể nhận `recommendationId` hoặc `errorId` |
| `GET` | `/quiz-sessions/{sessionId}` | Không | `200` + session/items | Không lộ đáp án |
| `POST` | `/quiz-sessions/{sessionId}/answers` | Giống quiz answer | `200` + trạng thái item | Chỉ khi in progress |
| `POST` | `/quiz-sessions/{sessionId}/submit` | `{}` | `200` + score, skill changes, resolved errors | Cập nhật vòng lặp |

## 10. AI Writing Correction mock

**Mục tiêu:** mô phỏng phân tích câu viết và tạo lỗi có cấu trúc.  
**Dữ liệu chính:** Writing Submission chứa input/output correction; Error Entry chứa lỗi chuẩn hóa. Writing Error để phase sau nếu cần chi tiết nhiều lỗi.  
**Quan hệ:** cập nhật Profile, Error Notebook và Recommendation.

| Method | Endpoint | Request body | Response body | Ghi chú |
|---|---|---|---|---|
| `POST` | `/users/{userId}/writing-submissions` | `{"prompt":"Hãy viết câu: Tôi học ở trường.","learnerText":"저는 학교에 공부해요."}` | `201` + correction hoàn chỉnh | Mock xử lý đồng bộ trong MVP |
| `GET` | `/writing-submissions/{submissionId}` | Không | `200` + submission/correction/errors | Chuẩn bị cho xử lý async sau này |

Ví dụ response:

```json
{
  "id": 601,
  "status": "COMPLETED",
  "learnerText": "저는 학교에 공부해요.",
  "correctedText": "저는 학교에서 공부해요.",
  "overallFeedback": "Câu dễ hiểu nhưng cần sửa trợ từ chỉ nơi diễn ra hành động.",
  "errors": [
    {
      "errorType": "PARTICLE_CONFUSION",
      "originalFragment": "학교에",
      "correctedFragment": "학교에서",
      "explanation": "공부하다 là hành động diễn ra tại trường nên dùng 에서.",
      "skillId": 12,
      "severity": "MEDIUM",
      "confidence": 0.95,
      "errorEntryId": 302
    }
  ],
  "skillChanges": [
    {
      "skillId": 12,
      "masteryBefore": 0.51,
      "masteryAfter": 0.47
    }
  ]
}
```

## 11. Dashboard

**Mục tiêu:** tổng hợp thông tin quan trọng và hành động tiếp theo.  
**Dữ liệu chính:** goal progress, skill summary, errors, recommendations, activity.  
**Quan hệ:** read model từ các module còn lại.

| Method | Endpoint | Request body | Response body | Ghi chú |
|---|---|---|---|---|
| `GET` | `/users/{userId}/dashboard` | Không | `200` + dashboard tổng hợp | Không chứa nghiệp vụ cập nhật |

Ví dụ response rút gọn:

```json
{
  "goal": {
    "dailyMinutes": 20,
    "todayMinutes": 12
  },
  "progress": {
    "averageMastery": 0.58,
    "skillsPracticed": 8
  },
  "weakSkills": [],
  "dueErrorCount": 2,
  "recommendations": [],
  "recentActivities": []
}
```

## 12. Mã trạng thái chính

- `200 OK`: đọc/cập nhật/submit thành công.
- `201 Created`: tạo resource.
- `400 Bad Request`: validation hoặc request sai cấu trúc.
- `404 Not Found`: resource không tồn tại.
- `409 Conflict`: trạng thái không cho phép, active goal trùng, submit lặp.
- `422 Unprocessable Entity`: tùy chọn dùng cho lỗi nghiệp vụ phân tích được nhưng không xử lý được.
- `500 Internal Server Error`: lỗi ngoài dự kiến, không lộ stack trace.
