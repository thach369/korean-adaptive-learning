# Korean Adaptive Learning Frontend

Giao diện MVP được xây bằng React, Vite và Tailwind CSS. Frontend gọi trực tiếp REST API của Spring Boot và lưu JWT trong `localStorage` cho môi trường phát triển.

## Yêu cầu

- Node.js 20.19 trở lên hoặc Node.js 22.12 trở lên
- Backend đang chạy tại `http://localhost:8080`

## Chạy local

```powershell
cd frontend
Copy-Item .env.example .env
npm install
npm run dev
```

Mở `http://localhost:5173`.

Đổi địa chỉ backend bằng biến môi trường:

```env
VITE_API_BASE_URL=http://localhost:8080
```

## Kiểm tra production build

```powershell
npm test
npm run build
npm run preview
```

`npm test` chạy unit test thuần Node cho quy tắc mở khóa step, quiz, viết theo rule và nói tự luyện không chấm điểm.
