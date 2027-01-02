> **Tài liệu lịch sử từ nhánh GitHub trước merge. Không phải kết quả V1.6. Xem TEST_REPORT.md.**

# Kiểm thử PCGear Support

Ngày 02/01/2027 trên macOS, Java 21, Maven 3.9, Chrome qua Playwright, H2 và SQL Server trong Docker. Nhánh cơ sở fix/audit-stability tại 9b36794.

| Phạm vi đã chạy | Kết quả |
|---|---|
| H2 trước thay đổi | 131 đạt |
| H2 sau thay đổi, mvn -Ph2 package | 137 đạt, không lỗi hoặc bỏ qua trong profile |
| SQL Server QA, mvn package | 140 đạt, không lỗi, không bỏ qua. Bao gồm ba bài riêng SQL Server. Chạy trước lần chỉnh menu thu gọn cuối |
| Migration từ bản SQL cũ, chạy hai lần | Ghép 2/2 tin mẫu. Đối chiếu bằng EXCEPT không mất tài khoản, hash mật khẩu, nội dung, metadata tin hoặc số tồn mẫu |
| Tạo mới bằng pcgear_db.sql rồi chạy migration lại | Thành công, 2/2 tin mẫu có liên kết |
| Node phase6-ui.test.cjs và node --check | Đạt với coupon, PC Builder và các script chat, nhân viên |
| Chrome, Playwright | 14 bài đạt gồm 13 hành trình hiện có và một hành trình hỗ trợ. Kiểm tra độ rộng portal 375, 768 và 1440 px |
| Bản xem thử QA | Trang đăng nhập và sản phẩm trả HTTP 200 |

Số bài H2 và SQL Server có phần chung, không cộng hai số. Kiểm thử chỉ dùng dữ liệu mẫu. PCGearDB đã được đọc metadata, không chạy migration trên đó. Ba catalog thử nghiệm cục bộ có hậu tố 27010215, 27010216 và 27010217 sau tiền tố PCGearStaffQA. Chúng được giữ lại, không xóa database. Các file log trong target và ảnh trong e2e/test-results không được commit.

## Phạm vi và lỗi đã sửa

- SupportTests dùng MockMvc, Spring Security và CSDL. Kiểm tra tạo STAFF dù giả mạo role, chuyển hướng, chặn trang và API sai quyền, CSRF, email trùng, bảo vệ mật khẩu, nội dung hàng chờ, người gửi thực, nhận đồng thời, phân công lại, khóa tới khi mở khóa, lịch sử và mở lại. Hai luồng tranh cùng một hội thoại, chỉ một thành công.
- Phase3RegressionTests kiểm tra STOMP không cho nhân viên đọc kênh Admin, đăng ký wildcard, gửi trực tiếp hoặc dùng phiên cũ. Phase3SecurityTests xác minh Principal của khách. E2E dùng các phiên độc lập, kiểm tra giao việc, gửi tin hai chiều, tên người trả lời, chèn sản phẩm, thống kê và đóng socket khi khóa.
- Khắc phục danh sách tài khoản cũ gắn nhãn USER cho nhân viên, tách thao tác khóa để không bỏ qua thu hồi phiên. Đổi mật khẩu cá nhân hủy phiên, loại quyền của phiên cũ sau mở khóa.
- Chuyển sang WebSocket trực tiếp trên endpoint SockJS, chỉ tải SockJS dự phòng khi cần. Cảnh báo unload từ thư viện không còn ở lượt Chrome trực tiếp. HTTP 403 khi khách thử /admin/dashboard là kết quả mong đợi. Sửa bộ chọn Playwright khớp cả nút và tiêu đề tài khoản khi kiểm tra menu di động.
- Hồi quy trình duyệt gồm đăng ký và đăng nhập, danh sách sản phẩm, quản lý ngành hàng, dashboard, Excel, trạng thái đơn, COD, coupon, hủy đơn, đánh giá, PC Builder, chat khách với Admin và nhân viên.

## Chạy lại trên database thử nghiệm

Tạo một bản SQL thử nghiệm trống, ví dụ PCGearStaffQA12345. Trong bản sao cục bộ của script khởi tạo, đổi mọi tên PCGearDB sang tên QA kể cả CREATE và USE. Đối chiếu tên thật trước khi chạy. Không dùng database kinh doanh. Cần dữ liệu seed mới mỗi lần chạy toàn bộ E2E vì các hành trình tạo và cập nhật dữ liệu. Dùng thông tin SQL riêng trong .env và bỏ trống tích hợp ngoài.

```bash
cd E-CommercePlatform
mvn -Ph2 test
node src/test/js/phase6-ui.test.cjs
export PCGEAR_TEST_CATALOG=PCGearStaffQA12345
export DB_URL='jdbc:sqlserver://localhost:1433;databaseName=PCGearStaffQA12345;encrypt=true;trustServerCertificate=true;'
export SERVER_PORT=18087
mvn package
cd ../e2e
npm ci --ignore-scripts
PCGEAR_BROWSER=chrome npm test
```

Kiểm thử tranh chấp có commit chỉ chạy trên H2 bộ nhớ hoặc catalog khớp PCGearStaffQA và chữ số. Khi dùng Chromium của Playwright, chạy `npx playwright install chromium` và `npm test` thay cho Chrome cài sẵn.

## Giới hạn

Chưa chạy Azure SQL Edge riêng, kịch bản ngắt mạng kéo dài hay ép fallback SockJS sau lần đổi transport, tải nhiều máy chủ, MoMo và Gemini với khóa thật. Thu hồi socket và broker hiện phục vụ một tiến trình. Không có phân trang lịch sử tin, danh sách hội thoại và danh sách tra cứu. Cần đo hiệu năng trước khi dùng kho dữ liệu lớn. Hai tin mẫu không đại diện cho mọi dạng dữ liệu cũ. Cần kiểm tra tin chưa liên kết khi nâng cấp thực tế. Không kết luận đã kiểm thử mọi tình huống bảo mật hoặc mọi trình duyệt.
