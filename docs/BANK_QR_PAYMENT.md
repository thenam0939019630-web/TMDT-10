# Chuyển khoản VietQR trên macOS

## Cài đặt và nâng cấp

Dùng Java 21, Maven 3.9+ và SQL Server. Nếu chạy bằng Docker, bật container SQL trước. Kiểm tra `java -version`, `mvn -version` và cổng SQL 1433. Ứng dụng không tự cập nhật schema.

- Cài mới trên catalog trống bằng [pcgear_db.sql](../database/pcgear_db.sql). Script tạo PCGearDB, các bảng hỗ trợ, cấu trúc VietQR và dữ liệu mẫu.
- Khi nâng cấp, dừng tiến trình cũ, sao lưu và kiểm tra khả năng khôi phục. Chỉ triển khai thật khi chủ cửa hàng xác nhận. Trong DBeaver hoặc sqlcmd chọn đúng database và chạy ở chế độ hiểu dấu GO. Nếu thiếu bảng support_conversations hoặc cột users.session_version, áp dụng [staff_support.sql](../database/staff_support.sql) trước. Chạy [bank_transfer.sql](../database/bank_transfer.sql) riêng. Không chạy lại seed trên database kinh doanh.
- So sánh số đơn, số giao dịch và tổng giá trị theo trạng thái trước và sau. Kiểm tra trước khi cho phép ghi mới. Nếu sai, ngừng triển khai và khôi phục theo bản sao lưu. Không gỡ các cột sau khi đã nhận đơn mới.

```sql
SELECT DB_NAME() AS catalog;
SELECT payment_method,payment_status,COUNT(*) AS orders_count,SUM(final_price) AS amount
FROM orders GROUP BY payment_method,payment_status;
SELECT payment_gateway,status,COUNT(*) AS tx_count,SUM(amount) AS amount
FROM transaction_histories GROUP BY payment_gateway,status;
```

## Cấu hình máy chủ

Tại thư mục gốc, `cp -n .env.example .env` và `chmod 600 .env`. Dùng trình soạn thảo điền DB_URL, DB_USERNAME, DB_PASSWORD và bốn trường dưới vào .env. Mỗi trường chỉ xuất hiện một lần. Không đặt dấu nháy quanh giá trị.

```dotenv
BANK_CODE=
BANK_ACCOUNT_NUMBER=
BANK_ACCOUNT_NAME=
BANK_NAME=
```

| Biến | Giá trị |
|---|---|
| BANK_CODE | BIN sáu chữ số theo [danh sách ngân hàng VietQR](https://www.vietqr.io/api-bank), BIDV dùng 970418 |
| BANK_ACCOUNT_NUMBER | Số tài khoản nhận, giữ nguyên số 0 đầu nếu có, ứng dụng hỗ trợ 1–19 chữ số |
| BANK_ACCOUNT_NAME | Tên chủ tài khoản theo ngân hàng |
| BANK_NAME | Tên ngân hàng hiển thị |

Thiếu trường, sai định dạng BIN hoặc tài khoản sẽ tắt chuyển khoản. COD không phụ thuộc ngân hàng. Tên và thông tin nhận tiền được hiển thị cho chủ đơn có thể thanh toán. Không lưu PIN, OTP, thông tin đăng nhập ngân hàng trong dự án. Thay đổi cấu hình cần khởi động lại. Các đơn chưa thanh toán dùng thông tin hiện tại của máy chủ. Trước khi đổi ngân hàng cần đối soát đơn đang mở và ảnh QR đã được tải về.

Từ thư mục gốc, sau khi nâng cấp database và chọn một cổng trống:

```bash
cd E-CommercePlatform
SERVER_PORT=18191 mvn spring-boot:run
```

Mở http://127.0.0.1:18191/auth/login. Biến môi trường tiến trình ghi đè .env. Bản xem thử 18190 dùng tài khoản QA giả, tách khỏi cấu hình sử dụng thực tế. Không chuyển tiền vào QR thử nghiệm.

## Tạo QR

Đăng nhập khách hàng, thêm linh kiện, chọn thanh toán, nhập địa chỉ, áp dụng coupon, chọn VietQR và xác nhận đơn. Có thể mở lại tại Đơn hàng. Máy chủ lấy số tiền từ đơn đã tính lại dưới khóa sản phẩm, làm tròn VND sau giảm giá. Số tiền phải dương và tối đa 13 chữ số. Nếu giảm hết tiền hãy chọn COD.

Theo [tài liệu định dạng VietQR của NAPAS, bản 1.0](https://kiemtrabank.com/documents/QR_Format_T%26C_v1.0_VN_092021.pdf), ứng dụng tạo mã động, trường 38 gồm GUID A000000727, BIN, số tài khoản và dịch vụ QRIBFTTA. Trường 53 dùng 704, 54 chứa số tiền, 58 là VN, 62.08 chứa PCGEAR ghép ID đơn. Trường 63 là CRC-16/CCITT-FALSE. Tên chủ tài khoản hiển thị để người chuyển đối chiếu với tên do ứng dụng ngân hàng trả về. ZXing sinh PNG tại máy chủ, không gửi dữ liệu tài khoản tới API ảnh bên ngoài.

Quét và kiểm tra người nhận, số tiền và nội dung trước khi xác nhận trên ứng dụng ngân hàng. Nếu bất kỳ mục nào sai, dừng giao dịch. Khi ảnh lỗi có thể sao chép từng trường để nhập tay. Nút báo đã chuyển chỉ có tác dụng thông báo cho cửa hàng. Xem [hướng dẫn đối soát](PAYMENT_WORKFLOW.md).
