# Triển khai PCGear V1.6.1 lên Render và Neon

Bản này tích hợp phiên bản 8280b5b với cấu hình Render, PostgreSQL và ảnh của f992172. Nhánh triển khai là deploy/render-neon. Không dùng các script SQL Server trên Neon. Không chạy kiểm thử Maven với database cá nhân hoặc production.

## Nâng cấp website đang chạy

1. Sao lưu Neon và tạo một nhánh database thử từ production. Ghi lại số tài khoản, đơn, tổng tiền theo trạng thái và số tin nhắn trước khi chuyển. Chạy database/upgrade_neon_v161.sql một lần trên nhánh thử. Script dành cho bản 16 bảng, kể cả bản đã thêm role STAFF. Nếu đã nâng cấp hoặc nhận lỗi, kiểm tra schema trước khi chạy thêm. Không dùng database/neon.sql để nâng cấp.
2. Trong Render → Environment giữ DB_URL, DB_USERNAME, DB_PASSWORD. Dùng jdbc:postgresql://HOST:5432/neondb?sslmode=require với đúng hostname và database. Thiết lập các biến ngân hàng và email bên dưới. Nếu dùng môi trường thử, trỏ sang nhánh Neon thử và thông tin ngân hàng thử. Không chuyển tiền thật.
3. Trước khi cập nhật production, tạm ngừng ghi dữ liệu, sao lưu rồi chạy database/upgrade_neon_v161.sql trên đúng database và đối chiếu lại số liệu. Các lệnh ALTER nằm trong một transaction. Đơn MoMo cũ vẫn giữ lịch sử. Bản mới chỉ cho đặt COD và chuyển khoản ngân hàng.
4. Từ bản clone PCGear-Integration, kiểm tra git status và git remote -v. Khi sẵn sàng deploy, chạy git push origin HEAD:deploy/render-neon. Không force push. Nếu nhánh từ xa đã thay đổi, đối chiếu thay đổi trước. Render có thể tự deploy ngay khi push. Nếu tự deploy bị tắt thì chọn Manual Deploy → Deploy latest commit.
5. Kiểm tra log Started Application, mở /products, thử COD, kiểm tra mã QR và phân quyền. Nếu phát sinh lỗi trước khi nhận dữ liệu mới, khôi phục bản sao Neon và commit Render tương ứng. Nếu đã có đơn mới, đối soát dữ liệu trước khi phục hồi.

~~~sql
SELECT count(*) FROM users;
SELECT payment_method, payment_status, count(*), sum(final_price) FROM orders GROUP BY 1,2;
SELECT count(*), count(conversation_id) FROM messages;
SELECT count(*) FROM products;
~~~

## Cài mới

Chỉ chạy database/neon.sql trên database trống. Script đã có 29 bảng và 30 sản phẩm. Không chạy script upgrade sau đó. Không có tài khoản mặc định. Dùng render.yaml ở gốc và nhánh deploy/render-neon.

## Thanh toán

COD hoạt động độc lập. Để bật VietQR nhập cả bốn biến vào Environment của dịch vụ rồi lưu và deploy lại.

| Biến | Nội dung |
|---|---|
| BANK_CODE | BIN 6 chữ số của ngân hàng nhận |
| BANK_ACCOUNT_NUMBER | Số tài khoản 1–19 chữ số, giữ các số 0 đầu |
| BANK_ACCOUNT_NAME | Tên chủ tài khoản |
| BANK_NAME | Tên ngân hàng |

Kiểm tra người nhận, số tiền và nội dung PCGEAR kèm ID đơn trước khi mở cho khách. Khi khách báo đã chuyển, đơn chờ đối soát. Admin kiểm tra giao dịch thực tế trên ngân hàng rồi nhập mã giao dịch để xác nhận. QR không tự xác nhận tiền về. Nhân viên không được xác nhận thanh toán.

## Tài khoản và OTP

Admin vào /admin/staff để quản lý nhân viên. Nhân viên đăng nhập vào /staff/messages để nhận hội thoại, tư vấn và chuyển hỗ trợ. Theo phân quyền V1.6.1, /admin/orders chỉ dành cho admin. Không chép bản vá staff-update.zip cũ lên phiên bản này.

Đăng ký và quên mật khẩu cần cấu hình email. Đặt MAIL_ENABLED=true, MAIL_FROM, MAIL_HOST, MAIL_PORT, MAIL_USERNAME, MAIL_PASSWORD theo nhà cung cấp. Nếu dùng SMTP xác thực qua STARTTLS đặt MAIL_SMTP_AUTH=true, MAIL_STARTTLS=true, MAIL_STARTTLS_REQUIRED=true. Render Free chặn cổng 25, 465, 587. Chọn nhà cung cấp có cổng 2525 và STARTTLS nếu dùng gói Free. Xem [giới hạn Render](https://render.com/docs/free). Đặt OTP_SECRET bằng chuỗi Base64 của 32 byte ngẫu nhiên, giữ ổn định giữa các lần deploy. Không đưa biến bí mật vào Git.

## Kiểm thử cục bộ

Dùng Java 21 và Maven. Tại thư mục gốc chạy mvn -f E-CommercePlatform/pom.xml -Ph2 clean package. Bộ kiểm thử dùng H2 và dữ liệu mẫu riêng. Chỉ dùng database QA độc lập cho các bài kiểm thử PostgreSQL.
