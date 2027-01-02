# PCGear Store — Website Thương Mại Điện Tử Bán Linh Kiện Máy Tính

**PCGear Store** là hệ thống thương mại điện tử chuyên bán linh kiện máy tính chính hãng (CPU, GPU/VGA, Mainboard, RAM, SSD, HDD, PSU, Case, Cooler, Phụ kiện) được phát triển trực tiếp từ mã nguồn nền tảng `HSF_TEST-main` với **Java 21**, **Spring Boot 4.0.1**, **Spring Security**, **Thymeleaf**, **Spring Data JPA**, **SQL Server** và **Maven**.

---

## Thanh toán COD và VietQR

Đơn mới dùng COD hoặc BANK_TRANSFER. Máy chủ tạo QR riêng theo giá sau coupon. Khách báo chuyển tiền rồi Admin đối chiếu sao kê trước khi ghi nhận PAID. Đơn MoMo cũ tiếp tục có lịch sử và IPN.

- [Cấu hình ngân hàng và chạy trên macOS](docs/BANK_QR_PAYMENT.md)
- [Đối soát, hủy và hoàn tiền](docs/PAYMENT_WORKFLOW.md)
- [Báo cáo kiểm thử và danh sách file](docs/PAYMENT_TEST_REPORT.md)

**Nâng cấp database hiện có** cần sao lưu, kiểm tra bản phục hồi và được chủ cửa hàng xác nhận trước khi chạy script. Nếu chưa có STAFF, chạy [staff_support.sql](database/staff_support.sql) trước. Sau đó chạy [bank_transfer.sql](database/bank_transfer.sql) trên đúng catalog. Cài mới chỉ cần [pcgear_db.sql](database/pcgear_db.sql).

## Hỗ trợ nhiều nhân viên

Admin tạo tài khoản tại `/admin/staff`, theo dõi hộp thư tại `/admin/messages` và xem thống kê ngày, tuần, tháng tại `/admin/staff/stats`. Nhân viên đăng nhập qua `/auth/login` và vào `/staff/messages`.

Xem thứ tự nâng cấp cả hai tính năng ở phần thanh toán phía trên.

- [Cài đặt macOS, quản lý nhân viên và GitHub](docs/STAFF_MANAGEMENT.md)
- [Bảng phân quyền](docs/ROLE_PERMISSIONS.md)
- [Quy trình chat và thống kê](docs/STAFF_CHAT_WORKFLOW.md)
- [Báo cáo kiểm thử](docs/STAFF_TEST_REPORT.md)
- [Tiến độ và danh sách file](docs/STAFF_IMPLEMENTATION_PROGRESS.md)

## Tính năng chính

### 1. Cửa hàng & Trải nghiệm khách hàng
- **Trang chủ (`/`)**: Hero banner, 10 danh mục linh kiện PC, sản phẩm nổi bật, 18 thương hiệu đối tác, cam kết bảo hành.
- **Danh mục & Bộ lọc đa tiêu chí (`/products`)**: Lọc đồng thời theo danh mục, thương hiệu, khoảng giá, từ khóa, thông số kỹ thuật động (`socket`, `ram_type`, `vram`, `psu_wattage`...), sắp xếp và phân trang an toàn.
- **Chi tiết linh kiện (`/products/{id}`)**: Thư viện ảnh nhiều góc nhìn, bảng thông số kỹ thuật động theo nhóm (`product_specifications`), tình trạng tồn kho, thời hạn bảo hành, đánh giá từ khách hàng đã mua hàng.
- **Giỏ hàng & Thanh toán (`/cart`, `/cart/checkout`)**:
  - Hỗ trợ **COD (Thanh toán khi nhận hàng)** và **chuyển khoản VietQR** qua đối soát thủ công.
  - Áp dụng **mã giảm giá (Coupon)** trực tiếp tại Checkout (`PERCENT` có trần giảm tối đa hoặc `FIXED`), kiểm tra điều kiện đơn tối thiểu/thời hạn/giới hạn lượt dùng dưới khóa bi quan `PESSIMISTIC_WRITE`, tự động hoàn tồn kho & lượt mã khi hủy đơn hoặc giao dịch MoMo thất bại.
- **Theo dõi đơn hàng & Đánh giá (`/orders`, `/orders/{id}`)**: Tiến trình vận chuyển 5 bước (`PENDING → PROCESSING → PACKAGING → DELIVERING → DELIVERED`), xác nhận đã nhận hàng và gửi đánh giá 1 lần cho từng sản phẩm trong đơn đã giao.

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
- **Quản lý Đơn hàng (`/admin/orders`, `/admin/orders/detail/{id}`)**: Xem chi tiết đơn hàng, đối soát VietQR, cập nhật tiến trình giao hàng và trạng thái thanh toán COD (chặn sửa đơn `CANCELLED` và đơn `MOMO`).
- **Quản lý Mã giảm giá (`/admin/coupons`)**: Tạo/sửa/bật-tắt coupon (`PERCENT`/`FIXED`), bảo vệ bộ đếm `used_count`.
- **Quản lý Người dùng (`/admin/users`)**: Tìm kiếm và khóa/mở tài khoản (chặn admin tự khóa chính mình).
- **Tin nhắn hỗ trợ (`/admin/messages`)**: Trao đổi realtime với khách hàng.

### 4. Bảo mật
- **Spring Security + Session + BCrypt (cost 10)**, phân quyền `ADMIN` / `STAFF` / `USER`.
- **CSRF** bắt buộc cho toàn bộ biểu mẫu POST và API tương tác (ngoại lệ duy nhất: MoMo server-to-server IPN đã ký HMAC-SHA256 và SockJS transport cùng nguồn).
- **Chống IDOR** cho đơn hàng, đánh giá, lịch sử chat và cấu hình PC đã lưu (`findByIdAndUserId`).
- **Chống Mass Assignment** (`@InitBinder` allowlist), kiểm tra URL ảnh an toàn (chặn `javascript:`/`data:`), escape XSS và trang lỗi riêng `403` / `404` / `500`.

---

## Công nghệ sử dụng

- **Backend:** Java 21, Spring Boot 4.0.1, Spring MVC, Spring Security 7, Spring Data JPA (Hibernate 7), Spring WebSocket (STOMP/SockJS), Spring AI (tùy chọn).
- **Frontend:** Thymeleaf, HTML5, CSS3, Bootstrap 5 (Admin), Chart.js, JavaScript thuần.
- **Database:** Microsoft SQL Server / Azure SQL Edge (`PCGearDB` — 18 bảng, tiền tệ `DECIMAL(18,2)`, tiếng Việt `NVARCHAR`).
- **Build & Test:** Maven 3.9+, JUnit Jupiter 6.0.1 (do Spring Boot quản lý), Spring Security Test, MockMvc, Mockito, H2 (chỉ dùng cho test rollback trong bộ nhớ).

---

## Cấu trúc cơ sở dữ liệu `PCGearDB` (18 bảng)

File khởi tạo idempotent: [`database/pcgear_db.sql`](database/pcgear_db.sql) (không xóa hay ghi đè dữ liệu cũ; giữ nguyên database `Assignment_1` nếu có).

- **Người dùng & giao tiếp:** `users`, `messages`, `support_conversations`, `support_events`
- **Danh mục & sản phẩm:** `categories` (10 nhóm), `brands` (18 hãng), `products` (30 sản phẩm mẫu), `product_images`, `product_specifications` (124 thông số chuẩn hóa)
- **Giỏ hàng & khuyến mãi:** `carts`, `cart_products`, `coupons` (`PCGEAR10`, `BUILDPC500`, `WELCOME100`)
- **Đơn hàng & đánh giá:** `orders`, `order_details`, `transaction_histories`, `reviews`
- **Xây dựng cấu hình PC:** `pc_builds`, `pc_build_items`

---

## Hướng dẫn cài đặt & chạy trên macOS

### 1. Yêu cầu môi trường
- **JDK 21** (`java -version`)
- **Maven 3.9+** (`mvn -version`)
- **SQL Server / Docker Azure SQL Edge** chạy tại `localhost:1433`
- **Node.js** nếu chạy hai kiểm thử JavaScript bên dưới.

### 2. Khởi tạo database `PCGearDB`
Chạy script [`database/pcgear_db.sql`](database/pcgear_db.sql) bằng Azure Data Studio, DBeaver hoặc `sqlcmd`:
- Script tự kiểm tra `IF DB_ID(N'PCGearDB') IS NULL` và `MERGE` / `IF NOT EXISTS` để không gây trùng lặp hay mất dữ liệu khi chạy lại.
- Không đụng tới database cũ `Assignment_1`.

### 3. Cấu hình biến môi trường (`.env`)
Sao chép file mẫu [`.env.example`](.env.example) thành `.env` ở thư mục gốc dự án (file `.env` đã nằm trong `.gitignore` và **không** được commit lên Git):

```bash
cp -n .env.example .env
chmod 600 .env
```

Mở `.env` và điền `DB_PASSWORD` tương ứng với SQL Server local của bạn:

```dotenv
DB_URL=jdbc:sqlserver://localhost:1433;databaseName=PCGearDB;encrypt=true;trustServerCertificate=true;
DB_USERNAME=sa
DB_PASSWORD=YOUR_LOCAL_SQL_PASSWORD
SERVER_PORT=8080

# Tùy chọn — có thể để trống, website vẫn khởi chạy bình thường
BANK_CODE=
BANK_ACCOUNT_NUMBER=
BANK_ACCOUNT_NAME=
BANK_NAME=
GEMINI_API_KEY=
```

> Spring Boot tự động đọc `.env` qua `spring.config.import=optional:file:.env[.properties],optional:file:../.env[.properties]`. Bạn cũng có thể export trực tiếp các biến môi trường trong shell zsh nếu muốn.

Các biến tùy chọn khác trong `.env.example`: `MOMO_ENDPOINT` (mặc định sandbox), `MOMO_RETURN_URL`, `MOMO_NOTIFY_URL`, `MOMO_REQUEST_TYPE` (`captureWallet`), `GEMINI_MODEL` (`gemini-2.5-flash`). Khi đổi cổng/hostname, cập nhật cả hai URL callback MoMo; `SERVER_PORT` không tự đổi các URL này. `application.properties` còn hỗ trợ `JPA_SHOW_SQL` (mặc định `false`).

### 4. Chạy ứng dụng

```bash
cd E-CommercePlatform
mvn spring-boot:run
```

Truy cập website tại: `http://localhost:8080`

### 5. Tài khoản mẫu phát triển (BCrypt trong `PCGearDB`)
- **Quản trị viên (`ADMIN`):** `admin@pcgear.vn` / `Admin@123`
- **Khách hàng (`USER`):** `khach1@pcgear.vn`, `khach2@pcgear.vn`, `khach3@pcgear.vn` / `User@123`

Đây là thông tin đăng nhập công khai cho dữ liệu mẫu local. Trước khi triển khai thực tế, đổi mật khẩu hoặc vô hiệu hóa toàn bộ tài khoản mẫu.

---

## Chạy kiểm thử tự động

### Chạy nhanh với H2

Từ thư mục gốc, dùng Java 21 và Maven Wrapper trong PowerShell.

```powershell
cd E-CommercePlatform
.\mvnw.cmd -Ph2 test
node src/test/js/phase6-ui.test.cjs
```

Trên macOS hoặc Linux, dùng `./mvnw -Ph2 test`. Profile này tạo cơ sở dữ liệu trong bộ nhớ từ `src/test/resources/h2/`. Khi thay đổi schema hoặc dữ liệu mẫu trong `database/pcgear_db.sql`, hãy cập nhật cả hai file SQL của H2. Ba bài gắn thẻ `sqlserver` kiểm tra trực tiếp catalog, schema và cú pháp SQL Server chỉ chạy trong bộ đầy đủ.

### Chạy đầy đủ với SQL Server

Chỉ chạy trên bản SQL Server thử nghiệm đã seed, với DB_URL trỏ đúng database và PCGEAR_TEST_CATALOG trùng tên catalog. Xem [báo cáo kiểm thử](docs/STAFF_TEST_REPORT.md) trước khi chạy. Bộ test có ghi dữ liệu QA. Tham số `-o` chỉ tắt tải dependency Maven, không tắt kết nối database:

```bash
cd E-CommercePlatform
GEMINI_API_KEY='' MOMO_PARTNER_CODE='' MOMO_ACCESS_KEY='' MOMO_SECRET_KEY='' mvn -o test
node src/test/js/phase6-ui.test.cjs
node --check src/main/resources/static/client/js/pc-builder.js
```

Lệnh Maven offline cần dependency/plugin đã có trong cache local; lần cài đặt đầu tiên chạy `mvn test` khi có mạng. Hai lệnh Node kiểm tra UI coupon và cú pháp PC Builder, không cần npm install. Nếu đã đứng trong `E-CommercePlatform`, bỏ qua dòng `cd`.

### Review Giai đoạn 8C

Luồng E2E giỏ hàng → coupon → COD → hủy đơn, hoàn tồn kho/lượt coupon và PC Builder responsive đã được kiểm thử trên trình duyệt thật. Xem chi tiết tại [`database/PHASE8C_REVIEW.md`](database/PHASE8C_REVIEW.md). Lượt kiểm thử ở giai đoạn 8C đạt **123 tests, 0 failures, 0 errors, 0 skipped**; MoMo/Gemini thật vẫn cần khóa tích hợp tương ứng.

---

## Cấu trúc thư mục dự án

```text
HSF_TEST-main/
├── .env.example                    # Mẫu biến môi trường (không chứa bí mật)
├── .gitignore                      # Chặn commit .env và target/
├── README.md                       # Tài liệu hướng dẫn PCGear Store
├── database/
│   ├── bank_transfer.sql          # Nâng cấp VietQR
│   ├── pcgear_db.sql               # Script khởi tạo 18 bảng + dữ liệu mẫu PCGearDB
│   └── PHASE*_REVIEW.md            # Báo cáo review & kiểm thử từng giai đoạn
└── E-CommercePlatform/
    ├── pom.xml
    └── src/
        ├── main/java/com/group4/ecommerceplatform/
        │   ├── config/             # SecurityConfig, WebSocketConfig, AIConfig, MomoConfig
        │   ├── controllers/        # admin/, client/, auth/, api/, socket/
        │   ├── dto/                # PC Builder, Coupon, Chat, MoMo, Chart DTOs
        │   ├── entities/           # 16 JPA Entities khớp schema PCGearDB
        │   ├── exceptions/         # GlobalExceptionHandler, NotFoundException
        │   ├── repositories/       # JPA Repositories + Criteria custom filter
        │   ├── security/           # CustomUserDetails, Success/Failure handlers, CurrentUserHelper
        │   └── services/           # admin/, client/, auth/, payment/
        ├── main/resources/
        │   ├── application.properties
        │   ├── static/             # CSS/JS Client & Admin
        │   └── templates/          # Thymeleaf views (client/, admin/, auth/, error/)
        └── test/                   # JUnit Jupiter tests (Phases 2–7) & Node UI tests
```

---

## Lưu ý bảo mật & giới hạn triển khai

- Không commit file `.env`, mật khẩu SQL Server hay API key vào Git.
- Thiếu cấu hình BANK_* sẽ tắt VietQR. COD vẫn khả dụng. MOMO_* chỉ dùng để xử lý giao dịch cũ.
- Khi để trống `GEMINI_API_KEY`, chatbot AI không chặn khởi động ứng dụng và chuyển sang chế độ gợi ý linh kiện nội bộ từ `PCGearDB`.
- `/chat` là API POST JSON (`{"message":"Tư vấn CPU"}`) có CSRF, không phải trang GET; `/ws-chat` là endpoint SockJS/STOMP dành cho người dùng đã đăng nhập.
- Trước production, cấu hình HTTPS, cookie session `secure`, thông tin SQL riêng với quyền tối thiểu và callback MoMo công khai phù hợp môi trường; URL localhost và `trustServerCertificate=true` chỉ phục vụ phát triển local.
- Bộ kiểm thử tự động dùng MockMvc/render Thymeleaf, mock và H2 cho các nhánh ghi/rollback; Giai đoạn 8C đã bổ sung kiểm thử trình duyệt thật cho checkout COD, coupon, hủy đơn và PC Builder ở mobile 375px. Chưa nghiệm thu giao dịch MoMo/Gemini với khóa thật, tải đồng thời trên SQL Server, BIOS, số khe RAM, đầu nguồn GPU, radiator hoặc kích thước PSU.
# TMDT-10
