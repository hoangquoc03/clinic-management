# Báo cáo Ngày 2 — Tự động hoá và triển khai máy chủ

## 1. Kết quả thực hiện

| Hạng mục | Kết quả | Bằng chứng / ghi chú |
|---|---|---|
| Workflow CI | Hoàn thành | GitHub Actions chạy kiểm thử cho 5 Spring Boot services; workflow trên `main` đã báo xanh. |
| Đẩy Docker image lên registry | Hoàn thành | Đã publish 5 image lên GitHub Container Registry (GHCR), tag `4e885a8`. |
| Khởi tạo máy chủ | Hoàn thành | AWS EC2 chạy Ubuntu Server 24.04 LTS. |
| Người dùng quản trị riêng | Hoàn thành | Đã tạo user `deploy`, cấp quyền sudo và quyền sử dụng Docker. |
| SSH bằng khóa | Hoàn thành | Đăng nhập SSH bằng key pair thành công; xác thực mật khẩu qua SSH đã tắt. |
| Triển khai lần đầu | Hoàn thành | VPS kéo image từ GHCR và chạy Docker Compose; không build ứng dụng trên VPS. |
| Kiểm tra truy cập công khai | Hoàn thành | Gateway trả HTTP 200 tại `/actuator/health`, JSON có `status: UP`. |

## 2. Docker images đã publish

Registry: `ghcr.io/hoangquoc03/clinic-management`

Tag được sử dụng: `4e885a8` (7 ký tự đầu của commit).

Các image:
- `ghcr.io/hoangquoc03/clinic-management/doctor-service:4e885a8`
- `ghcr.io/hoangquoc03/clinic-management/patient-service:4e885a8`
- `ghcr.io/hoangquoc03/clinic-management/appointment-service:4e885a8`
- `ghcr.io/hoangquoc03/clinic-management/confirmation-service:4e885a8`
- `ghcr.io/hoangquoc03/clinic-management/gateway:4e885a8`

**Ghi chú:** Bảng yêu cầu ban đầu ghi bốn image; dự án thực tế publish năm image, bao gồm cả Gateway.

## 3. Máy chủ và cấu hình triển khai

- Nền tảng: AWS EC2.
- Hệ điều hành: Ubuntu Server 24.04 LTS.
- Địa chỉ IPv4 công khai tại thời điểm triển khai: `16.178.154.140`.
- Người dùng triển khai: `deploy`.
- Docker Engine và Docker Compose đã được cài đặt.
- SSH public-key authentication hoạt động; `PasswordAuthentication` và `KbdInteractiveAuthentication` đã tắt.
- Các image ứng dụng được pull từ GHCR.
- Docker Compose khởi chạy 4 PostgreSQL containers và 5 Spring Boot application containers.
- Bốn PostgreSQL containers báo trạng thái `healthy`; năm application containers ở trạng thái `Up`.
- Gateway publish cổng `8080`.

## 4. Kiểm tra health endpoint

Lệnh kiểm tra trên VPS:

```bash
curl -i http://localhost:8080/actuator/health
```

Kết quả: HTTP `200 OK`, trạng thái `UP`.

Địa chỉ kiểm tra từ Internet:

```text
http://16.178.154.140:8080/actuator/health
```

Phản hồi JSON:

```json
{
  "groups": [
    "liveness",
    "readiness"
  ],
  "status": "UP"
}
```

## 5. Ảnh minh chứng cần đính kèm khi nộp

1. GitHub Actions: workflow CI/CD thành công (màu xanh).
2. GitHub Packages: danh sách năm Docker images và tag `4e885a8`.
3. Trình duyệt hoặc terminal: kết quả truy cập public IP, endpoint `/actuator/health` trả về `status: UP`.

## 6. Kết luận

Các mục tiêu Ngày 2 đã hoàn thành: CI chạy thành công trên nhánh chính, Docker images được publish lên GHCR, máy chủ Ubuntu 24.04 được cấu hình với user quản trị riêng và SSH key, và hệ thống được triển khai bằng các image đã pull từ registry mà không build trên máy chủ.

## 7. Lưu ý bảo mật và vận hành

- Không commit file `.env`, private SSH key, token GHCR hoặc mật khẩu database.
- Kiểm tra Security Group để SSH (TCP 22) chỉ được phép từ IP quản trị cần thiết; cổng 8080 chỉ mở công khai nếu cần truy cập API demo.
- Theo dõi AWS Free Plan credits và chi phí tài nguyên EC2/EBS; dừng instance khi không cần demo nếu phù hợp.
- File báo cáo này không chứa thông tin xác thực.
