# Báo cáo review Giai đoạn 5 — PCGear Store

Ngày kiểm thử: **28/12/2026**, máy local, múi giờ Asia/Ho_Chi_Minh.  
Người thực hiện: Codex, nhiệm vụ `task_8a2410eb9fb7`, run `run_d64ca89e2fb7`.

## Kết luận: PASS sau khi sửa

Đã review các repository, service, controller, template Admin và test được giao; đã sửa trực tiếp các lỗi dưới đây. Lần chạy cuối đạt **81 tests, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS**. Trong đó Giai đoạn 5 có **26 tests**: 14 test trong `Phase5AdminTests`, 12 test trong `Phase5AdminRegressionTests`.

Không chạy DROP/reset/xóa hoặc ghi dữ liệu nghiệp vụ vào `Assignment_1` hay `PCGearDB`. Không chạy script seed/migration, commit hoặc push. Những thao tác ghi được kiểm thử bằng repository/service mock; các test tích hợp sử dụng SQL Server local để đọc dữ liệu seed, render trang, xác thực và kiểm tra schema. Cấu hình Hibernate hiện tại là `ddl-auto=none` và được giữ nguyên. Không in nội dung `.env` hoặc mật khẩu.

## Lỗi đã tìm thấy và sửa

Các đường dẫn Java bên dưới nằm trong `E-CommercePlatform/src/main/java/com/group4/ecommerceplatform/`; đường dẫn template nằm trong `E-CommercePlatform/src/main/resources/templates/admin/pages/`.

| Lỗi | Bản sửa và file |
| --- | --- |
| `logoUrl`, `thumbnailUrl`, `galleryUrls` nhận scheme tùy ý, bao gồm `javascript:`/`data:`; URL gallery dài có thể bị bỏ qua âm thầm. | Thêm `services/admin/impl/AdminInput.java`; kiểm tra HTTP(S) có host hoặc đường dẫn nội bộ bắt đầu bằng `/`, chặn URL dạng `//host`, backslash, ký tự điều khiển và URL quá 500 ký tự. Áp dụng trong `BrandServiceImpl.java`, `ProductServiceImpl.java`; gallery được kiểm tra trước khi lưu sản phẩm. |
| Xóa hết dòng thông số/ảnh trên giao diện làm mất toàn bộ tham số, nên service hiểu là không yêu cầu đồng bộ và giữ dữ liệu cũ. | Thêm hidden sentinel trống bên ngoài vùng dòng động trong `product-create.html`, `product-detail.html`. `null` tiếp tục có nghĩa giữ nguyên; danh sách trống hoặc toàn giá trị trống có nghĩa xóa hết. |
| Đồng bộ ảnh tự chèn lại thumbnail ngay cả khi admin gửi gallery rỗng, nên không thể xóa toàn bộ `product_images` khi vẫn giữ ảnh đại diện. | `ProductServiceImpl.syncImages`: gallery trống xóa tất cả hàng ảnh; `thumbnailUrl` vẫn là trường riêng và không bị xóa. Gallery có URL tiếp tục đưa thumbnail lên đầu và loại trùng. Client hiện có fallback trực tiếp bằng `thumbnailUrl`. |
| `@RequestParam List<String>` có thể tách dấu phẩy khi form chỉ có một giá trị, làm sai spec hoặc URL có dấu phẩy. | `controllers/admin/ProductController.java` đọc các danh sách chi tiết từ `MultiValueMap<String,String>` để giữ nguyên từng giá trị form, bao gồm giá trị rỗng và dấu phẩy. |
| Spec keys được loại trùng trước khi cắt còn 100 ký tự, nên hai key dài khác nhau có thể trở thành cùng khóa và vi phạm unique constraint. | `ProductServiceImpl.syncSpecifications`: chuẩn hóa và cắt trước khi loại trùng. |
| Thiếu kiểm tra một số giới hạn cột; SKU/shortSpecs/mô tả có thể gây lỗi SQL, các trường tiền vượt DECIMAL(18,2) hoặc quá hai chữ số lẻ có thể lỗi/bị làm tròn. | `AdminInput.length/money`, áp dụng tại `BrandServiceImpl.java`, `CategoryServiceImpl.java`, `CouponServiceImpl.java`, `ProductServiceImpl.java`; kiểm tra SKU cả sau khi uppercase. Giữ các điều kiện nghiệp vụ giá dương, giá gốc >= giá bán, PERCENT <= 100, giới hạn lượt dùng và ngày hiệu lực. |
| Slug tự sinh từ tên sản phẩm 255 ký tự khi bị trùng được nối timestamp vượt độ dài cột. | `ProductServiceImpl.java` giới hạn phần slug gốc trước khi nối hậu tố. |
| `usedCount` khi gọi service tạo coupon trực tiếp vẫn có thể giữ số do caller truyền. | `CouponServiceImpl.java` luôn khởi tạo `usedCount=0` khi tạo; khi sửa vẫn giữ giá trị đang lưu. Allowlist controller vốn đã chặn trường này. |
| Phân trang mất `size` khi tìm kiếm/chuyển trang; trang lớn khi không có kết quả không trở về 1; truy vấn offset cực lớn được thực hiện trước khi clamp. | `controllers/admin/{Product,Order,User}Controller.java` đọc trang đầu để biết tổng số trang rồi clamp trước khi truy vấn trang yêu cầu, thêm `size` vào model. `{product,order,user}-list.html` giữ `size` trong form GET và URL phân trang, đồng thời giữ `keyword`. |
| POST cập nhật trạng thái đơn hàng không tồn tại bị catch chung rồi redirect thay vì trả 404; lookup COD không phân biệt đơn không tồn tại với đơn MOMO. | `services/admin/impl/OrderServiceImpl.java` tìm đơn qua `getOrderById` trước khi kiểm tra COD; `controllers/admin/OrderController.java` chuyển tiếp `NotFoundException` ra exception handler để trả 404. |
| Không xác định được admin hiện hành vẫn có thể gọi service toggle tài khoản với actor null. | `UserServiceImpl.java` từ chối actor null; tiếp tục chặn tự khóa chính mình. |

## Các hạng mục xác nhận

- **Phân quyền:** `SecurityConfig` bảo vệ `/admin/**` bằng `hasRole("ADMIN")`; các ngoại lệ tài nguyên tĩnh chỉ thuộc `/admin/assets/**`. Test toàn bộ trang mới/nâng cấp bằng ADMIN, khách chưa đăng nhập và USER. Test mọi POST CRUD/toggle của sáu nhóm route với CSRF hợp lệ: khách bị chuyển tới login, USER nhận 403 trước controller.
- **CSRF:** tất cả form POST thuộc phạm vi Giai đoạn 5 có `th:action` dạng biểu thức URL, bao gồm form create/update dùng điều kiện của Brand/Coupon. Test kiểm tra HTML render có `_csrf`; ADMIN thiếu token nhận 403 trên toàn bộ danh sách POST.
- **Mass assignment:** allowlist Brand/Category/Coupon/Product không cho bind `id`, timestamps, collections hoặc trường quan hệ lồng nhau. ID create bị đặt null; ID update lấy từ path. Test MVC thực tế kiểm tra `id`, `usedCount`, `category.name`, `brand.isActive`, `createdAt`. User chỉ có endpoint toggle nhận path ID, không bind entity User; tham số `role`, `password`, `currentAdminId`, `id` do caller gửi không thay đổi actor/đối tượng thao tác.
- **XSS:** template trong phạm vi dùng `th:text`, `th:value`, `th:field` để escape dữ liệu. Test render order-detail với ghi chú `<script>` xác nhận escape. Script thêm spec/gallery tạo DOM/input bằng API và `textContent`; không nội suy dữ liệu sản phẩm vào HTML. URL ảnh được allowlist tại service.
- **Xóa an toàn:** Brand/Category còn sản phẩm bị chặn bằng count, không gọi delete; có test bằng repository mock. Không thực hiện xóa thật trên DB.
- **Đơn hàng:** service từ chối chuyển vận chuyển và đổi thanh toán khi một trong hai trạng thái là CANCELLED; đơn MOMO không đổi được COD. Test render cả COD và MOMO với trạng thái bình thường, hủy thanh toán, hủy vận chuyển; nút xử lý xuất hiện đúng điều kiện. GET detail ID 0/không tồn tại và POST trạng thái ID không tồn tại trả 404.
- **Validation:** các kiểm tra trùng SKU/slug/code hiện có được giữ và kiểm thử hồi quy cho Product/Coupon, Brand trùng tên; đối chiếu giới hạn cột với entity và `database/pcgear_db.sql`. Coupon cho phép `usageLimit=null` để không giới hạn; nếu có giá trị thì phải > 0. `maxDiscountAmount=null` là không đặt trần; giá trị có mặt phải >= 0 và hợp lệ DECIMAL(18,2). `endDate` phải lớn hơn `startDate`, không chấp nhận bằng nhau.
- **Chi tiết sản phẩm:** test phân biệt tham số vắng mặt và gửi rỗng, xóa gallery khi vẫn có thumbnail, loại trùng key sau cắt, loại trùng ảnh/spec, giữ dấu phẩy, chặn URL nguy hiểm trước khi persist.
- **Phân trang:** `page<=0` về 1; `page` lớn được chặn theo số trang; tập rỗng có currentPage=1; size bị giới hạn 1..50. Test có `page=2147483647`, tìm kiếm không có kết quả, bảo toàn keyword/size và URL phân trang.
- **Repository/sidebar/layout:** các phương thức đếm, tìm kiếm, sắp xếp và truy vấn hiện tại hoạt động trong context tích hợp; sidebar trỏ tới các màn hình đúng phạm vi, layout render được trên các trang đã kiểm tra.

## Kết quả kiểm thử thực tế

Lệnh chạy tại `E-CommercePlatform`:

```sh
GEMINI_API_KEY='' MOMO_PARTNER_CODE='' MOMO_ACCESS_KEY='' MOMO_SECRET_KEY='' mvn -o test
```

Lần chạy cuối kết thúc **12:57:58 ICT, 28/12/2026**, thời lượng Maven **10.877 giây**, exit code 0:

| Test class | Số test | Failures / Errors / Skipped |
| --- | ---: | --- |
| Phase2RegressionTests | 13 | 0 / 0 / 0 |
| Phase3RegressionTests | 11 | 0 / 0 / 0 |
| Phase3SecurityTests | 13 | 0 / 0 / 0 |
| Phase4StorefrontTests | 13 | 0 / 0 / 0 |
| ApplicationTests | 5 | 0 / 0 / 0 |
| Phase5AdminTests | 14 | 0 / 0 / 0 |
| Phase5AdminRegressionTests | 12 | 0 / 0 / 0 |
| **Tổng** | **81** | **0 / 0 / 0** |

Chứng cứ máy: `E-CommercePlatform/target/surefire-reports/TEST-*.xml`, các file `.txt` tương ứng và log tạm `/private/tmp/pcgear-phase5-mvn.log`.

Lượt đầu trong sandbox bị chặn TCP tới localhost/Mockito attach và đã dừng; chạy ngoài sandbox theo cơ chế escalation cho phép mới kết nối được SQL Server. Các lượt kiểm tra trung gian phát hiện lỗi escape dấu nháy ở template vừa chỉnh, assertion giả định luôn có nhiều trang và cấu hình ViewResolver của test mới; tất cả đã được sửa trước kết quả cuối. Không dùng kết quả test cũ để thay cho lần chạy thực tế.

Giới hạn xác minh: kiểm thử HTTP qua MockMvc, Spring Security và render Thymeleaf thật; không thực hiện click trình duyệt/JavaScript end-to-end và không thực hiện giao dịch CRUD ghi thật vào DB nghiệp vụ. Quy tắc rollback/flush của thao tác ghi được review qua mã và kiểm tra lời gọi repository mock, chưa xác minh bằng một DB kiểm thử riêng.

## Bàn giao Giai đoạn 6

- Không có migration mới; giữ nguyên database và dữ liệu nghiệp vụ hiện tại.
- Khi tích hợp form khác với `saveProductWithDetails`, tuân thủ: `null` giữ nguyên collection; list rỗng/toàn chuỗi trống xóa toàn bộ; giữ từng giá trị form, không tách theo dấu phẩy. Ảnh đại diện là trường riêng với gallery.
- Khi làm PC Builder, giữ ý nghĩa `specKey`, `specValue`, `specUnit`, `specGroup` và các key filter/compatibility đang có; không thay kiểu dữ liệu tùy tiện.
- Coupon mới luôn có usedCount=0, edit Admin không ghi đè bộ đếm; việc áp dụng coupon/check usage limit trong Checkout thuộc bước sau, cần kiểm tra cạnh tranh cập nhật khi triển khai.
- **Chưa triển khai `/pc-builder`, chưa áp dụng coupon tại Checkout Client, chưa dọn `auth/example.html`; không làm trước Giai đoạn 6–7.**
