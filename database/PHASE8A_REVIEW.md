# Review Giai đoạn 8 — Nhóm 8A

Ngày thực hiện: 28/12/2026. Reviewer/tester/bug-fixer: Codex, task `task_3c665923c84d`, run `run_d64ca89e2fb7`.

## Kết luận: NEEDS_FIX

Phần phục vụ tài nguyên cục bộ, mapping SQL/DB, logo, banner, điều hướng, CSRF và responsive được kiểm tra thực tế; các lỗi UI tìm thấy đã sửa. Bộ Maven cuối cùng **114 test, 0 failure, 0 error, 0 skipped**, hai lệnh Node thành công. Tuy nhiên **chưa đạt yêu cầu ảnh thực tế tương ứng đúng 30 SKU**: nhiều ảnh thể hiện linh kiện khác model/hãng, 16 ảnh studio thiếu hồ sơ nguồn gốc. Không đánh đồng test xanh với xác nhận tính đúng đắn nội dung ảnh hoặc bản quyền.

## Lỗi đã sửa trực tiếp

| Vấn đề | Sửa | Đường dẫn |
| --- | --- | --- |
| Mở drawer ở mobile rồi chuyển desktop: drawer vẫn mở, `body` còn `overflow:hidden` dù hamburger đã ẩn | Đóng drawer theo breakpoint 768px và phục hồi giá trị overflow trước đó | `E-CommercePlatform/src/main/resources/static/client/js/mobile-nav.js` |
| Drawer đóng chỉ dịch ra ngoài màn hình, các control vẫn có thể nhận Tab; mở drawer không chuyển focus, không giữ Tab trong drawer | `inert` khi đóng, visibility phù hợp, chuyển focus sang nút đóng, giới hạn Tab/Shift+Tab, trả focus khi đóng | `templates/client/fragments/header.html`, `static/client/global.css`, `static/client/js/mobile-nav.js` dưới `E-CommercePlatform/src/main/resources/` |
| Visibility transition làm lệnh focus chạy khi drawer còn hidden | Hiển thị visibility ngay khi mở, trì hoãn visibility khi đóng, chuyển focus sau cập nhật trạng thái | `static/client/global.css`, `static/client/js/mobile-nav.js` |
| Quy tắc hover dropdown áp dụng trên thiết bị cảm ứng có thể giữ dropdown hiển thị khi tap đóng | Chỉ áp dụng hover khi `hover:hover` và `pointer:fine`; trạng thái tap dùng class `open`, cập nhật `aria-expanded`, hỗ trợ Escape và click ngoài | `static/client/global.css`, `static/client/js/mobile-nav.js`, `templates/client/fragments/header.html` |
| CSS `.action-buttons` trang chi tiết áp dụng cả lên header: ở 375px nhóm nút cao 96px trong header 64px, nút giỏ bị đẩy lên y=-16 và tài khoản nằm ngoài header | Giới hạn hai selector vào `.add-to-cart-form .action-buttons`, giữ header xếp ngang | `static/client/product-detail.css` |
| Test ảnh cũ chỉ kiểm tra tồn tại/kích thước file, có thể bỏ lọt file không giải mã được; chưa xác minh CSRF trên cả hai form render | Thêm test ImageIO giải mã 30 JPEG và banner, đối chiếu tập tên file với hai script SQL, render header có đăng nhập để kiểm tra hai form POST và hidden `_csrf` | `E-CommercePlatform/src/test/java/com/group4/ecommerceplatform/Phase8AssetsAndUiTests.java` |
| Attribution thiếu URL nguồn, link giấy phép, chưa phân biệt ảnh đúng SKU với ảnh minh họa và tuyên bố quyền ảnh gốc chưa có bằng chứng | Bổ sung link nguồn/giấy phép, thông tin đổi tên/giảm kích thước và các điểm chưa được xác minh | `database/IMAGE_ATTRIBUTION.md` |

Các đường dẫn tương đối `templates/...` và `static/...` trong bảng đều thuộc `E-CommercePlatform/src/main/resources/`.

## Vấn đề còn lại về ảnh — phải xử lý để PASS 8A

Contact sheet: `database/phase8a-review/contact-sheet.jpg`; thông số giải mã: `database/phase8a-review/assets.json`.

Các ví dụ xác nhận được bằng quan sát ảnh và đối chiếu tên nguồn trong attribution:

| File đang dùng | SKU bán hàng | Vật/model trong ảnh nguồn hoặc vấn đề quan sát |
| --- | --- | --- |
| `cpu-amd-7600.jpg` | Ryzen 5 7600, AM5 | Nguồn ghi Ryzen 7 5700X; ảnh mặt chân PGA AM4 |
| `cpu-amd-7800x3d.jpg` | Ryzen 7 7800X3D | Chữ trên ảnh là Ryzen 7 5800X3D |
| `gpu-msi-4070sv.jpg` | MSI 4070 Super Ventus 2X | Gigabyte 4070 Aero màu trắng |
| `mb-asu-b650ef.jpg` | ASUS B650E-F AM5 | ASUS Z390-F LGA1151 |
| `ssd-sam-980p1t.jpg` | Samsung 980 PRO 1TB | Samsung 990 PRO 4TB |
| `ssd-kin-nv2500.jpg` | Kingston NV2 500GB | Nguồn ghi Kingston NV2 2TB |
| `psu-cor-rm750e.jpg`, `psu-sea-gx850.jpg` | Corsair RM750e, Seasonic GX-850 | PSU chung, chưa xác nhận đúng SKU |
| `case-dc-ch370.jpg` | DeepCool CH370 | Case ATX khác, không phải ảnh CH370 |
| `clr-tr-pa120se.jpg` | Thermalright PA120 SE | Tản CPU chung khác thiết kế, chưa khớp model |
| `clr-nzx-k240.jpg` | NZXT Kraken 240 | Corsair H100i |
| `acc-tg-kryo1g.jpg` | Kryonaut 1g | Mặt dưới tản Intel có keo sẵn, không phải tuýp Kryonaut |
| `acc-cor-ar120.jpg` | Bộ 3 Corsair AR120 RGB | Một quạt be quiet! Silent Wings |

16 ảnh mục A có dạng minh họa studio, chưa có hồ sơ tác giả/công cụ tạo/bản gốc để chứng minh ảnh chụp thật hoặc đúng SKU. Ba ảnh mainboard mục A có hình thức gần như giống nhau dù SKU gồm cả Intel và AMD; riêng AM5 không thể được xác nhận chỉ bằng tên file. Cần người thực hiện ảnh cung cấp provenance và thay các ảnh sai bằng ảnh đúng linh kiện có quyền sử dụng; reviewer không tự tạo bằng chứng nguồn gốc hoặc gọi ảnh minh họa là ảnh chụp đúng SKU.

Đã đối chiếu trực tiếp nguồn Commons cho [banner Benlisquare](https://commons.wikimedia.org/wiki/File:Ricer_gaming_PC_with_CPU_watercooler.jpg), [Thermal Paste 9648 của Ashley Pomeroy](https://commons.wikimedia.org/wiki/File:Thermal_Paste_9648.jpg) và [CPU-cooler-08 hg của Hannes Grobe](https://commons.wikimedia.org/wiki/File:CPU-cooler-08_hg.jpg): giấy phép ghi trong attribution phù hợp các trang này. Các mục Commons còn lại đã thêm link truy vết nhưng chưa được xác minh đầy đủ từng giấy phép/bản sửa đổi. Không có thay ảnh hoặc ghi DB trong lượt review.

## Tài nguyên, SQL và DB chỉ đọc

- **30/30** file `static/images/products/*.jpg` được Pillow giải mã đầy đủ; ImageIO trong test cũng giải mã được 30 ảnh và hero. Không file rỗng/hỏng được phát hiện. Tập tin đúng định dạng JPEG; ảnh nhỏ nhất theo chiều rộng vẫn >=300px, chiều cao >=200px.
- Logo là SVG XML hợp lệ qua đọc cấu trúc, không có script/tài nguyên ngoài; các tham chiếu gradient là nội bộ. Logo, hero, ảnh mẫu và script mobile được MockMvc xác nhận HTTP 200 công khai.
- `pcgear_db.sql` và `phase8_update_product_images.sql` có đúng tập 30 tên file, không thiếu/thừa; tên file theo SKU viết thường. Migration chỉ UPDATE placeholder/NULL/rỗng cho 30 SKU, không đè URL tùy chỉnh khác; chạy lại trên các URL đã chuyển sẽ không cập nhật lại. Không thực thi hai script trong lượt này.
- Truy vấn `LIKE '%placehold.co%'`: **products.thumbnail_url=0; product_images.image_url=0**. Tất cả 30 SKU hiện có thumbnail cục bộ tương ứng.
- `db-before.txt` và `db-after.txt` giống nhau hoàn toàn; gồm COUNT_BIG trên tất cả bảng nghiệp vụ của cả hai DB, số placeholder và mapping thumbnail. Đây là so sánh số dòng/URL quan sát, không phải checksum chứng minh mọi giá trị DB không đổi.

| Bảng | PCGearDB | Assignment_1 |
| --- | ---: | ---: |
| brands | 18 | — |
| cart_products | 0 | 0 |
| carts | 0 | 0 |
| categories | 10 | 8 |
| coupons | 3 | — |
| messages | 2 | — |
| order_details | 13 | 422 |
| orders | 5 | 200 |
| pc_build_items | 8 | — |
| pc_builds | 1 | — |
| product_images | 30 | — |
| product_specifications | 124 | — |
| products | 30 | 12 |
| reviews | 3 | 3 |
| transaction_histories | 4 | 166 |
| users | 4 | 3 |

Không DROP, DELETE, reset, seed/migration hoặc ghi nghiệp vụ vào hai database. Hibernate giữ `ddl-auto=none`; review các nhánh ghi trong test sử dụng mock hoặc H2 riêng. `setReadOnly(true)` chỉ là khai báo JDBC, không được coi là cơ chế cưỡng chế quyền SQL. Không commit/push; workspace không phải Git repository.

## Kiểm thử thực tế

Chạy tại `E-CommercePlatform`:

```sh
GEMINI_API_KEY='' MOMO_PARTNER_CODE='' MOMO_ACCESS_KEY='' MOMO_SECRET_KEY='' mvn -o test
node --check src/main/resources/static/client/js/mobile-nav.js
node src/test/js/phase6-ui.test.cjs
```

Kết quả cuối: Maven **BUILD SUCCESS, 114 test**, Node syntax exit 0, phase6-ui **PASS**. Log: `database/phase8a-review/mvn-test.log`, `node-check.log` (rỗng là exit 0), `node-test.log`. Test 8A tăng từ 2 lên 4; không gọi API Gemini/MoMo thật. Test mới về form ban đầu thiếu Authentication nên bị controller đồng bộ session về guest; fixture đã sửa dùng CustomUserDetails từ tài khoản seed, lần chạy cuối thành công.

Orca browser chạy ứng dụng Spring Boot local thật:

- Home, `/products`, `/products/30` tại **375×812**: `document.documentElement.scrollWidth=375`, không tìm thấy phần tử hiển thị vượt mép ngang. Ảnh chụp `home-mobile.png`, `detail-mobile.png`; trạng thái đo trong `home-mobile.json`, `mobile-initial.json`, `detail-mobile.json`.
- Đã đọc/review `global.css`, `home.css`, `products.css`, `product-detail.css`; browser CSSOM tải và phân tích các stylesheet, không phát hiện lỗi cú pháp trong phạm vi review. Đây không phải chứng nhận mọi declaration bằng linter CSS độc lập.
- Sau sửa xung đột CSS ở trang chi tiết: header action có `flex-direction:row`, cao **40px**, y=**12px** trong header 64px; ảnh chụp chi tiết đã cập nhật sau sửa.
- Hamburger mở drawer, bỏ inert, khóa cuộn; focus sau sửa là `mobileMenuClose`. Nút đóng/Escape/overlay đóng drawer, trả focus về hamburger và phục hồi cuộn; Tab/Shift+Tab vòng trong drawer. Các file `drawer-*-state.json` và `drawer-overlay.json` lưu bằng chứng.
- Chuyển từ mobile đang mở drawer sang **1440px**: drawer đóng, inert bật, bỏ khóa cuộn. Desktop header kiểm tra thêm tại 1024px; không có tràn ngang quan sát.
- User dropdown tap mở/đóng, aria-expanded tương ứng; CSS hover chỉ cho chuột hỗ trợ hover. Đã kiểm tra Escape và click ngoài bằng browser thực; sau Escape và hết transition, class open=false, aria-expanded=false, visibility=hidden. Bằng chứng `user-*-state.json`.
- GET toàn bộ 9 URL phân biệt từ header/drawer/footer guest đều 200 sau redirect hợp lệ: `/`, `/products`, `/pc-builder`, `/products?sort=featured`, `/orders`, `/cart`, `/auth/login`, `/auth/register`, `/products?sort=price_asc`. Cart/orders chuyển đăng nhập cho guest, không phải link gãy. Các route tài khoản `/pc-builder/my-builds`, `/orders` và `/admin/dashboard` có test MockMvc với đúng vai trò trong suite hiện hữu.
- Desktop và mobile logout đều `th:action="@{/auth/logout}"`, method POST; test render xác nhận cả hai có hidden CSRF. Không thực hiện logout thật/luồng ghi nghiệp vụ từ browser. `mobile-nav.js` không dùng innerHTML, eval hay nội suy dữ liệu người dùng; tên tài khoản trong template dùng `th:text`.

## Bàn giao Nhóm 8B

Giữ các sửa UI và test trên; cần hoàn tất ảnh đúng SKU cùng hồ sơ nguồn/giấy phép rồi review lại phần ảnh để chốt PASS 8A. Không coi 8A đã hoàn thành toàn bộ khi test xanh. Chưa tạo `/account/profile`, `/about`, `/contact`, `/policies/*`; không triển khai 8B hoặc 8C. Nhóm 8B có thể dùng cấu trúc header/footer hiện tại nhưng chỉ thêm route/link khi nhiệm vụ 8B được giao và route đã tồn tại.
