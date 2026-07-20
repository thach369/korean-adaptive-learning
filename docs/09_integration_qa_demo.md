# Kiểm thử tích hợp và chuẩn bị demo MVP

## 1. Mục tiêu

Tài liệu này là checklist regression cho luồng MVP hoàn chỉnh:

`Auth → chọn TOPIK I → học Bài 1 → cập nhật năng lực/lỗi → Recommendation/Smart Review → Dashboard`.

Phase này không mở rộng nội dung Ngày 2–7, không thêm thanh toán và không chấm phát âm.

## 2. Môi trường kiểm thử

- PostgreSQL 16 chạy bằng Docker Compose tại cổng `15432`.
- Backend Spring Boot chạy tại cổng `8080` hoặc một cổng QA riêng.
- Frontend Vite chạy tại `http://localhost:5173`.
- Tài khoản kiểm thử phải được đăng ký qua UI/API; không seed mật khẩu vào migration.

Tài khoản gợi ý cho máy local:

- Email: `demo.student@haneullearn.local`
- Mật khẩu local: `Demo123!`

Không dùng tài khoản/mật khẩu này ở production.

## 3. Ma trận kiểm thử bắt buộc

| ID | Luồng | Kết quả mong đợi |
|---|---|---|
| AUTH-01 | Đăng ký tài khoản mới | Trả JWT, role `STUDENT`, không trả `passwordHash` |
| AUTH-02 | Đăng xuất và đăng nhập lại | Nhận JWT mới và gọi được `/api/v1/auth/me` |
| AUTH-03 | Gọi API bảo vệ không có token | Trả `401` |
| COURSE-01 | Chọn TOPIK I | Lựa chọn được lưu trong database |
| COURSE-02 | Mở Bài 1 lần đầu | Trạng thái `AVAILABLE`/“Sẵn sàng” |
| COURSE-03 | Học ba bước rồi reload | Tiếp tục đúng `currentStep`, không tạo progress trùng |
| COURSE-04 | Hoàn thành tám bước bắt buộc | Bài 1 thành `COMPLETED`, Bài 2 thành `AVAILABLE` |
| SKILL-01 | Làm hoạt động Nghe/Đọc | Evidence count tăng theo skill tag |
| SKILL-02 | Chỉ tự xác nhận luyện Nói | Điểm Nói vẫn là `null`/“Chưa đánh giá” |
| ERROR-01 | Trả lời sai trong Bài 1 | Tạo `ErrorEntry` nguồn `LESSON`, `sourceId` là lesson ID |
| ERROR-02 | Chọn “Học lại kiến thức” | Điều hướng về đúng `/lessons/{sourceId}` |
| REVIEW-01 | Chọn “Luyện lỗi này” | Tạo Smart Review gắn đúng `errorEntryId` |
| REVIEW-02 | Ôn đúng hai lần | Lỗi chuyển `PRACTICING 1/2` rồi `RESOLVED 2/2` |
| ROADMAP-01 | Bắt đầu lộ trình | Ngày 1 mở, Ngày 2–7 khóa prerequisite |
| ROADMAP-02 | Truy cập trực tiếp Ngày 2 | Backend trả `403`; frontend không tải câu hỏi và hiện CTA Ngày 1 |
| DASH-01 | Có roadmap đang hoạt động | Kế hoạch hôm nay hiển thị ngày hiện tại, không báo trạng thái rỗng mâu thuẫn |
| PROFILE-01 | Tài khoản mới | Không biến dữ liệu thiếu thành `0%` |
| PROFILE-02 | Mở Hồ sơ | Không hiển thị ID, `STUDENT`, `ACTIVE` hoặc field kỹ thuật |
| UI-01 | Màn hình rộng 390px | Không tràn ngang; nút điều hướng không bị bottom navigation che |
| UI-02 | Dùng bàn phím | Focus rõ ràng; form và lựa chọn có accessible name |

## 4. Kết quả kiểm thử tự động Phase 5

- Backend: chạy `mvn test`.
- Frontend unit test: chạy `npm test -- --run`.
- Frontend production build: chạy `npm run build`.
- Không có script lint/typecheck riêng trong `package.json` hiện tại.

## 5. Phát hiện và cách xử lý

### Lỗi lesson chưa đi vào Error Notebook

Nguyên nhân: lesson engine chỉ ghi `SkillEvidence`, chưa gọi Error Notebook khi câu trả lời sai.

Xử lý:

- Thêm nguồn lỗi `LESSON`.
- Dùng Error Notebook hiện có, không tạo bảng lỗi thứ hai.
- Lưu `sourceId` bằng lesson ID để frontend tạo CTA học lại đúng bài.
- Migration V21 cập nhật check constraint `error_entries.source_type`.

### Giới hạn kiểm thử trực quan

Nếu công cụ Browser không có phiên khả dụng, cần mở frontend thủ công và chạy lại các mục `UI-01`, `UI-02`. Không đánh dấu hai mục này hoàn thành chỉ dựa trên production build.

## 6. Kịch bản demo ngắn

1. Đăng ký hoặc đăng nhập tài khoản học viên.
2. Chọn TOPIK I và mở Khóa học → Cấp 1 → Chương 1.
3. Bắt đầu Bài 1, hoàn thành vài bước rồi reload để chứng minh progress được lưu.
4. Cố ý trả lời sai một câu nghe, sau đó hoàn thành Bài 1.
5. Quay lại Chương 1: Bài 1 đã hoàn thành và Bài 2 được mở.
6. Mở Hồ sơ: Nghe/Đọc có evidence, Nói vẫn “Chưa đánh giá”.
7. Mở Sổ tay lỗi sai: lỗi vừa tạo có nút “Học lại kiến thức” và “Luyện lỗi này”.
8. Làm Smart Review hai lần đúng để lỗi chuyển từ `1/2` sang `2/2`.
9. Mở Dashboard để trình bày vòng lặp thích nghi và nhiệm vụ hiện tại.
10. Mở trực tiếp Ngày 2 đang khóa để chứng minh backend guard và CTA prerequisite.
