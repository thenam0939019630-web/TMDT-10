# Review Giai đoạn 8C — E2E giỏ hàng, thanh toán và PC Builder

**Ngày thực hiện:** 28/12/2026  
**Workspace:** `HSF_TEST-main`  
**Run Orca:** `run_d64ca89e2fb7`

## Phạm vi và tình trạng bàn giao

Run được kiểm tra trực tiếp: các task từ Giai đoạn 2 đến 8B đều đã hoàn thành, không có task 8C đang chạy. Antigravity đã dừng vì hết hạn mức; không giao thêm việc cho agent này. Giai đoạn 8C được tiếp tục trực tiếp trên workspace hiện tại.

Trước khi ghi dữ liệu mới, tài khoản `khach1@pcgear.vn` có 2 đơn đã thanh toán (`PCG-2026-0001`, `PCG-2026-0004`) và giỏ có 3 sản phẩm. Không có đơn COD thử nghiệm trước đó.

## Kết quả E2E trên trình duyệt thật

- Đặt một đơn COD với 3 sản phẩm trong giỏ, áp dụng `PCGEAR10` giảm **500.000đ**; tổng tiền hiển thị **12.870.000đ**.
- Đơn tạo thành công: `PCG-4dc5a324-52b0-499f-9874-5658d03f5164`, trạng thái ban đầu **Chờ thanh toán**, giỏ hàng về 0.
- Hủy đơn trên trang đơn hàng, xác nhận dialog; UI báo hủy thành công và đơn chuyển **Đã hủy**.
- Admin coupon hiển thị `PCGEAR10: 0 / 100` sau khi hủy, chứng minh lượt dùng coupon được hoàn.
- Admin tồn kho sau hủy: Ryzen 5 7600 **22**, Gigabyte B650M AORUS Elite AX **16**, G.Skill Trident Z5 Neo RGB 32GB **18**; tồn kho được hoàn lại đúng.
- Không xóa đơn thử nghiệm đã hủy để giữ bằng chứng audit; các đơn và dữ liệu người dùng có trước được giữ nguyên.

## Build PC và responsive

Trên browser thật, chọn `AMD Ryzen 5 7600` + `Gigabyte B650M AORUS Elite AX` + `G.Skill Trident Z5 Neo RGB 32GB`. PC Builder báo cấu hình hoàn toàn tương thích, công suất ước tính **165 W**, nguồn khuyến nghị **250 W**, tổng 3 món **13.370.000đ**.

Ở viewport mobile **375 × 812**, đo được `scrollWidth = clientWidth = 375`, không có tràn ngang. Trang PC Builder hiển thị đầy đủ các combobox và bảng kiểm tra tương thích.

## Lỗi đã phát hiện và sửa

Checkout gặp lỗi Hibernate `A different object with the same identifier value was already associated with this persistence context for entity OrderDetail`. Nguyên nhân là `OrderDetail` có khóa ghép, nhưng collection của `Order` giữ object đầu vào trong khi `saveAll()` có thể trả về instance managed khác do `merge()`.

Đã sửa `OrderServiceImpl`:

- thiết lập quan hệ hai chiều `orderDetail.setOrder(order)`;
- không save lại `Order` lần thứ hai trước `saveAll`;
- thêm các instance mà `saveAll` trả về vào collection managed của `Order`, có fallback tương thích test double.

## Kiểm thử cuối

- Maven offline: **123 tests, 0 failures, 0 errors, 0 skipped — BUILD SUCCESS**.
- JavaScript UI: đạt kiểm tra `mobile-nav.js`, `pc-builder.js` và `phase6-ui.test.cjs`.
- Không gọi MoMo/Gemini thật vì các khóa tích hợp đang để trống; COD đã được kiểm thử E2E thực tế.
- Không reset database, không xóa mã nguồn, không push GitHub.

