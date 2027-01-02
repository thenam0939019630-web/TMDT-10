> **Nhánh Render + Neon V1.6.1** — [Hướng dẫn nâng cấp và cấu hình](DEPLOY-NEON.md). Phần SQL Server bên dưới là tài liệu gốc.

# PCGear Store V1.6.1 — Unified E-commerce Edition (RC)
**ECOM430984 · Thương mại điện tử · HCMUTE · GV Nguyễn Thanh Tuấn**

Nguồn nhóm GitHub: [TMDT-10/main](https://github.com/thenam0939019630-web/TMDT-10/tree/eb2ec0a17d94e8d02f535deda7dfed5566179998), commit `eb2ec0a17d94e8d02f535deda7dfed5566179998`. Hợp nhất ba chiều với bản V1.5.1 từ mốc chung `8e25949855f60605436365e43ec5b28b2ba0b374`. Giữ Java 21, Spring Boot, Thymeleaf, SQL Server và mô hình một cửa hàng. Ba role USER/STAFF/ADMIN, thêm khách chưa đăng nhập.

**Trạng thái:** Release Candidate — kiểm tra tĩnh và portable đã chạy; Maven/H2, SQL Server thực tế và browser E2E chưa được xác nhận. Xem `docs/TEST_REPORT.md` trước khi nghiệm thu.

## Điểm mới V1.6.1
- STAFF: inbox hỗ trợ, nhận/chuyển/đóng hội thoại, lịch sử và KPI; admin quản lý nhân viên, khóa tài khoản, thu hồi phiên. Quyền STAFF không bao gồm xử lý đơn, sản phẩm, thanh toán.
- VietQR ngân hàng tạo QR theo tổng sau coupon và phí giao hàng; báo chuyển khoản, đối chiếu sao kê thủ công, ghi nhận giao dịch, hủy/hoàn tiền thủ công. Không có API ngân hàng/Casso hay callback tự động.
- Giữ COD, VietQR và 5 module Price Battle, Smart Upgrade, Smart Combo, Price Alert, Flash Sale.
- Hai file SQL, 29 bảng hoạt động; dùng chung users, messages, orders và transaction_histories; chỉ thêm hai bảng support_conversations và support_events.
- Thiết lập VietQR: điền BANK_CODE (BIN 6 chữ số), BANK_ACCOUNT_NUMBER, BANK_ACCOUNT_NAME, BANK_NAME vào .env. Để trống để tắt VietQR. Không chuyển tiền thật khi demo; kiểm thử với tài khoản giả trên DB QA. Quản trị phải đối chiếu sao kê thực tế trước xác nhận, không tin ảnh chụp của khách. Xem [BANK_QR_PAYMENT](docs/BANK_QR_PAYMENT.md) và [STAFF_MANAGEMENT](docs/STAFF_MANAGEMENT.md).
- Admin vào Quản lý nhân viên, tạo STAFF (mật khẩu tối thiểu 12 ký tự), đăng xuất, đăng nhập tài khoản mới. STAFF được chuyển tới /staff/messages. Khách đăng nhập và gửi chat, nhân viên nhận hội thoại rồi trả lời; admin xem và chuyển giao. Không cần tạo role thủ công trong SQL.

## 1. Cài đặt và chạy (Windows / VS Code / SSMS)

### Chuẩn bị
- JDK 21, SQL Server đã chạy (TCP/IP, port đúng instance), SSMS; Internet để tải Maven dependencies lần đầu.
- Dừng ứng dụng đang chạy (Ctrl+C). Sao lưu PCGearDB, file `.env` và thư mục QR riêng nếu có. Giải nén ZIP vào thư mục mới, giữ bản cũ cho đến khi kiểm thử thành công.

### Database — chọn đúng một phương án
| Tình huống | File cần chạy |
|---|---|
| Cài mới, chưa có PCGearDB | `database/pcgear_db.sql` (đầy đủ schema 29 bảng, seed và migration) |
| Đã có PCGearDB từ bản gốc, GitHub mới hoặc V1.1–V1.6 | `database/upgrade_pcgear_db.sql` (nâng cấp tích lũy, không seed lại) |

Mở SSMS đúng instance, chạy toàn bộ file đã chọn trong một cửa sổ query mới. File nâng cấp giữ dữ liệu/tài khoản/đơn hàng hiện hữu, không reset tồn kho, không tạo chiến dịch mẫu; chỉ thêm schema còn thiếu, cập nhật ràng buộc và đổi ảnh placeholder/rỗng của các SKU mẫu, giữ URL ảnh tự chọn. Nâng cấp dùng một transaction và rollback nếu bắt lỗi. Chạy thử trên bản sao database trước. Không dùng script cài mới với DB đang có.

Kiểm tra:
```sql
USE PCGearDB;
SELECT COUNT(*) AS TotalTables
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_TYPE='BASE TABLE' AND TABLE_SCHEMA='dbo';
SELECT name FROM sys.tables WHERE name IN
('competitive_campaigns','competitive_claims','competitive_supports','price_alerts');
```
Cài mới 29 bảng. Khi nâng cấp từ V1.4–V1.6, 30 bảng nếu vẫn giữ bảng lịch sử local_payment_records; không xóa dữ liệu.

### .env và chạy
Copy nguyên `.env` đang dùng từ dự án cũ sang root mới (cùng cấp README và E-CommercePlatform). Giữ nguyên DB_URL, DB_USERNAME, DB_PASSWORD, SMTP, OTP_SECRET, CHECKOUT_QUOTE_SECRET, BANK_* nếu đã thiết lập. Xóa khỏi .env các biến MOMO_* và PAYMENT_PERSONAL_*, PAYMENT_SIMULATION_ENABLED. Chỉ nếu chưa có .env thì:
```powershell
Copy-Item .env.example .env
notepad .env
```
Điền cấu hình thực tế, không chia sẻ mật khẩu/key/QR cá nhân. Cấu hình DB local ví dụ:
```dotenv
DB_URL=jdbc:sqlserver://localhost:1433;databaseName=PCGearDB;encrypt=true;trustServerCertificate=true;
DB_USERNAME=sa
DB_PASSWORD=MAT_KHAU_SQL_CUA_BAN
SERVER_PORT=8080
``` 
trustServerCertificate chỉ dùng local/dev. Nếu thiếu BANK_*, COD vẫn chạy, chatbot fallback nếu không có Gemini key. Nếu SMTP tắt thì không đăng ký mới qua OTP được.

```powershell
java -version
cd E-CommercePlatform
.\mvnw.cmd clean spring-boot:run
```
Nếu wrapper không chạy, dùng Maven 3.9+ (mvn clean spring-boot:run). macOS/Linux: bash mvnw clean spring-boot:run.
- Website: http://localhost:8080
- Hub ưu đãi: http://localhost:8080/competitive
- Smart Upgrade: http://localhost:8080/competitive/upgrade (Ctrl+F5)
- Admin: http://localhost:8080/admin/dashboard; quản lý chiến dịch: /admin/competitive.
- Tài khoản seed (chỉ local, nếu chưa đổi): admin@pcgear.vn / Admin@123; khach1@pcgear.vn / User@123. Đăng ký email thực sự kiểm soát hoặc xác minh qua reset để sử dụng các nghiệp vụ yêu cầu email_verified_at.

## 2. Chức năng và công nghệ


### 1. Cửa hàng & Trải nghiệm khách hàng
- **Trang chủ (`/`)**: Hero banner, 10 danh mục linh kiện PC, sản phẩm nổi bật, 18 thương hiệu đối tác, cam kết bảo hành.
- **Danh mục & Bộ lọc đa tiêu chí (`/products`)**: Lọc đồng thời theo danh mục, thương hiệu, khoảng giá, từ khóa, thông số kỹ thuật động (`socket`, `ram_type`, `vram`, `psu_wattage`...), sắp xếp và phân trang an toàn.
- **Chi tiết linh kiện (`/products/{id}`)**: Thư viện ảnh nhiều góc nhìn, bảng thông số kỹ thuật động theo nhóm (`product_specifications`), tình trạng tồn kho, thời hạn bảo hành, đánh giá từ khách hàng đã mua hàng.
- **Giỏ hàng & Thanh toán (`/cart`, `/cart/checkout`)**:
  - Hỗ trợ **COD và VietQR ngân hàng** (xác nhận thủ công, ghi nhận `transaction_histories`).
  - Áp dụng **mã giảm giá (Coupon)** trực tiếp tại Checkout (`PERCENT` có trần giảm tối đa hoặc `FIXED`), kiểm tra điều kiện đơn tối thiểu/thời hạn/giới hạn lượt dùng dưới khóa bi quan `PESSIMISTIC_WRITE`, tự động hoàn tồn kho & lượt mã khi hủy đơn hoặc hủy đơn VietQR theo quy tắc.
- **Theo dõi đơn hàng & Đánh giá (`/orders`, `/orders/{id}`)**: Tiến trình vận chuyển 5 bước (`PENDING → PROCESSING → PACKAGING → DELIVERING → DELIVERED`), xác nhận đã nhận hàng và gửi đánh giá tối đa 1 lần cho mỗi SKU/người dùng sau khi đã mua và nhận hàng.

### 2. Xây dựng cấu hình PC & Chức năng nâng cao
- **PC Builder & Kiểm tra tương thích (`/pc-builder`)**:
  - Chọn linh kiện theo 10 vị trí (`CPU`, `MAINBOARD`, `RAM`, `GPU`, `SSD`, `HDD`, `PSU`, `CASE`, `COOLER`, `ACCESSORY`).
  - Tự động kiểm tra tương thích theo `product_specifications`:
    - `CPU.socket` ↔ `MAINBOARD.socket`
    - `RAM.ram_type` ↔ `MAINBOARD.ram_type` & `CPU.ram_type` (DDR4 / DDR5)
    - `MAINBOARD.form_factor` ↔ `CASE.supported_form_factors` (`ATX`, `Micro-ATX`, `Mini-ITX`)
    - `GPU.gpu_length_mm` ≤ `CASE.max_gpu_length_mm`
    - `COOLER.supported_sockets` & `COOLER.cooler_height_mm` ≤ `CASE.max_cooler_height_mm`
    - Ước tính công suất tiêu thụ & so sánh `PSU.psu_wattage` với mức tiêu thụ và mức khuyến nghị.
  - Lưu cấu hình cá nhân (`/pc-builder/my-builds`), mở lại chỉnh sửa, xóa và **thêm cả bộ vào giỏ hàng** chỉ với 1 nút bấm (giao dịch nguyên tử — rollback nếu thiếu tồn kho).
- **Trợ lý AI Chatbot (`/chat`)**: Hỗ trợ tư vấn linh kiện PC qua Google Gemini khi có `GEMINI_API_KEY`; tự động chuyển sang chế độ fallback an toàn gợi ý sản phẩm trực tiếp từ `PCGearDB` và công cụ `/pc-builder` khi không cấu hình API key.
- **Chat realtime với bộ phận hỗ trợ (`/ws-chat`, `/api/chat/**`)**: WebSocket STOMP + SockJS cấu hình same-origin và allowlist đích gửi chặt chẽ.

### 3. Trang quản trị Admin (`/admin/**`)
- **Dashboard (`/admin/dashboard`)**: Doanh thu theo ngày/tháng/năm và top sản phẩm bán chạy (tương thích Azure SQL Edge & SQL Server không cần .NET CLR `FORMAT()`).
- **Quản lý Sản phẩm (`/admin/products`)**: CRUD sản phẩm kèm thông số kỹ thuật động (`product_specifications`), thư viện ảnh (`product_images`) và bật/tắt trạng thái kinh doanh.
- **Quản lý Danh mục & Thương hiệu (`/admin/categories`, `/admin/brands`)**: CRUD kèm khóa xóa an toàn khi còn sản phẩm liên kết.
- **Quản lý Đơn hàng (`/admin/orders`, `/admin/orders/detail/{id}`)**: Xem chi tiết đơn hàng, đối soát VietQR, cập nhật tiến trình giao hàng và trạng thái thanh toán COD (chặn sửa đơn `CANCELLED` và đơn phương thức lịch sử).
- **Quản lý Mã giảm giá (`/admin/coupons`)**: Tạo/sửa/bật-tắt coupon (`PERCENT`/`FIXED`), bảo vệ bộ đếm `used_count`.
- **Quản lý Người dùng (`/admin/users`)**: Tìm kiếm và khóa/mở tài khoản (chặn admin tự khóa chính mình).
- **Tin nhắn hỗ trợ (`/admin/messages`)**: Trao đổi realtime với khách hàng.

### 4. Bảo mật
- **Spring Security + Session + BCrypt (cost 10)**, phân quyền `ADMIN` / `STAFF` / `USER`.
- **CSRF** bắt buộc cho toàn bộ biểu mẫu POST và API tương tác (ngoại lệ: SockJS transport cùng nguồn).
- **Chống IDOR** cho đơn hàng, đánh giá, lịch sử chat và cấu hình PC đã lưu (`findByIdAndUserId`).
- **Chống Mass Assignment** (`@InitBinder` allowlist), kiểm tra URL ảnh an toàn (chặn `javascript:`/`data:`), escape XSS và trang lỗi riêng `403` / `404` / `500`.

---

### Công nghệ sử dụng

- **Backend:** Java 21, Spring Boot 4.0.1, Spring MVC, Spring Security 7, Spring Data JPA (Hibernate 7), Spring WebSocket (STOMP/SockJS), Spring AI (tùy chọn).
- **Frontend:** Thymeleaf, HTML5, CSS3, Bootstrap 5 (Admin), Chart.js, JavaScript thuần.
- **Database:** Microsoft SQL Server / Azure SQL Edge (`PCGearDB` — 29 bảng hoạt động sau V1.6.1, tiền tệ `DECIMAL(18,2)`, tiếng Việt `NVARCHAR`).
- **Build & Test:** Maven 3.9+, JUnit Jupiter 6.0.1 (do Spring Boot quản lý), Spring Security Test, MockMvc, Mockito, H2 (chỉ dùng cho test rollback trong bộ nhớ).

---

### Cấu trúc cơ sở dữ liệu `PCGearDB` (29 bảng hoạt động sau V1.6.1)

File dành cho cài mới: [`database/pcgear_db.sql`](database/pcgear_db.sql) (không dùng để nâng cấp DB hiện hữu).

- **Người dùng & giao tiếp:** `users`, `messages`, `support_conversations`, `support_events`
- **Danh mục & sản phẩm:** `categories` (10 nhóm), `brands` (18 hãng), `products` (30 sản phẩm mẫu), `product_images`, `product_specifications` (124 thông số chuẩn hóa)
- **Giỏ hàng & khuyến mãi:** `carts`, `cart_products`, `coupons` (`PCGEAR10`, `BUILDPC500`, `WELCOME100`)
- **Đơn hàng & đánh giá:** `orders`, `order_details`, `transaction_histories`, `reviews`
- **Xây dựng cấu hình PC:** `pc_builds`, `pc_build_items`
- **Bổ sung V1.1:** `addresses`, `inventory_transactions`, `order_status_history`, `contact_requests`.
- **Bổ sung V1.2:** `account_status_history`.
- **Bổ sung V1.3:** `email_challenges`, `email_outbox`; cột `users.email_verified_at`.
- **V1.6.1:** CHECK 2 phương thức mới; bảng dữ liệu thanh toán cũ chỉ giữ nếu đã tồn tại.
- **Bổ sung V1.5:** `competitive_campaigns`, `competitive_claims`, `competitive_supports`, `price_alerts`, scope coupon.



---


### Bảo mật, checkout và Email
- Checkout quote HMAC, thời hạn 10 phút, fingerprint và token chống replay; phí vận chuyển mặc định 30.000 VND; snapshot giá/SKU, audit tồn kho và trạng thái.
- Đăng ký OTP 6 số (5 phút, 5 lần thử, resend sau 60 giây, tối đa 5 lượt/giờ); chỉ tạo tài khoản sau xác minh. Quên mật khẩu USER bằng OTP, thu hồi phiên cũ. Email outbox gửi sau commit, retry tối đa 5 lần; không đảm bảo exactly-once SMTP.
- Đơn QR/mô phỏng có ghi nhận đối soát; doanh thu chỉ COD/QR cá nhân đã PAID + DELIVERED; loại Sandbox và mô phỏng.
- Smart Upgrade Hotfix: controller truyền danh sách lựa chọn tường minh theo slot, chuẩn hóa mã danh mục, hiển thị khi rỗng và giữ lựa chọn sau submit.
- CHECKOUT_QUOTE_SECRET và OTP_SECRET nên là chuỗi Base64 của ít nhất 32 byte ngẫu nhiên; bỏ trống tạo key ngẫu nhiên khi khởi động, token/OTP đang chờ có thể hết hiệu lực khi restart.


## 3. Cấu hình Email

### Email / OTP: lựa chọn A (khuyến nghị demo local)
Mailpit là hộp thư SMTP cục bộ, không gửi thư tới Internet. Nếu Docker Desktop đã chạy, tại root:
```powershell
docker compose -f compose.mailpit.yml up -d
```
Cấu hình .env:
```dotenv
MAIL_ENABLED=true
MAIL_HOST=127.0.0.1
MAIL_PORT=1025
MAIL_USERNAME=
MAIL_PASSWORD=
MAIL_FROM=no-reply@pcgear.local
MAIL_SMTP_AUTH=false
MAIL_STARTTLS=false
MAIL_STARTTLS_REQUIRED=false
OTP_SECRET=
```
Restart website. Đăng ký email demo (ví dụ student@example.invalid), mở http://localhost:8025 đọc OTP, nhập tại /auth/verify-email và đăng nhập. Không dùng mail thật tại Mailpit.
Đặt hàng COD sau xác minh; đợi khoảng 15 giây xem Email xác nhận. Admin đổi trạng thái; kiểm tra inbox và admin/audit. Logout → Quên mật khẩu → đọc OTP mới → đổi mật khẩu → login mới. Mật khẩu cũ không còn hiệu lực.
Mailpit loopback 127.0.0.1, không public cổng SMTP/inbox. Dừng Docker container khi demo xong: docker compose -f compose.mailpit.yml down.

### Email thật: lựa chọn B (tùy chọn)
Cần tài khoản SMTP được phép gửi, host/port do nhà cung cấp cấp, SMTP credential riêng, MAIL_FROM được phép gửi. Ví dụ nếu nhà cung cấp sử dụng cổng 587 STARTTLS:
```dotenv
MAIL_ENABLED=true
MAIL_HOST=YOUR_SMTP_HOST
MAIL_PORT=587
MAIL_USERNAME=YOUR_SMTP_USERNAME
MAIL_PASSWORD=YOUR_SMTP_APP_PASSWORD
MAIL_FROM=YOUR_VERIFIED_FROM_ADDRESS
MAIL_SMTP_AUTH=true
MAIL_STARTTLS=true
MAIL_STARTTLS_REQUIRED=true
OTP_SECRET=YOUR_BASE64_32_BYTE_SECRET
```
Không gửi mật khẩu SMTP/OTP/secret cho người khác. OTP_SECRET phải Base64 từ >=32 byte ngẫu nhiên. Nếu bỏ trống dùng key ngẫu nhiên khi start; mọi OTP đang chờ hết hiệu lực khi restart, có thể gửi lại sau cooldown. Nếu nhiều server phải dùng key giống nhau; throttle session cục bộ, cần rate limit phân tán/IP tại reverse proxy trước production.
Ví dụ PowerShell tạo secret local:
```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
$rng.Dispose()
```
Ghi kết quả vào .env, không commit. Email thật cần kiểm chứng TLS, nhận thư và giới hạn gửi của nhà cung cấp. Gmail/Outlook có chính sách riêng; xem tài liệu nhà cung cấp. Không dùng mật khẩu tài khoản chính.

## 4. Thanh toán — chỉ COD và VietQR

| Phương thức | Mã | Xác nhận |
|---|---|---|
| Thanh toán khi nhận hàng | COD | Admin xác nhận đã thu tiền |
| Chuyển khoản VietQR | BANK_TRANSFER | Admin đối chiếu sao kê ngân hàng; không có callback tự động |

Điền BANK_CODE, BANK_ACCOUNT_NUMBER, BANK_ACCOUNT_NAME, BANK_NAME trong .env để bật VietQR. Nếu thiếu, chỉ COD khả dụng. Xem docs/BANK_QR_PAYMENT.md và docs/PAYMENT_WORKFLOW.md.

Kể từ V1.6.1, đã bỏ QR MoMo cá nhân, thanh toán mô phỏng và MoMo Sandbox khỏi giao diện, backend, cấu hình, endpoint và database cài mới. Database nâng cấp giữ nguyên đơn/giao dịch lịch sử và bảng local_payment_records nếu đã tồn tại để tránh mất dữ liệu; không cho tạo đơn với phương thức cũ. Đơn cũ chỉ xem lịch sử; cần đối chiếu và xử lý giao dịch dở dang thủ công trước khi nâng cấp. Không dùng tiền thật khi demo. Không cần API Key hoặc ngrok để chạy hai phương thức hiện tại.

Dashboard vẫn tính doanh thu thật đã ghi nhận gồm COD, VietQR và các giao dịch cá nhân thực tế lịch sử đủ điều kiện, không tính đơn mô phỏng/Sandbox lịch sử.

## 5. Kiểm thử 5 module cạnh tranh

### Price Battle – Chém giá cùng bạn bè
- Admin chọn BATTLE, sản phẩm, tiêu đề, mức giảm/lượt, số bạn bè 1–30, giá sàn, số suất 1–10.000, ngày giờ bắt đầu/kết thúc (tối đa 30 ngày). Ví dụ sản phẩm giá 4.000.000: bước giảm 20.000, target 2, giá sàn 3.950.000, quota 10, bắt đầu trước hiện tại 5 phút, hết hạn sau 24h.
- Customer đã xác minh email (role USER) vào /competitive, tạo thử thách. Một thử thách cho mỗi account/campaign. Hết hạn min(24h kể từ khi tạo, thời điểm hết chiến dịch).
- Sao chép đường dẫn /competitive/battle/{token} gửi bạn bè. Demo localhost: mở các profile/cửa sổ ẩn danh trên cùng máy, đăng nhập các tài khoản có Email xác minh riêng. Link localhost chỉ chạy trong cùng máy, chia sẻ thật cần deploy website để thiết bị khác truy cập; không public DB, admin default hay dữ liệu cá nhân.
- Mỗi tài khoản xác minh chỉ hỗ trợ 1 lần mỗi thử thách. Không tự hỗ trợ; ngăn cấp voucher trước khi đủ lượt; khóa giao dịch campaign và unique constraints tránh vượt quota/trùng. Không dùng tiền, không hứa chống toàn bộ tài khoản phụ. Khi đạt target, phát voucher chỉ chủ thử thách xem được. Nếu không đạt thì không có ưu đãi.
- Mã bắt đầu PCG15-, ngẫu nhiên, chỉ một lượt, một SKU, đúng người nhận, không cộng voucher khác. Mã giảm cố định trên một đơn, tương đương giảm một đơn vị SKU; giá unit server trừ discount phải >= floor. Giá/tồn kho kiểm tra lại tại checkout (quote ký HMAC, coupon lock, transaction). Mã hết hạn cùng thử thách.
- Thêm đúng sản phẩm vào giỏ; copy voucher; paste vào ô mã giảm giá, nhấn Áp dụng rồi đặt hàng COD hoặc mô phỏng. Khi hủy đơn hợp lệ hoặc thanh toán thất bại, lượt voucher được hoàn theo logic V1.4 nếu chưa hết hạn.
- Admin xem tổng suất đã đăng ký, số mã đã cấp, số mã đã dùng. Tắt chiến dịch dừng nhận suất/hỗ trợ mới; mã đã cấp vẫn còn hạn. Hạn đã định không kéo dài. Suất đăng ký không giữ hàng; suất hết hạn không tự tái cấp (giới hạn ngân sách bảo thủ). Nếu giá SKU thay đổi không còn đạt giá sàn, từ chối áp dụng thay vì cấp sai giá.
- Không dùng tài khoản giả/Email xác nhận giả trên DB vận hành. Tài khoản mẫu cũ thường chưa có email_verified_at; đăng ký email thật hoặc quên mật khẩu/OTP với email do bạn kiểm soát.

### Flash Sale
- Admin chọn FLASH, sản phẩm, mức giảm VND, floor, quota, thời gian. target được chuẩn hóa thành 1. Ví dụ RAM giá 1.250.000, giảm 30.000, floor 1.210.000, quota 5.
- Trang hiển thị đồng hồ đếm ngược và suất giới hạn; đồng hồ UI chỉ hiển thị, backend quyết định theo thời gian máy chủ. User xác minh Email chọn Nhận mã Flash Sale.
- Nhận voucher ngay, một suất/khách/chiến dịch, thời hạn đến cuối Flash. Voucher dùng đúng SKU, đúng user, một lần. Không giữ tồn kho trước đặt đơn, không nghiệm thu paid nếu mới nhận voucher.
- Hai người đồng thời nhận suất cuối được xử lý bằng transaction & lock; không vượt quota. Đóng chiến dịch dừng nhận mới, không hủy voucher đang còn hạn.

### Smart Upgrade
- /competitive/upgrade; nhập CPU, mainboard, RAM, PSU, case hiện tại; optional GPU/tản nhiệt; ngân sách; mục đích Gaming / Work / Study. Danh mục V1.5 dùng SKU có trong PCGear Store, chưa hỗ trợ nhập SKU ngoài catalog hay benchmark.
- Hệ thống đánh giá CPU socket, loại DDR, form factor, GPU length, TDP, PSU recommended và tản nhiệt nếu có; thiếu thông số quan trọng thì loại ứng viên. Chỉ gợi ý sản phẩm đang kinh doanh, còn hàng, không vượt ngân sách, chỉ số số nhân CPU hoặc RAM/VRAM tăng. Sắp xếp theo trọng số nhu cầu và mức tăng tương đối (không phải FPS/benchmark). Cần tự kiểm tra BIOS, đầu nguồn, khe cắm / tản nhiệt; nếu thiếu tản nhiệt thì cảnh báo.
- Demo: chọn i5-13400F, ASUS B760 D4, RAM DDR4 Kingston 16GB, Seasonic GX850, NZXT H5 Flow, RTX 4060; ngân sách 20–50 triệu, Gaming. Xem gợi ý GPU/CPU nếu dữ liệu catalog còn đầy đủ và tồn kho phù hợp. Có nút thêm từng sản phẩm vào giỏ; giá và tồn kho xác minh lại lúc đặt hàng.

### Smart Combo
- /competitive/combo; nhập tổng ngân sách VND nguyên, chọn nhu cầu. Đề xuất tối đa 8 bộ nền tảng CPU + mainboard + RAM. Mỗi loại xét tối đa 30 SKU khả dụng theo giá (giới hạn chi phí tìm kiếm); đối chiếu socket, CPU/MB hỗ trợ DDR của RAM; chỉ dùng giá/tồn kho hiện tại.
- Học tập ưu tiên giá thấp, gaming/work ưu tiên chỉ số thông số trên giá (số nhân + dung lượng RAM, không phải hiệu năng thử nghiệm). Tổng 3 linh kiện không vượt ngân sách. Đây không phải PC hoàn chỉnh, không tự giảm giá. Có nút thêm cả 3 vào giỏ; backend xác minh lại giá/stock/socket/DDR trước khi add. Checkout vẫn xác minh tổng giỏ và giá.
- Demo ngân sách 15–20 triệu; ngân sách 1 VND phải trả về không có combo. Không chọn gợi ý thiếu dữ liệu socket/DDR.

### Price Alert
- Cần tài khoản xác minh Email. Mở hub Price Alert hoặc nút theo dõi ở trang sản phẩm. Chọn sản phẩm, giá mục tiêu thấp hơn giá hiện tại. Một theo dõi/user/SKU (chỉnh lại bằng submit), tối đa 50 SKU/tài khoản. Hủy theo dõi tại hub.
- Sử dụng cấu hình SMTP tại mục 3. Worker kiểm tra khoảng 30 giây; chỉ gửi khi sản phẩm còn bán, có hàng, giá <= mục tiêu, email verified và user active. Mỗi lần theo dõi gửi một thông báo; không gửi tiếp khi đã SENT. Sau lỗi SMTP retry tối đa 5 lần, recover claim bị bỏ dở. Không có exactly-once SMTP tuyệt đối nếu tiến trình chết sau khi SMTP nhận.
- Demo local: chọn linh kiện test giá 1.250.000, theo dõi 1.240.000; đăng nhập Admin ở profile khác, chỉnh giá xuống 1.240.000; đợi khoảng 30–60s, kiểm tra Email thực / Mailpit. Khôi phục giá cũ sau thử. Không gửi Email tự động đến địa chỉ chưa xác minh. Khi SMTP tắt, theo dõi vẫn lưu, không gửi.
- Một Email đang SENDING có thể không hủy ngay; UI không đưa nút hủy tại thời điểm này. Đăng ký lại chỉ khi giá mục tiêu thấp hơn giá hiện tại. Kiểm tra state/attempts ở bảng price_alerts.

**Demo chiến dịch:** tạo qua Admin /admin/competitive như trên. Không có SQL demo riêng để tránh cấp voucher ngoài ý muốn.

**Smart Upgrade nếu danh sách rỗng:** kiểm tra mã danh mục (CPU, MAINBOARD, RAM, PSU, CASE, GPU, COOLER), sản phẩm/danh mục/thương hiệu đang hoạt động. Bản tổng hợp chứa hotfix, không cần chép patch riêng.


## 6. Kiểm thử và hồ sơ
Chạy test H2 (DB in-memory riêng):
```powershell
cd E-CommercePlatform
.\mvnw.cmd -Ph2 test
```
Từ thư mục E-CommercePlatform chạy riêng regression Smart Upgrade:
```powershell
.\mvnw.cmd -Ph2 "-Dtest=V15CompetitiveIntegrationTests" test
```
Xem target/surefire-reports. SQL Server contract test: .\mvnw.cmd -Dgroups=sqlserver test (chỉ DB test riêng).
Playwright: thiết lập test DB + SMTP giả lập Mailpit, từ e2e chạy npm ci, npx playwright install chromium, npm test (cấu hình theo playwright.config.js). Không chạy E2E trên DB thật.
- docs/SRS_ACCEPTANCE.csv — 34 FR gốc + 8 FR đề xuất mở rộng. Chưa xác nhận PASS tích hợp.
- docs/UAT_CHECKLIST.csv — checklist OTP, thanh toán, 5 module, SQL và hotfix.
- docs/API_SPECIFICATION.md — phụ lục route thanh toán và 5 module V1.5 theo code.
- docs/TEST_REPORT.md — kết quả lịch sử và kiểm tra lần đóng gói.
- docs/IMAGE_ATTRIBUTION.md — nguồn ảnh.
- tools/ — kiểm tra logic/schema độc lập; e2e/ — browser tests; tests Spring tại src/test.

Không public database, Admin mặc định, SMTP, QR riêng, tunnel toàn bộ website chứa dữ liệu thật. Bản này dành cho đồ án, chưa xác nhận production hay Verified Integration. Báo cáo Word/SRS/Use Case/ERD gốc cần đồng bộ theo phiên bản thực tế sau khi nhóm nghiệm thu.

