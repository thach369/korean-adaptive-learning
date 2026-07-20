# Korean Adaptive Learning Platform

## Chạy PostgreSQL cho môi trường phát triển

Yêu cầu: Docker Desktop hoặc Docker Engine có hỗ trợ Docker Compose.

Khởi động PostgreSQL:

```powershell
docker compose up -d
```

Dừng PostgreSQL:

```powershell
docker compose down
```

Lệnh `docker compose down` không xóa dữ liệu trong named volume. Chỉ xóa volume khi chủ động muốn khởi tạo lại toàn bộ database.

PostgreSQL được cấu hình với:

- Database: `korean_learning`
- Username: `postgres`
- Password: `postgres`
- Host port: `15432`
- PostgreSQL container port: `5432`

## Cấu hình backend

Trước khi chạy backend, có thể đặt các biến môi trường trong PowerShell:

```powershell
$env:KAL_DB_URL="jdbc:postgresql://localhost:15432/korean_learning"
$env:KAL_DB_USERNAME="postgres"
$env:KAL_DB_PASSWORD="postgres"

cd backend
mvn spring-boot:run
```

Các giá trị trên cũng là giá trị mặc định trong cấu hình backend.

## Chạy frontend

Mở terminal khác tại thư mục gốc:

```powershell
cd frontend
npm install
npm run dev
```

Frontend mặc định chạy tại `http://localhost:5173` và gọi backend tại `http://localhost:8080`.

## Chạy kiểm thử

Backend:

```powershell
cd backend
mvn test
```

Frontend:

```powershell
cd frontend
npm test -- --run
npm run build
```

Các API nghiệp vụ yêu cầu JWT. Swagger UI nằm tại `http://localhost:8080/swagger-ui.html`.
