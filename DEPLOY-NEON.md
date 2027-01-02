# PCGear trên Render và Neon

Nhánh `deploy/render-neon` dựa trên `main` tại `8e25949855f60605436365e43ec5b28b2ba0b374`. Giữ controller, service, repository, giao diện và các sửa lỗi mới của main. Thay JDBC SQL Server bằng PostgreSQL, đổi khai báo kiểu cột và thêm cấu hình Render. Các script SQL Server, cấu hình CI SQL Server và hướng dẫn SQL Server cũ chỉ dành cho main.

## 1. Đưa nhánh lên GitHub

Trong PowerShell, dùng thư mục có .git đã chuẩn bị trên máy.

~~~powershell
Set-Location "$HOME\Downloads\PCGear-Render"
git status -sb
git remote -v
git push -u origin deploy/render-neon
~~~

Đăng nhập tài khoản có quyền ghi vào thenam0939019630-web/TMDT-10 nếu Git yêu cầu. Trên GitHub, chọn nhánh deploy/render-neon và kiểm tra render.yaml ở gốc. Không cần merge vào main.

Nếu chỉ có ZIP, giải nén vào thư mục trống. Từ một bản clone sạch của repo, chạy `git switch -c deploy/render-neon 8e25949` nếu nhánh chưa tồn tại. Chép nội dung ZIP vào gốc bản clone, giữ nguyên .git. Kiểm tra `git status`, sau đó chạy `git add .`, `git commit -m "Deploy PCGear on Render with Neon"` và lệnh push ở trên. Không đưa .env hoặc khóa API vào Git.

## 2. Khởi tạo Neon

Tạo database PostgreSQL trống. Tại SQL Editor, chọn đúng database và chạy toàn bộ [database/neon.sql](database/neon.sql) một lần. Script tạo 16 bảng và 30 sản phẩm. Không chạy lại trên database đã có bảng. Dữ liệu người dùng, đơn hàng, tin nhắn và tài khoản quản trị từ SQL Server chưa được chuyển. Nếu cần giữ dữ liệu cũ, hãy sao lưu và di chuyển riêng trước khi đổi kết nối.

~~~sql
SELECT count(*) FROM products;
SELECT count(*) FROM product_images;
~~~

Hai kết quả đều phải là 30. Chọn Connect trong Neon, lấy host, tên database, role và mật khẩu của cùng kết nối trực tiếp. Xem [hướng dẫn của Neon](https://neon.com/docs/connect/connect-from-any-app).

## 3. Tạo dịch vụ Render

Trong Dashboard chọn New → Blueprint, kết nối GitHub và chọn repo TMDT-10. Chọn nhánh **deploy/render-neon** cho Blueprint, đường dẫn **render.yaml** từ gốc repo. File này cũng chỉ định nhánh cho dịch vụ Docker. Nhập ba biến khi Render yêu cầu rồi chọn Deploy Blueprint hoặc Apply.

| Biến | Giá trị |
|---|---|
| DB_URL | `jdbc:postgresql://HOST:5432/neondb?sslmode=require` với host và tên database thực |
| DB_USERNAME | Role trong Neon |
| DB_PASSWORD | Mật khẩu của role |

Không dán nguyên chuỗi postgresql://user:password@... vào DB_URL. Nếu đã có Web Service, có thể sửa dịch vụ đó để tránh tạo trùng. Chọn nhánh deploy/render-neon, runtime Docker, để trống Root Directory, đặt Dockerfile Path thành ./E-CommercePlatform/Dockerfile và Docker Build Context Directory thành ./E-CommercePlatform. Nhập ba biến trong Environment, sau đó deploy commit mới nhất. Render cấp PORT tự động.

Xem [Render Blueprint](https://render.com/docs/infrastructure-as-code) và [cấu hình YAML](https://render.com/docs/blueprint-spec).

## 4. Kiểm tra sau deploy

Chờ log Started Application. Truy cập /products, /products/1 và /auth/register. Đăng ký tài khoản của bạn rồi kiểm tra ID và email trong Neon trước khi cấp quyền. Thay cả hai giá trị ví dụ.

~~~sql
SELECT id, email, role FROM users WHERE email = 'ban@example.com';
UPDATE users SET role = 'ADMIN'
WHERE id = 123 AND email = 'ban@example.com'
RETURNING id, email, role;
~~~

Đăng xuất và đăng nhập lại. Thử tìm kiếm, giỏ hàng, đặt COD, quản lý đơn, thống kê, chat và cấu hình PC. Với MoMo sandbox, thêm MOMO_PARTNER_CODE, MOMO_ACCESS_KEY, MOMO_SECRET_KEY, MOMO_RETURN_URL=https://TEN-MIEN/payment/momo/return và MOMO_NOTIFY_URL=https://TEN-MIEN/payment/momo/notify. Thay TEN-MIEN bằng domain thực. Gemini cần GEMINI_API_KEY. Các biến này đặt trong Render Environment.

## 5. Kiểm thử và cập nhật

Từ gốc repo chạy `mvn -f E-CommercePlatform/pom.xml -Ph2 clean package` với JDK 21 và Maven. Trên Windows có thể dùng `.\run-demo.ps1` để mở bản H2 tại http://127.0.0.1:18080. Dữ liệu demo chỉ tồn tại khi ứng dụng đang chạy.

Đã chạy 131 kiểm thử H2 và thực thi script Neon trên PGlite. Chưa kiểm thử trực tiếp Render, Neon, MoMo hoặc Gemini. Xem [nguồn ảnh và lưu ý quyền sử dụng](database/IMAGE_ATTRIBUTION.md).

Để cập nhật về sau, chuyển sang deploy/render-neon, chạy `git fetch origin` và `git merge origin/main`. Xử lý xung đột, giữ cấu hình PostgreSQL và Render, rà soát thay đổi schema, chạy lại kiểm thử rồi `git push`.
