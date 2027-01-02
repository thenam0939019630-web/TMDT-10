# Phụ lục API PCGear Store V1.6.1
Chỉ hỗ trợ COD và BANK_TRANSFER cho đơn mới. Session/CSRF, kiểm tra quyền sở hữu, báo giá có chữ ký, số tiền tính lại ở server. Các route MoMo và thanh toán local đã xóa. Đơn lịch sử chỉ đọc.

| Method | Route | Dữ liệu | Kết quả |
|---|---|---|---|
| POST | /cart/checkout/proceed | COD hoặc BANK_TRANSFER, checkoutToken, quoteToken, expectedSubtotal | Redirect đơn hoặc trang VietQR |
| GET | /payment/bank-transfer/{id} | Chủ đơn | Chi tiết |
| GET | /payment/bank-transfer/{id}/qr | Chủ đơn | QR động |
| POST | /payment/bank-transfer/{id}/report | Chủ đơn, CSRF | Chờ xác nhận |
| POST | /admin/orders/{id}/bank | ADMIN, action, reference, note | Đối chiếu thủ công, cập nhật và lưu lịch sử |

# Phụ lục kiến trúc/API V1.5
Spring MVC + Thymeleaf, Spring Security session/CSRF, JdbcTemplate & JPA, SQL Server. Không thêm role, không thêm API ngoài. GET được phép công khai trừ admin; POST yêu cầu đăng nhập, CSRF; admin POST role ADMIN. Role USER và email_verified_at bắt buộc cho khuyến mãi và Price Alert. Không tin userId từ form. Trả HTML/redirect flash, không REST JSON mới ngoại trừ luồng apply-coupon đang có.
| Route | Actor | Data/behavior |
|---|---|---|
| GET /competitive | Guest/User/Admin | Hub, campaign đang mở; chỉ tài khoản hiện tại thấy voucher/theo dõi riêng |
| GET /competitive/battle/{token} | Guest/User | UUID; progress, chủ điều kiện mới thấy code |
| POST /competitive/join/{id} | USER verified | Tạo claim idempotent, Flash cấp voucher ngay |
| POST /competitive/battle/{token}/support | USER verified | Thêm hỗ trợ duy nhất; cấp coupon khi đủ |
| GET /competitive/combo | Public | budget, goal; tối đa 8 combo CPU/MB/RAM |
| POST /competitive/combo/cart | Authenticated | cpu, mb, ram, budget; revalidate, thêm giỏ qua builder |
| GET /competitive/upgrade | Public | cpu, mb, ram, psu, pcCase, gpu?, cooler?, budget, goal; đề xuất nâng cấp |
| POST /competitive/alert | USER verified | productId, target; đăng ký/chỉnh mức giá |
| POST /competitive/alert/{id}/cancel | Owner | Hủy theo dõi nếu không SENDING |
| GET /admin/competitive | ADMIN | Danh sách chiến dịch/các số liệu claim/issue/use |
| POST /admin/competitive | ADMIN | kind, productId, title, step, target, floor, quota, start/end local datetime |
| POST /admin/competitive/{id}/toggle | ADMIN | Bật/tắt cấp ưu đãi mới |
| POST /cart/checkout/apply-coupon | Authenticated | Mã PCG15 kiểm user/SKU/unit price/floor, kết quả báo giá ký |
| POST /cart/checkout/proceed | Authenticated | Token + quote + coupon, khóa product và coupon, kiểm lại scope, atomically consume |
## ERD bổ sung (4 bảng, 3 cột)
- competitive_campaigns N:1 products, kind, step_discount, target_helpers, price_floor, claim_limit, claimed_count, starts_at, ends_at, enabled.
- competitive_claims N:1 campaigns; N:1 users (owner_id); unique(campaign_id,owner_id); UUID token PK; helpers, expires_at; optional coupon_id.
- competitive_supports N:1 claims; N:1 users (helper_id); PK(token,helper_id). Service từ chối self help.
- price_alerts N:1 users, N:1 products; unique(user_id,product_id); target_price, state, attempts, next_attempt_at, claim_id, sent_at.
- coupons: restricted_user_id nullable FK users, restricted_product_id nullable FK products, price_floor nullable. Tất cả NULL đối với voucher cũ; hoặc cả ba có giá trị và FIXED, usage_limit=1. Không đưa coupon riêng vào danh sách public hay form admin cũ. Vẫn liên hệ orders.coupon_id để cập nhật lượt dùng cùng transaction. Audit đơn hàng/kho V1.4 tiếp tục hoạt động.
## State
Campaign: enabled + start/end determines active. Claim: open if not coupon_id and now<expires; completed if coupon issued; expired when now>=expires; Flash issue immediate. Coupon: available while active, in time, unused, correct user and SKU floor; consumed at order, released when order cancellation/failure existing.
Price Alert: WATCHING -> SENDING (compare-and-set claim) -> SENT. SMTP error -> WATCHING (delay), FAILED at 5 tries; abandoned claim recovered after 2 minutes. WATCHING/SENT/FAILED -> CANCELLED; user can rearm if target<current price. Not an order mail event; separate table and same StoreMail sender. Only product and user data from server.
## Tradeoffs
Flash and battle issue scoped vouchers, not alternative prices stored on products. No stock reservation before checkout. Quota means claimed entitlements, not sales; never auto release expired slots. Smart Combo base trio only; Smart Upgrade metrics rule-based not benchmark. Recommendations use present catalog, not arbitrary unknown components. Users remain USER/ADMIN.

Smart Upgrade GET: danh sách trường hiển thị từ controller, giữ đúng tham số API cũ.


## V1.6 — mở rộng
- BANK_TRANSFER tại POST /cart/checkout/proceed: giữ checkoutToken, quoteToken và expectedSubtotal bắt buộc; redirect /payment/bank-transfer/{id}.
- GET /payment/bank-transfer/{id}, GET /payment/bank-transfer/{id}/qr, POST /payment/bank-transfer/{id}/report: chủ đơn USER; CSRF cho POST.
- POST /admin/orders/{id}/bank: ADMIN; action CONFIRM/REJECT/RECHECK/REFUND, reference và note; đối chiếu sao kê trước xác nhận.
- Staff Portal: /staff/messages; quyền và route chi tiết tại ROLE_PERMISSIONS.md, STAFF_CHAT_WORKFLOW.md, STAFF_MANAGEMENT.md.
- Toàn bộ tài liệu V1.5 trước phần này vẫn là nền; FR40–42 bổ sung là đề xuất, chưa thay SRS gốc.
