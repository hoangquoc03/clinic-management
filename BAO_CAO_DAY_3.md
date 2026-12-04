# BÁO CÁO TRIỂN KHAI -- DAY 3

## Clinic Management -- Microservices Monitoring

**Ngày lập:** 04/12/2026

## 1. Mục tiêu Day 3

Hoàn thiện lớp truy cập HTTPS qua Nginx, triển khai Prometheus để thu
thập metrics từ bốn microservice và cấu hình Grafana Dashboard để trực
quan hóa tình trạng hoạt động của hệ thống Clinic Management.

## 2. Hạ tầng và truy cập

  -----------------------------------------------------------------------
  Thành phần                          Cấu hình
  ----------------------------------- -----------------------------------
  Máy chủ                             AWS EC2 -- Ubuntu Server 24.04 LTS,
                                      khu vực ap-southeast-2 (Sydney)

  Địa chỉ IPv4 công khai              `16.178.154.140`

  Reverse proxy                       Nginx

  HTTPS                               Let's Encrypt IP address
                                      certificate; Certbot được cài đặt
                                      để quản lý gia hạn

  Prometheus                          `prom/prometheus:v3.8.1`; cổng nội
                                      bộ 9090, bind localhost trên VPS

  Grafana                             `grafana/grafana:latest`; cổng nội
                                      bộ 3000, bind localhost trên VPS

  Docker network                      `clinic-network`
  -----------------------------------------------------------------------

## 3. Nginx reverse proxy và HTTPS

Nginx được cấu hình làm reverse proxy. Grafana được phục vụ tại đường
dẫn `/grafana/` và Prometheus tại `/prometheus/`. Gateway được cấu hình
phía sau Nginx tại `localhost:8080`. Các cổng quản trị Prometheus và
Grafana chỉ bind trên `127.0.0.1`, không mở trực tiếp ra Internet.

Chứng chỉ HTTPS Let's Encrypt cho địa chỉ IP `16.178.154.140` đã được
cấp và trình duyệt truy cập Grafana/Prometheus qua HTTPS thành công.
Chứng chỉ IP sử dụng profile `shortlived` và có thời hạn ngắn; cần duy
trì kiểm tra tác vụ gia hạn Certbot. Nếu địa chỉ IP công khai thay đổi,
cần cấp lại chứng chỉ và cập nhật cấu hình liên quan.

## 4. Prometheus -- thu thập metrics

Đã bổ sung Spring Boot Actuator và Micrometer Prometheus registry cho
bốn dịch vụ: `doctor-service`, `patient-service`, `appointment-service`
và `confirmation-service`. Các endpoint `/actuator/prometheus` trả về
HTTP 200 khi kiểm tra nội bộ.

Cấu hình scrape sử dụng chu kỳ 15 giây và các target sau:

-   `doctor-service:8081/actuator/prometheus`
-   `patient-service:8082/actuator/prometheus`
-   `appointment-service:8083/actuator/prometheus`
-   `confirmation-service:8084/actuator/prometheus`

**Kết quả xác minh:** Prometheus Targets hiển thị 4/4 targets ở trạng
thái **UP**, không có `lastError`.

## 5. Grafana Dashboard

Grafana đã kết nối thành công với Prometheus qua địa chỉ nội bộ Docker:

`http://prometheus:9090/prometheus`

Dashboard được tạo và lưu với tên:

**Clinic Management - Microservices Monitoring**

  ------------------------------------------------------------------------------------------------------------------
                           STT Panel                 PromQL / metric
  ---------------------------- --------------------- ---------------------------------------------------------------
                             1 CPU Usage -           `process_cpu_usage`
                               Microservices         

                             2 RAM Usage -           `jvm_memory_used_bytes{area="heap"} / 1024 / 1024`
                               Microservices         

                             3 HTTP Requests per     `sum by (job) (rate(http_server_requests_seconds_count[5m]))`
                               Second                

                             4 JVM Live Threads -    `jvm_threads_live_threads`
                               Microservices         

                             5 JVM Heap Memory Max   `jvm_memory_max_bytes{area="heap"} / 1024 / 1024`

                             6 Application Uptime -  `process_uptime_seconds / 3600`
                               Microservices         
  ------------------------------------------------------------------------------------------------------------------

Ảnh Dashboard được cung cấp cho thấy đủ sáu panel và dữ liệu chuỗi thời
gian của bốn service. **Lưu ý:** kiểm tra lại đơn vị hiển thị của panel
RAM: cần sử dụng phép chia `1024 × 1024` trong truy vấn và chọn đơn vị
MB để tránh hiển thị số byte thô.

## 6. Các URL truy cập

  ---------------------------------------------------------------------------------
  Thành phần                          URL
  ----------------------------------- ---------------------------------------------
  Grafana                             <https://16.178.154.140/grafana/>

  Prometheus Targets                  <https://16.178.154.140/prometheus/targets>

  Health endpoint qua Gateway         <https://16.178.154.140/actuator/health>
  ---------------------------------------------------------------------------------

## 7. Minh chứng cần đính kèm khi nộp

-   Ảnh trình duyệt truy cập endpoint HTTPS thành công.
-   Ảnh Prometheus Targets thể hiện đủ 4/4 service ở trạng thái UP.
-   Ảnh Grafana Dashboard hiển thị đủ sáu panel.

## 8. Lưu ý vận hành và việc cần xác nhận

-   Trong quá trình cấu hình Grafana, Gateway đã được dừng để giảm mức
    sử dụng RAM trên máy chủ 2 GiB. Bốn microservice, Prometheus và
    Grafana được khởi động riêng. Vì vậy cần kiểm tra trạng thái Gateway
    trước khi xác nhận endpoint `/actuator/health` qua Nginx đang hoạt
    động; nếu Gateway vẫn dừng, URL này có thể trả về lỗi 502.
-   Chứng chỉ Let's Encrypt IP có thời hạn ngắn (khoảng 160 giờ theo
    profile `shortlived`). Cần xác minh Certbot renewal timer và cấu
    hình reload Nginx sau khi gia hạn.
-   Các thay đổi cấu hình Nginx và một số cấu hình Compose/monitoring
    được thực hiện trực tiếp trên VPS trong quá trình triển khai. Cần
    đồng bộ những tệp cấu hình mong muốn về GitHub để tái triển khai
    nhất quán.
-   Không đưa mật khẩu Grafana, mật khẩu cơ sở dữ liệu, khóa SSH hoặc
    nội dung file `.env` vào báo cáo hay kho Git.

## 9. Kết luận

Các hạng mục giám sát chính của Day 3 đã được triển khai: Nginx reverse
proxy, HTTPS, Prometheus scrape thành công bốn microservice (4/4 UP) và
Grafana Dashboard gồm sáu biểu đồ. Trước khi bàn giao cuối cùng, cần xác
nhận lại Gateway/health endpoint, kiểm tra gia hạn chứng chỉ và lưu đầy
đủ ba ảnh minh chứng.
