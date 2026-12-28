# Báo cáo review Giai đoạn 6 — PCGear Store

Ngày kiểm thử: **28/12/2026**, máy local, múi giờ Asia/Ho_Chi_Minh. Người thực hiện: Codex, task `task_bb82f4b97fad`, dispatch `ctx_23740c56c0fd`, run `run_d64ca89e2fb7`.

## Kết luận: PASS sau khi sửa

Đã review và sửa trực tiếp phạm vi PC Builder, engine tương thích, coupon Checkout/Order/MoMo và chatbot. Lần kiểm thử cuối đạt **99 tests, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS**. Kiểm tra JavaScript checkout độc lập bằng Node cũng PASS.

Không chạy DROP/reset/xóa hoặc ghi dữ liệu nghiệp vụ vào `Assignment_1` hoặc `PCGearDB`. Không chạy seed/migration, commit hoặc push. Test tích hợp chỉ đọc dữ liệu seed/render trang; nghiệp vụ ghi dùng mock. Kiểm thử rollback bổ sung có ghi SQL nhưng chỉ vào H2 trong bộ nhớ với tên ngẫu nhiên `phase6_<UUID>`, không liên quan SQL Server. Giữ `spring.jpa.hibernate.ddl-auto=none`; không đọc/in mật khẩu hoặc nội dung `.env`.

## Lỗi đã tìm thấy và sửa

Các đường dẫn Java trong bảng thuộc `E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/`; đường dẫn tài nguyên thuộc `E-CommercePlatform/src/main/resources/`.

| Lỗi | Bản sửa và file |
| --- | --- |
| Checkout gửi hidden mã cũ khi người dùng sửa ô mã sau khi áp dụng; nhập mã chưa áp dụng rồi đặt hàng sẽ bị bỏ qua âm thầm. | `templates/client/checkout.html`: thay đổi input lập tức xóa mã đã áp dụng và tổng giảm giá; submit bị chặn khi mã hiện nhập chưa được áp dụng, kèm hướng dẫn bấm Áp dụng. Không nhập mã vẫn đặt hàng bình thường. |
| Phản hồi kiểm tra coupon cũ có thể đến muộn, ghi đè mã mới hoặc tự áp dụng lại mã vừa gỡ. | `checkout.html`: đánh số request, vô hiệu hóa request cũ khi nhập/gỡ/gửi yêu cầu mới; chỉ phản hồi mới nhất được cập nhật UI. Gửi mã mới xóa ngay kết quả áp dụng cũ. |
| Kết quả tương thích cũ có thể ghi đè lựa chọn mới hoặc xuất hiện lại sau khi reset cấu hình. | `static/client/js/pc-builder.js`: đánh số request tương thích; bỏ qua phản hồi và lỗi kết nối của request cũ, kể cả khi cấu hình mới rỗng. |
| PC Builder âm thầm bỏ qua phần tử null hoặc thiếu productId; payload lỗi có thể bị đánh giá như cấu hình rỗng/hợp lệ. | `services/client/impl/PcBuilderServiceImpl.java`: từ chối item null, thiếu ID hoặc ID <= 0 bằng 400; giữ các kiểm tra slot, category, trùng slot, giới hạn số lượng và active. |
| Preview coupon có cấu hình discountType lạ ném exception thay vì kết quả invalid; maxDiscountAmount âm bị bỏ qua và có thể làm mất trần giảm giá. | `services/client/impl/CouponClientServiceImpl.java`: kiểm tra loại PERCENT/FIXED và trần không âm trong eligibility, dùng chung cho preview/consume. |
| Đơn MoMo với giá sản phẩm có phần lẻ dưới 1 VND vẫn giữ finalPrice lẻ, làm `longValueExact()` lỗi khi tạo URL thanh toán. | `services/client/impl/OrderServiceImpl.java`: làm tròn finalPrice của MoMo về đồng bằng HALF_UP trước khi lưu/kiểm tra > 0. Giữ subtotal và snapshot giá gốc dạng DECIMAL để tương thích hồi quy trước. Ví dụ subtotal 200.50 thành số tiền MoMo 201; chênh lệch dưới 1 đồng là làm tròn thanh toán, không phải coupon. |
| Các giao dịch nhiều sản phẩm khóa theo thứ tự giỏ hàng/chi tiết, có thể khóa chéo khi đặt hàng hoặc bù tồn kho theo thứ tự khác nhau. | `OrderServiceImpl.java` và `services/payment/impl/MomoPaymentServiceImpl.java`: khóa sản phẩm theo productId tăng dần trong create/cancel/IPN thất bại; coupon được khóa sau sản phẩm. Không thay đổi cách xác thực chữ ký MoMo. |

## Các hạng mục đã xác nhận

### PC Builder và tương thích

- CPU–Mainboard: so socket; RAM–Mainboard/CPU: so chuẩn RAM theo token chính xác. Cooler kiểm tra danh sách socket hỗ trợ và chiều cao; GPU kiểm tra chiều dài với case.
- Form factor dùng token đã chuẩn hóa, có alias mATX/Micro-ATX và ITX/Mini-ITX; **ATX không khớp Micro-ATX**. Regression test xác nhận cả không khớp và alias khớp.
- Công suất ước tính = CPU TDP + GPU TDP + overhead 100W; nguồn khuyến nghị lấy giá trị lớn hơn giữa mức có dự phòng 25%, làm tròn lên bội số 50W và GPU recommended_psu_watt. Nguồn dưới công suất tiêu thụ là lỗi; dưới khuyến nghị là cảnh báo. Cooler TDP thấp là cảnh báo. Đây là ước tính, phụ thuộc dữ liệu thông số catalog.
- Slot được giới hạn theo catalog, category phải đúng slot, không trùng slot, số lượng 1..10; CPU/Mainboard/GPU/PSU/Case/Cooler chỉ cho 1; sản phẩm inactive bị từ chối. Sản phẩm thiếu tồn kho có cảnh báo khi check và bị chặn khi thêm giỏ.
- GET `/pc-builder` và POST `/pc-builder/check-compatibility` công khai; POST check vẫn bắt CSRF. Save, my-builds, delete, add-to-cart và add saved build yêu cầu đăng nhập. Test xác nhận thiếu CSRF bị 403, guest bị login/401 tùy endpoint.
- Mọi đọc/cập nhật/xóa/add giỏ build đã lưu dùng `findByIdAndUserId`. Test user khác không tải, cập nhật, xóa hoặc thêm build của chủ sở hữu. Các yêu cầu này dừng trước thao tác ghi DB.
- `pc-builder.js` dùng `textContent`, `createElement`, `appendChild`, không có `innerHTML`. `pc-builder.html`/`my-builds.html` dùng `th:text`, `th:value`, `th:data-*`, không dùng `th:utext`; link sản phẩm là đường dẫn nội bộ theo ID. Rà soát không thấy nội suy tên/spec/purpose vào HTML không escape.
- Hai entry point `addSelectionToCart` và `addSavedBuildToCart` có transaction bao ngoài; CartService dùng REQUIRED. Regression test qua Spring transaction interceptor, DataSourceTransactionManager và H2 thật: ghi linh kiện đầu, linh kiện sau báo thiếu tồn kho, toàn bộ ghi đầu bị rollback; dòng giỏ có sẵn được giữ nguyên. CartService trong test được mock để thực hiện SQL thử nghiệm, nên đây là bằng chứng rollback của ranh giới service, không phải E2E JPA CartService trên SQL Server.

### Coupon và đơn hàng

- PERCENT làm tròn giảm giá HALF_UP về VND; FIXED làm tròn tương tự. Có trần maxDiscountAmount, không giảm quá subtotal, không có discount/final âm. Eligibility kiểm tra active, start/end, minimum, usageLimit và discountValue hợp lệ.
- `CouponRepository.findByCodeIgnoreCaseForUpdate` và `findByIdForUpdate` dùng `PESSIMISTIC_WRITE`. Consume chạy trong transaction, kiểm tra limit sau khi khóa và tăng bộ đếm; release khóa lại coupon, giảm khi > 0.
- Create/cancel/IPN dùng thứ tự sản phẩm tăng dần rồi coupon. Cancel khóa order trước, chỉ cho PENDING với shipping PENDING/PROCESSING; đổi trạng thái trước khi release. IPN khóa order và chỉ bù khi PENDING; lần gọi lặp không hoàn tồn/coupon thêm. Release bản thân nhận couponId không phải API idempotent theo order: tính chống hoàn lặp dựa vào order lock/trạng thái của caller.
- Khi không tạo được URL MoMo, controller gọi cancelOrder để trả tồn và lượt coupon, giữ giỏ hàng. Test mới kiểm tra lời gọi compensation này. Test IPN FAILED kiểm tra trả tồn/coupon đúng một lần; test COD cancel cũng xác nhận chỉ hoàn một lần. Test Giai đoạn 2 vẫn kiểm tra chữ ký, số tiền và callback lặp.
- Tổng tiền được tính lại từ giá sản phẩm dưới khóa; không tin giá/discount từ client. Không coupon vẫn đi qua overload OrderService cũ; toàn bộ hồi quy Giai đoạn 2–5 PASS. MoMo final <= 0 sau làm tròn bị từ chối để người dùng chọn COD.
- Checkout có CSRF header cho apply-coupon; form POST Thymeleaf có CSRF. Hiển thị subtotal, discount và final theo phản hồi server; order-detail dùng subtotalPrice/discountAmount/finalPrice đã lưu, có fallback subtotal cho đơn cũ.
- Node test chạy script checkout thật với DOM tối thiểu và fetch được điều khiển thời điểm: không coupon; mã chưa áp dụng; áp dụng thành công; sửa mã; CSRF; phản hồi đảo thứ tự; gỡ mã khi request còn chờ.

### AI Chatbot

- `GEMINI_API_KEY=''` không tạo ChatClient; fallback giữ chuỗi **chưa được kích hoạt**, hướng dẫn `/pc-builder` và gợi ý sản phẩm catalog phù hợp.
- Controller chỉ nhận message dạng String, trim và giới hạn 1000 ký tự; null, thiếu, số, boolean, object, array và chuỗi trắng không gây ClassCastException. Test trực tiếp và HTTP thực tế trả 400 cho payload không hợp lệ.

## Kiểm thử thực tế

Lệnh bắt buộc chạy tại `E-CommercePlatform`:

```sh
GEMINI_API_KEY='' MOMO_PARTNER_CODE='' MOMO_ACCESS_KEY='' MOMO_SECRET_KEY='' mvn -o test
```

Lần cuối: **13:17:16 ICT, 28/12/2026**, Maven **12.527 giây**, exit code **0**.

| Test class | Số test | Failures / Errors / Skipped |
| --- | ---: | --- |
| Phase2RegressionTests | 13 | 0 / 0 / 0 |
| Phase3RegressionTests | 11 | 0 / 0 / 0 |
| Phase3SecurityTests | 13 | 0 / 0 / 0 |
| Phase4StorefrontTests | 13 | 0 / 0 / 0 |
| ApplicationTests | 5 | 0 / 0 / 0 |
| Phase5AdminTests | 14 | 0 / 0 / 0 |
| Phase5AdminRegressionTests | 12 | 0 / 0 / 0 |
| Phase6FeatureTests | 10 | 0 / 0 / 0 |
| Phase6RegressionTests | 8 | 0 / 0 / 0 |
| **Tổng** | **99** | **0 / 0 / 0** |

Lệnh kiểm tra bổ sung:

```sh
node src/test/js/phase6-ui.test.cjs
node --check src/main/resources/static/client/js/pc-builder.js
```

Cả hai exit code 0. Kết quả Node: `PASS: checkout coupon input, submit, CSRF, remove, and stale response checks`.

Chứng cứ: `database/phase6-review/mvn-test.log`, `E-CommercePlatform/target/surefire-reports/TEST-*.xml` và test nguồn mới `src/test/java/com/group4/ecommerceplatform/Phase6RegressionTests.java`, `src/test/js/phase6-ui.test.cjs`. `pom.xml` bổ sung H2 2.4.240 ở scope test; dependency đã có local cache và bộ test chạy offline được.

Lượt đầu trong sandbox thực sự thất bại vì TCP local/Mockito attach bị chặn: 90 tests, 6 failures, 76 errors, 0 skipped, log `/tmp/phase6-mvn-initial.log`. Sau khi dùng cơ chế escalation để truy cập SQL Server local, lượt trung gian đạt 96/96 và lượt cuối sau bổ sung test đạt 99/99. Không dùng kết quả cũ thay cho lần chạy cuối.

## Giới hạn và bàn giao Giai đoạn 7

- HTTP được kiểm tra bằng MockMvc/Spring Security và render Thymeleaf thật; JavaScript được thực thi bằng Node với DOM tối thiểu, chưa click E2E trên trình duyệt.
- Không gọi Gemini hay MoMo thật do cố ý để trống khóa. Không ghi thử CRUD/đặt hàng vào DB nghiệp vụ; chưa stress-test cạnh tranh PESSIMISTIC_WRITE trên SQL Server. Thứ tự khóa và tính chống hoàn lặp đã review mã, kiểm thử thứ tự gọi/nhánh trạng thái bằng mock; H2 chỉ kiểm chứng transaction rollback như mô tả.
- Giữ các spec key và luật tương thích hiện hành. Engine chỉ so các thông số có mặt và đọc số nguyên từ catalog; cần duy trì spec đúng khi nhập sản phẩm. Chưa kiểm tra BIOS revision, số khe RAM, đầu cấp điện GPU, radiator hoặc kích thước PSU vì ngoài luật Giai đoạn 6.
- Với dữ liệu có phần lẻ dưới một đồng, MoMo làm tròn finalPrice; subtotal/snapshot vẫn giữ DECIMAL cho tương thích trước. Dữ liệu seed VND nguyên không phát sinh chênh lệch.
- Khi bổ sung nơi hoàn coupon mới, phải khóa order và kiểm tra chuyển trạng thái đúng một lần, rồi khóa sản phẩm tăng dần trước coupon; không gọi release riêng lặp lại mà thiếu trạng thái order.
- **Chưa dọn template thừa `auth/example.html`, chưa viết lại README, chưa làm trước Giai đoạn 7.** Không có migration mới hoặc thay đổi dữ liệu cần bàn giao.
