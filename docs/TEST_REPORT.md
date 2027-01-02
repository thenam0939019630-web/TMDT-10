# PCGear Store V1.6.1 — COD & VietQR only (RC)
Nguồn: PCGear Store V1.6 Unified RC, commit nền GitHub eb2ec0a. Điều chỉnh theo quyết định nhóm: bỏ QR MoMo cá nhân, mô phỏng, MoMo Sandbox. Giữ chức năng khác. Không sửa kho nguồn GitHub từ xa.

| Kiểm tra đã chạy | Kết quả |
|---|---|
| Portable báo giá V1.2 | 10 PASS |
| Portable OTP/thông số V1.3 | 32 PASS |
| Portable cạnh tranh V1.5 | 40 PASS |
| Portable thanh toán/QR V1.6.1 | 14 PASS (bao gồm từ chối 3 phương thức cũ) |
| SQLite adapted V1.5 | 21 PASS |
| Tổng cộng | 117 PASS |
| Parse AST 172 Java | 0 lỗi cú pháp, không phải compile framework |
| Node syntax | PASS |
| Schema tĩnh SQL Server/H2 | 29 bảng khớp, 2 SQL, 2 radio; upgrade không tạo hoặc xóa local_payment_records lịch sử |
| Maven -Ph2 test | BLOCKED: DNS không tải được Spring Boot parent POM 4.0.1 |
| SQL Server thực tế / Playwright E2E / SMTP | NOT RUN |

Các test cũ dành riêng cho ba luồng đã ngừng được bỏ hoặc chuyển sang kiểm tra từ chối; không đưa kết quả test lịch sử V1.6 vào con số mới. FR18 và checklist đã điều chỉnh; giữ 34 FR gốc theo số ID và 8 FR mở rộng. Bản Word/SRS/ERD báo cáo gốc chưa được sửa lần này.

Cài mới chạy pcgear_db.sql (29 bảng). Nâng cấp chạy upgrade_pcgear_db.sql trên bản sao, không seed lại. Bảng local_payment_records nếu tồn tại được giữ chỉ để lưu dữ liệu cũ. Đơn cũ hiển thị lịch sử, không còn callback/đối soát qua hệ thống; phải xử lý giao dịch dở dang thủ công trước nâng cấp. Đơn mới chỉ COD/VietQR; check constraint WITH NOCHECK nếu có đơn lịch sử, vẫn kiểm tra ghi mới. Số bảng có thể là 30 nếu còn bảng lưu trữ.

Chạy .\mvnw.cmd -Ph2 test trên máy nhóm; mở checkout kiểm tra 2 radio, thử COD, VietQR (QR giả trong môi trường QA), đối soát, hủy và hoàn tiền; thử OTP và các module còn lại. Không dùng tiền thật để demo. Chỉ chốt phiên bản cuối khi kiểm thử runtime đạt.
