# Review Giai đoạn 8 — Nhóm 8B

Ngày thực hiện: 28/12/2026. Reviewer/tester/bug-fixer: Codex, task `task_1cd5d80e60a8`, dispatch `ctx_87e27e180e89`, run `run_d64ca89e2fb7`.

## Kết luận: PASS

Đã review và sửa trực tiếp phạm vi hồ sơ, đổi mật khẩu, địa chỉ giao hàng, năm trang thông tin/chính sách, điều hướng và bốn ảnh thay thế. Bộ kiểm thử cuối: **123 test, 0 failure, 0 error, 0 skipped**, gồm **9 test Nhóm 8B**; cả hai lệnh Node đạt. Sáu trang được kiểm tra bằng Orca browser thật tại **375 × 812**, không tràn ngang. Không thực hiện Nhóm 8C.

## Các lỗi và điểm thiếu đã sửa

Các đường dẫn `src/...` bên dưới thuộc `E-CommercePlatform/`.

| Vấn đề | Sửa trực tiếp | File |
| --- | --- | --- |
| Refresh principal dựa vào sửa SecurityContext đang có, chưa gọi repository lưu context theo cơ chế explicit-save của Spring Security 7 | Khai báo repository dùng chung cho filter chain và controller, tạo context mới rồi gọi `saveContext(request, response)`; kiểm thử request tiếp theo chỉ dùng session | `src/main/java/com/group4/ecommerceplatform/config/SecurityConfig.java`, `controllers/client/AccountController.java` cùng package gốc |
| Refresh đưa entity chứa hash vào session và tạo lại principal có hash; model hồ sơ cũng giữ entity đầy đủ | Tạo bản sao dữ liệu hồ sơ không có password/hash cho model và session; principal refresh từ bản sao, credentials null, giữ nguyên authorities của Authentication hiện tại; không xóa hash trên entity JPA | `src/main/java/com/group4/ecommerceplatform/controllers/client/AccountController.java` |
| Form mật khẩu chưa chủ động xóa chuỗi bí mật sau xử lý | Xóa ba trường DTO trong `finally`; flash chỉ chứa thông báo, không chứa `passwordForm` | `src/main/java/com/group4/ecommerceplatform/controllers/client/AccountController.java` |
| Chưa chặn mật khẩu hiện tại vượt 72 UTF-8 bytes trước BCrypt; kiểm tra mật khẩu trùng chỉ so chuỗi đầu vào | Kiểm tra giới hạn mật khẩu hiện tại, xác minh BCrypt mật khẩu hiện tại rồi đối chiếu mật khẩu mới với hash hiện có; giữ min 6 và max 72 UTF-8 bytes cho mật khẩu mới | `src/main/java/com/group4/ecommerceplatform/services/client/impl/AccountServiceImpl.java` |
| Regex số điện thoại chấp nhận chuỗi toàn dấu câu như `++++++++` | Yêu cầu ít nhất 8 chữ số bên cạnh giới hạn 8–20 ký tự và tập ký tự hợp lệ | `src/main/java/com/group4/ecommerceplatform/services/client/impl/AccountServiceImpl.java`, `controllers/client/ClientInfoController.java` cùng package gốc |
| POST liên hệ chỉ validation/flash nhưng thông báo nói đã gửi và sẽ được tiếp nhận | Ghi rõ biểu mẫu minh họa, chưa lưu hoặc gửi email; hướng người dùng tới Tin nhắn hỗ trợ có đăng nhập; nút chuyển thành kiểm tra thông tin | `src/main/java/com/group4/ecommerceplatform/controllers/client/ClientInfoController.java`, `src/main/resources/templates/client/contact.html` |
| Thông tin showroom, quan hệ đối tác và chính sách dễ bị hiểu là cam kết kinh doanh thật; MoMo chưa cấu hình vẫn được mô tả như phương thức luôn khả dụng | Gắn nhãn nội dung demo trên Giới thiệu và ba trang chính sách, đổi “đối tác” thành thương hiệu trong danh mục, nêu điều kiện cấu hình MoMo sandbox | `src/main/resources/templates/client/about.html`, `policy-warranty.html`, `policy-return.html`, `policy-shipping.html` |
| Breadcrumb dùng kiểu link mặc định; icon điện thoại bị co rất nhỏ khi nội dung xuống dòng; chuỗi dài có thể ép rộng grid/flex | Thêm kiểu breadcrumb, chống co icon, `min-width:0` và ngắt chuỗi dài; bỏ thuật ngữ BCrypt khỏi mô tả sử dụng hồ sơ | `src/main/resources/static/client/info-pages.css`, `src/main/resources/templates/client/profile.html` |
| Test ban đầu chưa kiểm tra POST thành công, binding độc hại, lưu context qua request tiếp theo, hash trong session hay biên 72 UTF-8 bytes | Thêm bốn test regression có kiểm tra cả USER/ADMIN, mock repository cho mọi thay đổi tài khoản | `src/test/java/com/group4/ecommerceplatform/Phase8AccountAndInfoTests.java` |

## Kết quả bảo mật và chức năng

- `/account/**` yêu cầu đăng nhập, không giới hạn riêng USER; guest GET hồ sơ và POST hai endpoint với CSRF hợp lệ đều về `/auth/login`. POST thiếu CSRF bị 403. USER và ADMIN cập nhật đúng ID lấy từ principal.
- DTO hồ sơ chỉ có `fullName`, `phone`, `address`; allowlist binder tương ứng. DTO mật khẩu/binder chỉ có `currentPassword`, `newPassword`, `confirmPassword`. Gửi thêm `id`, `role`, `isActive`, `email`, `password` không đổi các trường bảo vệ; test xác nhận không lookup ID bị chèn.
- BCrypt: từ chối mật khẩu hiện tại sai, mật khẩu mới ngắn, không khớp xác nhận, trùng mật khẩu cũ, hoặc quá 72 UTF-8 bytes; từ chối currentPassword quá giới hạn. Mật khẩu gồm 24 ký tự `ệ` = 72 bytes được chấp nhận và tạo hash khớp.
- Sau cập nhật, SecurityContext được lưu vào HTTP session; request tiếp theo không gắn lại test principal vẫn render đúng hồ sơ. Quyền USER/ADMIN được giữ, credentials/principal password và session user password đều null. Hash entity vẫn nguyên khi chỉ sửa hồ sơ; hash mới chỉ tạo khi đổi mật khẩu hợp lệ.
- Flash đổi mật khẩu không mang DTO hoặc bí mật. Template không xuất hash hoặc giá trị mật khẩu mới; dữ liệu người dùng và phản hồi liên hệ dùng `th:text`/`th:field` được escape. Payload `<script>`/`<img onerror>` trong tên/chủ đề được kiểm tra phản chiếu an toàn.
- Liên hệ kiểm tra tên 2–120, email tối đa 150 và định dạng, điện thoại tùy chọn 8–20 ký tự có ít nhất 8 chữ số, tiêu đề 3–150, nội dung 10–1000. Test gửi quá dài từng trường, điện thoại chỉ dấu câu và email sai đều bị từ chối. Form giữ CSRF, không hứa email tự động hoặc lưu yêu cầu.
- Năm route `/about`, `/contact`, `/policies/warranty`, `/policies/return`, `/policies/shipping` được MockMvc kiểm tra HTTP 200 khi guest. Link header/footer/policy tabs đúng mapping; các link hồ sơ/đơn hàng được bảo vệ bằng đăng nhập.
- Checkout lấy địa chỉ và số điện thoại hiện tại theo userId đã xác thực và pre-fill qua `th:text`/`th:value`. Test render checkout có hàng bằng CartService mock, xác nhận địa chỉ, điện thoại và link sửa hồ sơ. Không tạo giỏ/đơn thật.

## Browser thật và responsive

Orca browser truy cập ứng dụng đang chạy tại `http://localhost:8080`, dùng viewport mobile 375 × 812. Đã đăng nhập tài khoản demo hiện có để **xem** hồ sơ; không submit cập nhật hồ sơ/mật khẩu, liên hệ, giỏ hàng hoặc đơn hàng từ browser.

| Trang | innerWidth | document scrollWidth | Kết quả |
| --- | ---: | ---: | --- |
| Hồ sơ đã đăng nhập | 375 | 375 | Hai form POST đều có hidden CSRF, không phần tử main vượt chiều rộng |
| Giới thiệu | 375 | 375 | Không tràn ngang |
| Liên hệ | 375 | 375 | Form POST có hidden CSRF, không tràn ngang |
| Bảo hành | 375 | 375 | Bảng nằm trong vùng cuộn riêng; không tràn trang |
| Đổi trả | 375 | 375 | Không tràn ngang |
| Vận chuyển | 375 | 375 | Không tràn ngang |

Bằng chứng: `phase8b-review/mobile-layout.json`, `profile-mobile.json`, sáu ảnh `*-375.png` và kết quả điều hướng `*-navigation.json`. Đã quan sát ảnh chụp hồ sơ, liên hệ và bảo hành; kiểm tra DOM của cả sáu trang. Đây là kiểm tra tại viewport yêu cầu, không khẳng định đã kiểm tra mọi thiết bị/breakpoint.

## Chốt bốn ảnh và attribution

Đã đọc `IMAGE_ATTRIBUTION.md`, giải mã đầy đủ bằng Pillow và quan sát trực tiếp cả bốn JPEG cục bộ. Không tải hay thay thêm ảnh trong lượt review.

| File | Kích thước | Nội dung quan sát và đối chiếu attribution |
| --- | --- | --- |
| `acc-tg-kryo1g.jpg` | 850 × 504 | Tuýp keo Thermal Grizzly; nguồn ghi Thermal Grizzly Kryonaut |
| `cpu-amd-7600.jpg` | 850 × 850 | AMD Ryzen 9 9950X, hình dạng AM5; attribution ghi rõ minh họa cùng nền tảng cho Ryzen 5 7600 |
| `gpu-msi-4070sv.jpg` | 850 × 378 | VGA MSI Ventus đen ba quạt; attribution ghi RTX 3070 Ventus 3X làm ảnh minh họa cùng dòng cho 4070 Super |
| `acc-cor-ar120.jpg` | 850 × 819 | Quạt case Corsair; attribution ghi SP120 RGB Elite làm ảnh minh họa cho AR120 |

Không còn blocker về ảnh trong phạm vi quyết định người dùng đã duyệt: **16 ảnh studio AI có khai báo công cụ/model/ngày tạo và 14 ảnh CC có nguồn/tác giả/giấy phép**, cho phép ảnh minh họa đúng loại/dòng thay vì yêu cầu đúng mọi SKU. Không gọi các ảnh thay thế là ảnh chụp đúng SKU đang bán. Việc này chốt lại blocker ảnh của báo cáo 8A theo quyết định mới; báo cáo 8A được giữ như hồ sơ lịch sử. Không chỉnh attribution vì nội dung hiện tại đã mô tả minh bạch các khác biệt; lượt này không tái xác minh độc lập giấy phép từng URL Commons.

## Kiểm thử đã thực chạy

Tại `E-CommercePlatform`:

```sh
GEMINI_API_KEY='' MOMO_PARTNER_CODE='' MOMO_ACCESS_KEY='' MOMO_SECRET_KEY='' mvn -o test
node --check src/main/resources/static/client/js/mobile-nav.js
node src/test/js/phase6-ui.test.cjs
```

- Maven: **BUILD SUCCESS — 123 tests, 0 failures, 0 errors, 0 skipped**. Nhóm `Phase8AccountAndInfoTests`: **9/9**. Log cuối: `phase8b-review/mvn-test.log`.
- Node syntax: exit 0, `phase8b-review/node-check.log` rỗng đúng hành vi thành công. Node UI: exit 0, `PASS: checkout coupon input, submit, CSRF, remove, and stale response checks`, log `phase8b-review/node-test.log`.
- Lượt Maven đầu trong sandbox bị chặn TCP localhost:1433 (`Operation not permitted`), đã dừng và lưu riêng `mvn-test-sandbox-blocked.log`; chạy lại qua quyền kết nối localhost được chấp thuận, rồi chạy lại lần cuối sau sửa giao diện. Không tính lượt bị chặn là kết quả đạt.
- Không gọi Gemini/MoMo thật. Log Maven có ERROR của tình huống MoMo âm được test chủ động; tổng Surefire không có failure/error.

## Ràng buộc dữ liệu và bàn giao 8C

Không DROP, DELETE, reset, seed, migration, commit hoặc push. Các test thay đổi tài khoản dùng User detached và UserRepository mock; các test tích hợp DB đọc dữ liệu hiện có, test H2 trước đó dùng DB riêng. Không thực hiện POST ghi nghiệp vụ từ browser. Log suite vẫn quan sát PCGearDB có 4 users, 30 products, 5 orders, 13 order_details, carts/cart_products đều 0; cả PCGearDB và Assignment_1 ONLINE. Đây là số đếm quan sát, không phải checksum mọi dữ liệu hay bằng chứng so sánh trước/sau toàn DB.

Bàn giao Nhóm 8C: phần 8B đạt và không còn blocker ảnh theo quyết định đã duyệt. Luồng E2E tạo/hủy đơn demo trên browser thật **chưa thực hiện**; coordinator cần áp dụng phạm vi DB và quyền ghi được duyệt riêng cho 8C. Biểu mẫu liên hệ hiện chủ ý chỉ minh họa validation, chưa có lưu yêu cầu/SMTP; MoMo cần cấu hình sandbox, AI cần API key nếu muốn kiểm tra tích hợp thực tế. Không còn việc sửa bắt buộc nào của 8B đang chờ.
