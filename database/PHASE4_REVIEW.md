# Review Giai đoạn 4 — PCGear Store

**Kết luận: PASS sau khi sửa lỗi.** Reviewer/tester/bug-fixer: Codex; run `run_d64ca89e2fb7`, task `task_ca2769449b2f`.

Kiểm thử hoàn tất trên máy cục bộ lúc **00:58:30 ngày 28/12/2026 (UTC+7)**. Phạm vi: storefront, bộ lọc sản phẩm, trang chi tiết, rebrand Client/Auth và tương thích bảo mật Giai đoạn 3.

## Lỗi phát hiện và sửa trực tiếp

| Lỗi | Cách sửa | Kiểm chứng |
| --- | --- | --- |
| Tìm kiếm `%`, `_` được hiểu là wildcard; SQL Server còn diễn giải `[` thành mẫu LIKE | Escape `!`, `%`, `_`, `[` và truyền escape character `!` vào từng Criteria `like` | Đối chiếu ID và count với phép tìm chuỗi literal trên dữ liệu thật, gồm `%`, `_`, `[`, `!`, chuỗi giống SQL injection và `RTX` |
| `page > totalPages` trả trang rỗng, số trang hiển thị không hợp lệ; ép offset long sang int có thể tràn số | Chạy count trước, giới hạn trang về trang cuối trước khi tính offset; dùng số trang thực từ kết quả để render | `page=2147483647`, size 2/48 vẫn HTTP 200; trang cuối có dữ liệu; kết quả rỗng về trang 1 |
| Link phân trang/lọc danh mục làm mất `size` | Giữ size trong tất cả link lọc/phân trang và input ẩn của form | MockMvc và thao tác browser đổi trang xác nhận đủ category, brand, minPrice, maxPrice, search, sort, size |
| Giá âm bị bỏ qua, `maxPrice=0` bị hiểu là không giới hạn; khoảng giá đảo chỉ đổi trong service nên UI khác truy vấn | Chuẩn hóa giá âm về 0, giữ cận trên 0, đổi hai cận khi ngược ở controller và service | Giá đảo hiển thị đúng; giá âm/0 không trả sản phẩm có giá dương |
| ID danh mục/thương hiệu 0 hoặc âm bị bỏ qua, vô tình hiển thị toàn bộ hàng | Khi ID được cung cấp luôn áp dụng điều kiện bằng ID; ID không có dữ liệu trả danh sách rỗng | ID -1, 0, Integer.MAX_VALUE cho cả hai bộ lọc: HTTP 200, totalItems=0 |
| `/products/0` và ID âm trả 400 thay vì 404 | Dùng NotFoundException cho ID sản phẩm không hợp lệ | MockMvc xác nhận 404 cho 0, -1 và ID không tồn tại |
| Gallery không hoạt động khi không có thumbnail; 1 ảnh gallery bị ẩn; không chọn lại được thumbnail sau khi đổi ảnh | Fallback về ảnh gallery đầu tiên; hiện các ảnh bổ sung từ 1 ảnh; thêm nút thumbnail; loại nút có URL trùng thumbnail | Render Thymeleaf thật bằng fixture trong bộ nhớ, cả trường hợp thiếu/có thumbnail; browser với seed không còn nút ảnh lặp |
| Session cũ có thể tiếp tục hiển thị thông tin/quyền quản trị trên storefront dù không còn principal | Xóa user/userId/userName/userRole cũ khi không xác thực | Kiểm thử session có userRole ADMIN không còn render link quản trị và thuộc tính cũ bị xóa |
| Breadcrumb tên linh kiện dài trên điện thoại bị ép thành cột chữ rất hẹp | Cho breadcrumb xuống dòng, tên sản phẩm chiếm một hàng ở màn hình <=600px | Orca browser 390x844, không tràn ngang và breadcrumb wrap |
| Auth login còn liên kết hỗ trợ `href="#"` | Thay bằng liên hệ tài khoản `mailto:support@pcgear.vn` | Review nguồn; không triển khai quy trình reset mật khẩu ngoài phạm vi |

## Review bảo mật và tương thích

- Home, products và product-detail giữ meta `_csrf`, `_csrf_header`. Form thay đổi trạng thái dùng `th:action` và POST, bao gồm logout trong header và thêm giỏ hàng; Thymeleaf tự chèn token ẩn. Browser xác nhận meta token và token form giỏ hàng hiện diện.
- Dữ liệu động tên, mô tả, danh mục, thương hiệu, thông số dùng `th:text`; search dùng `th:value`. Review/review-user được escape trước khi đưa vào innerHTML. Test payload script ở search và thông số không render thành HTML thực thi.
- Chat admin dùng SockJS `/ws-chat` cùng origin, nội dung tin nhắn dùng textContent; cấu hình WebSocket không mở allowed origins wildcard. Chat AI lấy CSRF từ meta và escape HTML trước khi render liên kết nội bộ sản phẩm.
- Criteria API dùng giá trị tham số, không ghép SQL từ search/sort. Sort chỉ chọn các trường cố định. Main query và count query tạo Root/Join/Predicate riêng, cùng điều kiện; các join many-to-one không nhân số sản phẩm.
- Toàn bộ 24 test Giai đoạn 3 vẫn đạt, gồm role/IDOR, CSRF, session fixation/logout, same-origin SockJS và quyền STOMP.
- Không còn `TechStore`/`laptop_mac` trong Client/Auth đang sử dụng; chỉ còn `auth/example.html`, được giữ đúng ngoại lệ dọn ở Giai đoạn 7.

## Chức năng và giao diện đã kiểm chứng

- Trang chủ lấy dữ liệu động: **10 danh mục, 18 thương hiệu, 8 sản phẩm nổi bật** trên seed hiện tại; rebrand PCGear Store hiển thị đúng.
- Bộ lọc kết hợp category CPU, brand AMD, giá 4–12 triệu, search Ryzen, sort price_asc cho 2 sản phẩm. Browser thử size=1 và page=2147483647 hiển thị sản phẩm cuối; bấm Trước về trang 1 giữ đầy đủ tham số.
- Count tổng và tập ID qua từng trang size=1 được đối chiếu độc lập với dữ liệu đọc từ repository; không trùng/mất sản phẩm trong bộ lọc kiểm tra.
- Tham số optional rỗng và keyword khoảng trắng không gây lỗi. Giá đảo, giá âm, size<=0, size quá lớn, page<=0 và page quá lớn được xử lý. Tham số numeric sai định dạng trả HTTP 400, không phải 500.
- Trang chi tiết hiển thị gallery, brand/category links, SKU, giá bán/giá gốc, bảo hành, thông số `product.specifications`, sản phẩm cùng danh mục. Browser `/products/3` xác nhận socket AM5, DDR5, xung 5.1 GHz, TDP 65 W; review API tải được.
- Sản phẩm không tồn tại và ID không hợp lệ trả 404. Sản phẩm inactive được kiểm chứng bằng repository mock/fixture trong bộ nhớ, không sửa cờ active của bản ghi thật.
- Kiểm tra GET toàn bộ URL khác nhau trong header/footer: `/`, `/products` và các sort, `/auth/login`, `/auth/register` đạt 200; `/cart`, `/orders` chuyển tới login khi chưa xác thực. Link trong payment-success/payment-failed chỉ đến `/orders`, `/cart`, `/products`, email hỗ trợ, đều hợp lệ theo route/GET đã kiểm tra.
- Đã xem ảnh chụp desktop và mobile. Home, products, detail ở viewport 390px đều có scrollWidth=390, không tràn ngang. Ảnh seed hiện là placeholder của dữ liệu sẵn có.

Ảnh bằng chứng: [Trang chủ desktop](phase4-review/home-desktop.png), [Trang chủ mobile](phase4-review/home-mobile.png), [Chi tiết mobile sau sửa](phase4-review/detail-mobile.png).

## Kết quả kiểm thử thực tế

Chạy tại `E-CommercePlatform`, dùng `.env` có sẵn, không in thông tin bí mật:

```sh
GEMINI_API_KEY='' MOMO_PARTNER_CODE='' MOMO_ACCESS_KEY='' MOMO_SECRET_KEY='' mvn -o test
```

| Bộ test | Số test | Failures | Errors | Skipped |
| --- | ---: | ---: | ---: | ---: |
| Phase2RegressionTests | 13 | 0 | 0 | 0 |
| Phase3SecurityTests | 13 | 0 | 0 | 0 |
| Phase3RegressionTests | 11 | 0 | 0 | 0 |
| Phase4StorefrontTests | 13 | 0 | 0 | 0 |
| ApplicationTests | 5 | 0 | 0 | 0 |
| **Tổng** | **55** | **0** | **0** | **0** |

**BUILD SUCCESS**, 9.819 giây, lần chạy cuối kết thúc 2026-12-28T00:58:30+07:00. Phase4StorefrontTests được mở rộng từ 5 lên 13 test. Surefire XML/text nằm tại `E-CommercePlatform/target/surefire-reports/`; log lần cuối tại `/tmp/pcgear-phase4-final.log`.

Minh bạch các lượt trước: lượt đầu trong sandbox bị chặn TCP tới SQL Server và hạn chế Mockito attach, không được coi là kết quả chức năng; chạy ngoài sandbox với quyền truy cập cục bộ được duyệt đã thành công. Một lượt bổ sung fixture gallery lỗi do tái sử dụng view resolver thuộc application context khác; đã sửa test dùng resolver riêng và chạy lại toàn bộ đạt 55/55, sau đó chạy toàn bộ lần cuối sau các chỉnh sửa UI cũng đạt 55/55.

Kiểm tra browser dùng ứng dụng Spring Boot cục bộ ở cổng 18084 với API key/payment credentials để rỗng. Chỉ duyệt trang và GET, không đặt hàng, cập nhật giỏ, gửi review/chat hay thanh toán thật.

## File chỉnh sửa và bàn giao Giai đoạn 5

Các đường dẫn nguồn sau có prefix `E-CommercePlatform/src/`:

- `main/java/com/group4/ecommerceplatform/repositories/customs/impl/ProductRepositoryCustomImpl.java`
- `main/java/com/group4/ecommerceplatform/services/client/impl/ProductServiceImpl.java`
- `main/java/com/group4/ecommerceplatform/controllers/client/ClientProductController.java`
- `main/resources/templates/client/products.html`
- `main/resources/templates/client/product-detail.html`
- `main/resources/templates/auth/login.html`
- `main/resources/static/client/product-detail.css`
- `test/java/com/group4/ecommerceplatform/Phase4StorefrontTests.java`

Giữ các regression test này khi làm Giai đoạn 5. Không mở rộng sang CRUD Brand/User/Coupon/Order Detail của Admin hoặc PC Builder trong lượt review này. Không có blocker Giai đoạn 4 còn mở; fixture gallery/XSS/inactive dùng dữ liệu trong bộ nhớ để tránh chỉnh seed.

**Tuân thủ dữ liệu:** không DROP/xóa/reset hay ghi dữ liệu nghiệp vụ vào Assignment_1/PCGearDB; cấu hình `ddl-auto=none` được giữ nguyên, các test DB chỉ đọc và các thao tác nghiệp vụ trong unit test dùng mock. Không chạy git commit hoặc git push. Thư mục workspace hiện không phải Git repository, nên không có git diff để đính kèm.
