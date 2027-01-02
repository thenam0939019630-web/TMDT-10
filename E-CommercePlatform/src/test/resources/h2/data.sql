-- H2 test data derived from database/pcgear_db.sql. Load once in a fresh in-memory database.

    INSERT INTO users (full_name, email, password, phone, address, role, is_active)
    VALUES ('Quản Trị Viên PCGear', 'admin@pcgear.vn', '$2a$10$ua4JxHPCwa67FtIE56SNTOQ579fjOjWj10jdHjL2q2bJ1hJEpQ852', '0901000001', '165 Võ Văn Ngân, TP. Thủ Đức, TP.HCM', 'ADMIN', 1);

    INSERT INTO users (full_name, email, password, phone, address, role, is_active)
    VALUES ('Nguyễn Minh Khoa', 'khach1@pcgear.vn', '$2a$10$UwemcgbK5LbA6HD79ei3lOS96tr0nXSuQiQwRPPe8I9.6ViVUY.vG', '0902111222', '45 Lê Lợi, Quận 1, TP.HCM', 'USER', 1);

    INSERT INTO users (full_name, email, password, phone, address, role, is_active)
    VALUES ('Trần Thảo Vy', 'khach2@pcgear.vn', '$2a$10$crL.X57BIy7ZriNCxxvzGOzK6ehAuOfUnirhg37PhkAvgAzHYOahe', '0903333444', '120 Nguyễn Trãi, Quận 5, TP.HCM', 'USER', 1);

    INSERT INTO users (full_name, email, password, phone, address, role, is_active)
    VALUES ('Lê Hoàng Nam', 'khach3@pcgear.vn', '$2a$10$A9HRh1j2bqx.jLsWGndbtOvriG/vqqiOaCNIBGDae.tOL3Je4fuaO', '0904555666', '88 Hoàng Diệu 2, TP. Thủ Đức, TP.HCM', 'USER', 1);

INSERT INTO categories (code, name, slug, description, icon, display_order) VALUES
    ('CPU',       'Vi xử lý (CPU)',        'cpu',       'Bộ vi xử lý Intel Core và AMD Ryzen chính hãng',               'memory',         1),
    ('GPU',       'Card đồ họa (GPU/VGA)', 'gpu',       'Card màn hình NVIDIA GeForce RTX và AMD Radeon RX',            'videogame_asset',2),
    ('MAINBOARD', 'Bo mạch chủ (Mainboard)','mainboard', 'Bo mạch chủ socket LGA1700, AM5 hỗ trợ DDR4/DDR5',            'developer_board',3),
    ('RAM',       'Bộ nhớ trong (RAM)',    'ram',       'RAM DDR4, DDR5 hiệu năng cao cho gaming và đồ họa',            'sd_storage',     4),
    ('SSD',       'Ổ cứng SSD',            'ssd',       'Ổ cứng thể rắn NVMe PCIe Gen4 tốc độ đọc ghi cao',             'hard_drive',     5),
    ('HDD',       'Ổ cứng HDD',            'hdd',       'Ổ cứng cơ dung lượng lớn lưu trữ dữ liệu và game',             'storage',        6),
    ('PSU',       'Nguồn máy tính (PSU)',  'psu',       'Bộ nguồn chuẩn 80 Plus Bronze/Gold, ATX 3.0 ổn định',          'bolt',           7),
    ('CASE',      'Vỏ máy tính (Case)',    'case',      'Vỏ case thoáng khí chuẩn ATX, Micro-ATX, kính cường lực',      'dns',            8),
    ('COOLER',    'Tản nhiệt (Cooler)',    'cooler',    'Tản nhiệt khí và tản nhiệt nước AIO cho CPU hiệu năng cao',    'mode_fan',       9),
    ('ACCESSORY', 'Phụ kiện PC',           'phu-kien',  'Keo tản nhiệt, quạt case RGB, dây nối dài và phụ kiện lắp máy','extension',     10);

INSERT INTO brands (name, slug, description) VALUES
    ('Intel',           'intel',           'Tập đoàn công nghệ vi xử lý hàng đầu thế giới'),
    ('AMD',             'amd',             'Nhà sản xuất CPU Ryzen và GPU Radeon hiệu năng cao'),
    ('ASUS',            'asus',            'Thương hiệu bo mạch chủ và card đồ họa ROG / TUF Gaming'),
    ('MSI',             'msi',             'Thương hiệu phần cứng gaming cao cấp'),
    ('Gigabyte',        'gigabyte',        'Thương hiệu Mainboard và VGA AORUS / Gaming OC'),
    ('Sapphire',        'sapphire',        'Đối tác hàng đầu chuyên sản xuất card đồ họa AMD Radeon'),
    ('Kingston',        'kingston',        'Thương hiệu RAM Fury và SSD NVMe phổ biến'),
    ('Corsair',         'corsair',         'Thương hiệu RAM, PSU, Case và phụ kiện gaming cao cấp'),
    ('G.Skill',         'gskill',          'Chuyên gia bộ nhớ RAM hiệu năng cao Trident Z'),
    ('Samsung',         'samsung',         'Nhà sản xuất ổ cứng SSD NVMe hàng đầu'),
    ('Western Digital', 'western-digital', 'Thương hiệu ổ cứng WD Black SSD và WD Blue HDD'),
    ('Seagate',         'seagate',         'Thương hiệu ổ cứng lưu trữ Barracuda uy tín'),
    ('Cooler Master',   'cooler-master',   'Thương hiệu nguồn máy tính, tản nhiệt và vỏ case'),
    ('Seasonic',        'seasonic',        'Thương hiệu nguồn máy tính cao cấp đạt chuẩn Nhật Bản'),
    ('NZXT',            'nzxt',            'Thương hiệu vỏ case và tản nhiệt nước AIO thiết kế tối giản'),
    ('DeepCool',        'deepcool',        'Thương hiệu tản nhiệt khí, tản nước và case tối ưu giá'),
    ('Thermalright',    'thermalright',    'Thương hiệu tản nhiệt khí hiệu năng/giá thành vượt trội'),
    ('Thermal Grizzly', 'thermal-grizzly', 'Chuyên gia keo tản nhiệt hiệu năng cao đến từ Đức');

INSERT INTO products (sku, name, slug, category_id, brand_id, original_price, price, stock_quantity, warranty_months, thumbnail_url, short_specs, description, is_featured) VALUES
    -- === 4 CPU ===
    ('CPU-INT-13400F', 'Intel Core i5-13400F (Up to 4.6GHz, 10 Nhân 16 Luồng)', 'intel-core-i5-13400f', (SELECT id FROM categories WHERE code = 'CPU'), (SELECT id FROM brands WHERE slug = 'intel'), 5690000, 4890000, 25, 36,
     '/images/products/cpu-int-13400f.jpg',
     'LGA1700 | 10C/16T | Boost 4.6 GHz | TDP 65W',
     'CPU Intel Core i5-13400F thế hệ 13 với kiến trúc Hybrid (6 P-Core + 4 E-Core), hiệu năng/giá xuất sắc cho PC gaming tầm trung và làm việc đa nhiệm.', 1),

    ('CPU-INT-14700K', 'Intel Core i7-14700K (Up to 5.6GHz, 20 Nhân 28 Luồng)', 'intel-core-i7-14700k', (SELECT id FROM categories WHERE code = 'CPU'), (SELECT id FROM brands WHERE slug = 'intel'), 11490000, 10490000, 15, 36,
     '/images/products/cpu-int-14700k.jpg',
     'LGA1700 | 20C/28T | Boost 5.6 GHz | TDP 125W',
     'CPU Intel Core i7-14700K mở khóa ép xung, 20 nhân 28 luồng mạnh mẽ cho dựng phim 4K, render 3D và gaming FPS cao.', 1),

    ('CPU-AMD-7600', 'AMD Ryzen 5 7600 (Up to 5.1GHz, 6 Nhân 12 Luồng, AM5)', 'amd-ryzen-5-7600', (SELECT id FROM categories WHERE code = 'CPU'), (SELECT id FROM brands WHERE slug = 'amd'), 5790000, 5190000, 22, 36,
     '/images/products/cpu-amd-7600.jpg',
     'AM5 | 6C/12T | Boost 5.1 GHz | TDP 65W',
     'Vi xử lý AMD Ryzen 5 7600 kiến trúc Zen 4 tiết kiệm điện, nền tảng AM5 dễ nâng cấp lâu dài, hỗ trợ RAM DDR5 và PCIe 5.0.', 0),

    ('CPU-AMD-7800X3D', 'AMD Ryzen 7 7800X3D (Up to 5.0GHz, 96MB L3 Cache, AM5)', 'amd-ryzen-7-7800x3d', (SELECT id FROM categories WHERE code = 'CPU'), (SELECT id FROM brands WHERE slug = 'amd'), 11990000, 10990000, 12, 36,
     '/images/products/cpu-amd-7800x3d.jpg',
     'AM5 | 8C/16T | 96MB 3D V-Cache | TDP 120W',
     'Ông vua CPU gaming với công nghệ AMD 3D V-Cache 96MB, tối ưu vượt trội khung hình trong các tựa game AAA và eSports.', 1),

    -- === 4 GPU ===
    ('GPU-ASU-4060D', 'ASUS Dual GeForce RTX 4060 OC Edition 8GB GDDR6', 'asus-dual-rtx-4060-oc-8gb', (SELECT id FROM categories WHERE code = 'GPU'), (SELECT id FROM brands WHERE slug = 'asus'), 8990000, 8190000, 20, 36,
     '/images/products/gpu-asu-4060d.jpg',
     '8GB GDDR6 | TDP 115W | PSU 550W | Dài 227mm',
     'Card đồ họa kiến trúc Ada Lovelace hỗ trợ DLSS 3 và Frame Generation, mát mẻ, tiết kiệm điện, lý tưởng cho gaming Full HD.', 1),

    ('GPU-MSI-4070SV', 'MSI GeForce RTX 4070 Super Ventus 2X OC 12GB GDDR6X', 'msi-rtx-4070-super-ventus-2x-12gb', (SELECT id FROM categories WHERE code = 'GPU'), (SELECT id FROM brands WHERE slug = 'msi'), 17990000, 16890000, 14, 36,
     '/images/products/gpu-msi-4070sv.jpg',
     '12GB GDDR6X | TDP 220W | PSU 650W | Dài 242mm',
     'Sức mạnh đồ họa 2K QHD vượt trội với 12GB GDDR6X, thiết kế 2 quạt nhỏ gọn dễ lắp nhiều loại vỏ case.', 1),

    ('GPU-GIG-4080SG', 'Gigabyte GeForce RTX 4080 Super Gaming OC 16GB GDDR6X', 'gigabyte-rtx-4080-super-gaming-oc-16gb', (SELECT id FROM categories WHERE code = 'GPU'), (SELECT id FROM brands WHERE slug = 'gigabyte'), 31990000, 29990000, 6, 36,
     '/images/products/gpu-gig-4080sg.jpg',
     '16GB GDDR6X | TDP 320W | PSU 850W | Dài 342mm',
     'Card đồ họa cao cấp chiến mượt game 4K Ray Tracing và tăng tốc AI/render 3D với hệ thống tản nhiệt 3 quạt Windforce.', 1),

    ('GPU-SAP-7700XT', 'Sapphire Pulse AMD Radeon RX 7700 XT 12GB GDDR6', 'sapphire-pulse-rx-7700-xt-12gb', (SELECT id FROM categories WHERE code = 'GPU'), (SELECT id FROM brands WHERE slug = 'sapphire'), 12990000, 11890000, 11, 36,
     '/images/products/gpu-sap-7700xt.jpg',
     '12GB GDDR6 | TDP 245W | PSU 700W | Dài 280mm',
     'Card đồ họa AMD RDNA 3 với 12GB VRAM băng thông rộng, hiệu năng thuần 2K ấn tượng trong tầm giá.', 0),

    -- === 4 MAINBOARD ===
    ('MB-ASU-B760MD4', 'ASUS TUF Gaming B760M-Plus WiFi D4 (LGA1700, DDR4, mATX)', 'asus-tuf-b760m-plus-wifi-d4', (SELECT id FROM categories WHERE code = 'MAINBOARD'), (SELECT id FROM brands WHERE slug = 'asus'), 4490000, 3990000, 18, 36,
     '/images/products/mb-asu-b760md4.jpg',
     'LGA1700 | B760 | DDR4 | Micro-ATX | WiFi 6',
     'Bo mạch chủ chuẩn quân đội TUF Gaming với dàn VRM 12+1 phase bền bỉ, WiFi 6 tích hợp, tối ưu chi phí dùng RAM DDR4.', 1),

    ('MB-MSI-Z790AM', 'MSI PRO Z790-A Max WiFi (LGA1700, DDR5, ATX)', 'msi-pro-z790-a-max-wifi', (SELECT id FROM categories WHERE code = 'MAINBOARD'), (SELECT id FROM brands WHERE slug = 'msi'), 6990000, 6490000, 10, 36,
     '/images/products/mb-msi-z790am.jpg',
     'LGA1700 | Z790 | DDR5 | ATX | 4x M.2 | WiFi 7',
     'Mainboard chipset Z790 hỗ trợ ép xung CPU Intel Gen 13/14, 4 khe M.2 NVMe và kết nối mạng WiFi 7 tốc độ cao.', 0),

    ('MB-GIG-B650MA', 'Gigabyte B650M AORUS Elite AX (AM5, DDR5, mATX)', 'gigabyte-b650m-aorus-elite-ax', (SELECT id FROM categories WHERE code = 'MAINBOARD'), (SELECT id FROM brands WHERE slug = 'gigabyte'), 5290000, 4790000, 16, 36,
     '/images/products/mb-gig-b650ma.jpg',
     'AM5 | B650 | DDR5 | Micro-ATX | WiFi 6E',
     'Bo mạch chủ AM5 quốc dân với tản nhiệt VRM lớn, hỗ trợ đầy đủ AMD Ryzen 7000/9000 và RAM DDR5 EXPO.', 1),

    ('MB-ASU-B650EF', 'ASUS ROG Strix B650E-F Gaming WiFi (AM5, DDR5, ATX)', 'asus-rog-strix-b650e-f-wifi', (SELECT id FROM categories WHERE code = 'MAINBOARD'), (SELECT id FROM brands WHERE slug = 'asus'), 7890000, 7290000, 9, 36,
     '/images/products/mb-asu-b650ef.jpg',
     'AM5 | B650E | DDR5 | ATX | PCIe 5.0 | WiFi 6E',
     'Mainboard ROG Strix cao cấp hỗ trợ PCIe 5.0 cho cả khe VGA và khe M.2, âm thanh SupremeFX chất lượng cao.', 0),

    -- === 3 RAM ===
    ('RAM-KIN-16D4', 'Kingston Fury Beast 16GB (2x8GB) DDR4 3200MHz CL16', 'kingston-fury-beast-16gb-ddr4-3200', (SELECT id FROM categories WHERE code = 'RAM'), (SELECT id FROM brands WHERE slug = 'kingston'), 1250000, 1090000, 40, 36,
     '/images/products/ram-kin-16d4.jpg',
     'DDR4 | 16GB (2x8GB) | Bus 3200 MHz | CL16',
     'Bộ kit RAM Dual Channel ổn định, tản nhiệt nhôm thấp tương thích mọi tản nhiệt khí, hỗ trợ Intel XMP.', 0),

    ('RAM-COR-32D5', 'Corsair Vengeance 32GB (2x16GB) DDR5 5600MHz CL36', 'corsair-vengeance-32gb-ddr5-5600', (SELECT id FROM categories WHERE code = 'RAM'), (SELECT id FROM brands WHERE slug = 'corsair'), 2990000, 2690000, 30, 36,
     '/images/products/ram-cor-32d5.jpg',
     'DDR5 | 32GB (2x16GB) | Bus 5600 MHz | CL36',
     'Bộ nhớ DDR5 dung lượng 32GB đáp ứng tốt lập trình, đồ họa và gaming hiện đại, tản nhiệt nhôm tối giản.', 1),

    ('RAM-GSK-32D5N', 'G.Skill Trident Z5 Neo RGB 32GB (2x16GB) DDR5 6000MHz CL30', 'gskill-trident-z5-neo-rgb-32gb-ddr5-6000', (SELECT id FROM categories WHERE code = 'RAM'), (SELECT id FROM brands WHERE slug = 'gskill'), 3690000, 3390000, 18, 36,
     '/images/products/ram-gsk-32d5n.jpg',
     'DDR5 | 32GB (2x16GB) | Bus 6000 MHz | CL30 | EXPO',
     'Kit RAM DDR5 độ trễ thấp CL30 tối ưu hoàn hảo cho CPU AMD Ryzen 7000, tích hợp LED RGB rực rỡ.', 1),

    -- === 3 SSD ===
    ('SSD-SAM-980P1T', 'Samsung 980 PRO 1TB NVMe M.2 PCIe Gen4 x4', 'samsung-980-pro-1tb-nvme', (SELECT id FROM categories WHERE code = 'SSD'), (SELECT id FROM brands WHERE slug = 'samsung'), 2690000, 2390000, 35, 60,
     '/images/products/ssd-sam-980p1t.jpg',
     '1TB | M.2 NVMe PCIe 4.0 | Đọc 7000 MB/s | Ghi 5000 MB/s',
     'Ổ cứng SSD NVMe cao cấp của Samsung với bộ nhớ đệm DRAM, độ bền 600 TBW và bảo hành chính hãng 5 năm.', 1),

    ('SSD-WD-850X2T', 'WD Black SN850X 2TB NVMe M.2 PCIe Gen4 x4', 'wd-black-sn850x-2tb-nvme', (SELECT id FROM categories WHERE code = 'SSD'), (SELECT id FROM brands WHERE slug = 'western-digital'), 4990000, 4490000, 15, 60,
     '/images/products/ssd-wd-850x2t.jpg',
     '2TB | M.2 NVMe PCIe 4.0 | Đọc 7300 MB/s | Ghi 6600 MB/s',
     'SSD hiệu năng đỉnh cao cho game thủ và nhà sáng tạo nội dung cần dung lượng lớn và tốc độ tải game tức thì.', 0),

    ('SSD-KIN-NV2500', 'Kingston NV2 500GB NVMe M.2 PCIe Gen4 x4', 'kingston-nv2-500gb-nvme', (SELECT id FROM categories WHERE code = 'SSD'), (SELECT id FROM brands WHERE slug = 'kingston'), 1050000, 890000, 50, 36,
     '/images/products/ssd-kin-nv2500.jpg',
     '500GB | M.2 NVMe PCIe 4.0 | Đọc 3500 MB/s | Ghi 2100 MB/s',
     'Giải pháp SSD NVMe giá tốt cho bộ PC văn phòng và gaming phổ thông, khởi động Windows trong vài giây.', 0),

    -- === 2 HDD ===
    ('HDD-SEA-2TB', 'Seagate Barracuda 2TB 3.5 inch SATA III 7200RPM', 'seagate-barracuda-2tb-hdd', (SELECT id FROM categories WHERE code = 'HDD'), (SELECT id FROM brands WHERE slug = 'seagate'), 1690000, 1490000, 30, 24,
     '/images/products/hdd-sea-2tb.jpg',
     '2TB | SATA III 3.5 inch | 7200 RPM | Cache 256MB',
     'Ổ cứng cơ tốc độ quay 7200 RPM đáng tin cậy cho lưu trữ dữ liệu cá nhân, ảnh RAW và thư viện game.', 0),

    ('HDD-WD-4TB', 'Western Digital Blue 4TB 3.5 inch SATA III 5400RPM', 'wd-blue-4tb-hdd', (SELECT id FROM categories WHERE code = 'HDD'), (SELECT id FROM brands WHERE slug = 'western-digital'), 2690000, 2390000, 20, 24,
     '/images/products/hdd-wd-4tb.jpg',
     '4TB | SATA III 3.5 inch | 5400 RPM | Cache 256MB',
     'Ổ cứng dung lượng lớn vận hành êm ái, mát mẻ, phù hợp lưu trữ phim ảnh, backup dữ liệu lâu dài.', 0),

    -- === 3 PSU ===
    ('PSU-CM-650B', 'Cooler Master MWE Bronze 650W V2 (80 Plus Bronze)', 'cooler-master-mwe-650w-bronze', (SELECT id FROM categories WHERE code = 'PSU'), (SELECT id FROM brands WHERE slug = 'cooler-master'), 1590000, 1390000, 28, 60,
     '/images/products/psu-cm-650b.jpg',
     '650W | 80 Plus Bronze | Non-Modular | ATX',
     'Bộ nguồn 650W mạch DC-to-DC ổn định điện áp, phù hợp cấu hình tầm trung RTX 4060 / RTX 4070.', 0),

    ('PSU-COR-RM750E', 'Corsair RM750e 750W 80 Plus Gold Full Modular ATX 3.0', 'corsair-rm750e-750w-gold-atx3', (SELECT id FROM categories WHERE code = 'PSU'), (SELECT id FROM brands WHERE slug = 'corsair'), 2990000, 2690000, 20, 84,
     '/images/products/psu-cor-rm750e.jpg',
     '750W | 80 Plus Gold | Full Modular | ATX 3.0',
     'Nguồn chuẩn ATX 3.0 đi kèm cáp 12VHPWR cho VGA RTX 40 series, dây rời gọn gàng và quạt vận hành cực êm.', 1),

    ('PSU-SEA-GX850', 'Seasonic Focus GX-850 850W 80 Plus Gold Full Modular ATX 3.0', 'seasonic-focus-gx-850-gold', (SELECT id FROM categories WHERE code = 'PSU'), (SELECT id FROM brands WHERE slug = 'seasonic'), 3890000, 3590000, 12, 120,
     '/images/products/psu-sea-gx850.jpg',
     '850W | 80 Plus Gold | Full Modular | ATX 3.0',
     'Nguồn cao cấp tụ Nhật 100%, công suất thực 850W gánh thoải mái RTX 4080 Super, bảo hành lên tới 10 năm.', 0),

    -- === 2 CASE ===
    ('CASE-NZX-H5F', 'NZXT H5 Flow Mid Tower (Kính cường lực, ATX, Đen)', 'nzxt-h5-flow-mid-tower', (SELECT id FROM categories WHERE code = 'CASE'), (SELECT id FROM brands WHERE slug = 'nzxt'), 2490000, 2190000, 18, 24,
     '/images/products/case-nzx-h5f.jpg',
     'ATX / mATX / ITX | Max GPU 365mm | Max Cooler 165mm',
     'Vỏ case Mid Tower mặt lưới thoáng khí cùng quạt hướng gió trực tiếp làm mát GPU, đi dây cực kỳ dễ dàng.', 1),

    ('CASE-DC-CH370', 'DeepCool CH370 Micro-ATX (Kính cường lực, Đen)', 'deepcool-ch370-matx', (SELECT id FROM categories WHERE code = 'CASE'), (SELECT id FROM brands WHERE slug = 'deepcool'), 1390000, 1190000, 24, 12,
     '/images/products/case-dc-ch370.jpg',
     'Micro-ATX / Mini-ITX | Max GPU 320mm | Max Cooler 165mm',
     'Vỏ case nhỏ gọn cho mainboard Micro-ATX, hỗ trợ giá đỡ VGA tích hợp và móc treo tai nghe tiện lợi.', 0),

    -- === 3 COOLER ===
    ('CLR-DC-AK400D', 'DeepCool AK400 Digital (Tản khí, Màn hình hiển thị nhiệt độ)', 'deepcool-ak400-digital', (SELECT id FROM categories WHERE code = 'COOLER'), (SELECT id FROM brands WHERE slug = 'deepcool'), 1050000, 890000, 32, 36,
     '/images/products/clr-dc-ak400d.jpg',
     'Tản khí | LGA1700 / AM5 / AM4 | Cao 156mm | TDP 220W',
     'Tản nhiệt khí 4 ống đồng kèm màn hình LED hiển thị nhiệt độ CPU thời gian thực, rất đẹp và hiệu quả cho i5/Ryzen 5.', 0),

    ('CLR-TR-PA120SE', 'Thermalright Peerless Assassin 120 SE (Tản khí tháp đôi)', 'thermalright-peerless-assassin-120-se', (SELECT id FROM categories WHERE code = 'COOLER'), (SELECT id FROM brands WHERE slug = 'thermalright'), 1090000, 950000, 26, 24,
     '/images/products/clr-tr-pa120se.jpg',
     'Tản khí tháp đôi | LGA1700 / AM5 / AM4 | Cao 155mm | TDP 260W',
     'Tản nhiệt khí 2 tháp 6 ống đồng hiệu năng ngang tản cao cấp, giải nhiệt tốt cho Ryzen 7 7800X3D và Core i7.', 1),

    ('CLR-NZX-K240', 'NZXT Kraken 240 AIO Liquid Cooler (Màn hình LCD)', 'nzxt-kraken-240-aio', (SELECT id FROM categories WHERE code = 'COOLER'), (SELECT id FROM brands WHERE slug = 'nzxt'), 3790000, 3490000, 12, 72,
     '/images/products/clr-nzx-k240.jpg',
     'Tản nước AIO 240mm | LGA1700 / AM5 / AM4 | TDP 300W',
     'Tản nhiệt nước AIO 240mm bơm Asetek thế hệ 7 kết hợp màn hình LCD 1.54 inch tùy biến hiển thị thông số hệ thống.', 0),

    -- === 2 ACCESSORY ===
    ('ACC-TG-KRYO1G', 'Keo tản nhiệt Thermal Grizzly Kryonaut 1g (12.5 W/mK)', 'thermal-grizzly-kryonaut-1g', (SELECT id FROM categories WHERE code = 'ACCESSORY'), (SELECT id FROM brands WHERE slug = 'thermal-grizzly'), 220000, 185000, 80, 12,
     '/images/products/acc-tg-kryo1g.jpg',
     'Keo tản nhiệt | 12.5 W/mK | Không dẫn điện | 1g',
     'Keo tản nhiệt cao cấp sản xuất tại Đức, không khô ở nhiệt độ cao, giảm nhiệt CPU/GPU rõ rệt.', 0),

    ('ACC-COR-AR120', 'Bộ 3 Quạt Case Corsair AR120 RGB 120mm PWM', 'corsair-ar120-rgb-triple-pack', (SELECT id FROM categories WHERE code = 'ACCESSORY'), (SELECT id FROM brands WHERE slug = 'corsair'), 1190000, 990000, 35, 24,
     '/images/products/acc-cor-ar120.jpg',
     '3x Fan 120mm | PWM 1850 RPM | ARGB 5V | 27.3 dBA',
     'Bộ 3 quạt case 120mm hỗ trợ đồng bộ LED ARGB trực tiếp qua bo mạch chủ, lưu lượng gió mạnh và êm.', 0);

INSERT INTO coupons (code, description, discount_type, discount_value, min_order_amount, max_discount_amount, usage_limit, start_date, end_date) VALUES
    ('PCGEAR10',   'Giảm 10% tối đa 500.000đ cho đơn từ 3.000.000đ', 'PERCENT', 10.00,     3000000.00, 500000.00, 100, '2026-01-01', '2027-12-31'),
    ('BUILDPC500', 'Giảm trực tiếp 500.000đ cho đơn build PC từ 15.000.000đ', 'FIXED', 500000.00, 15000000.00, 500000.00, 50,  '2026-01-01', '2027-12-31'),
    ('WELCOME100', 'Giảm 100.000đ cho khách hàng mới đơn từ 1.000.000đ',      'FIXED', 100000.00, 1000000.00,  100000.00, 200, '2026-01-01', '2027-12-31');

INSERT INTO product_images (product_id, image_url, is_primary, sort_order)
SELECT p.id, p.thumbnail_url, 1, 1
FROM products p;

INSERT INTO product_specifications (product_id, spec_key, spec_name, spec_value, spec_unit, spec_group, is_filterable, sort_order)
SELECT p.id, s.spec_key, s.spec_name, s.spec_value, s.spec_unit, s.spec_group, s.is_filterable, s.sort_order
FROM (VALUES
    ('CPU-INT-13400F', 'socket',        'Socket',              'LGA1700',      NULL,  'Tương thích', 1, 1),
    ('CPU-INT-13400F', 'cores_threads', 'Số nhân / Số luồng',  '10 / 16',      NULL,  'Hiệu năng',   0, 2),
    ('CPU-INT-13400F', 'boost_clock',   'Xung nhịp tối đa',    '4.6',          'GHz','Hiệu năng',   0, 3),
    ('CPU-INT-13400F', 'tdp_watt',      'Công suất tiêu thụ',  '65',           'W',  'Tương thích', 0, 4),
    ('CPU-INT-13400F', 'ram_type',      'Chuẩn RAM hỗ trợ',    'DDR4, DDR5',   NULL,  'Tương thích', 1, 5),
    ('CPU-INT-14700K', 'socket',        'Socket',              'LGA1700',      NULL,  'Tương thích', 1, 1),
    ('CPU-INT-14700K', 'cores_threads', 'Số nhân / Số luồng',  '20 / 28',      NULL,  'Hiệu năng',   0, 2),
    ('CPU-INT-14700K', 'boost_clock',   'Xung nhịp tối đa',    '5.6',          'GHz','Hiệu năng',   0, 3),
    ('CPU-INT-14700K', 'tdp_watt',      'Công suất tiêu thụ',  '125',          'W',  'Tương thích', 0, 4),
    ('CPU-INT-14700K', 'ram_type',      'Chuẩn RAM hỗ trợ',    'DDR4, DDR5',   NULL,  'Tương thích', 1, 5),
    ('CPU-AMD-7600',   'socket',        'Socket',              'AM5',          NULL,  'Tương thích', 1, 1),
    ('CPU-AMD-7600',   'cores_threads', 'Số nhân / Số luồng',  '6 / 12',       NULL,  'Hiệu năng',   0, 2),
    ('CPU-AMD-7600',   'boost_clock',   'Xung nhịp tối đa',    '5.1',          'GHz','Hiệu năng',   0, 3),
    ('CPU-AMD-7600',   'tdp_watt',      'Công suất tiêu thụ',  '65',           'W',  'Tương thích', 0, 4),
    ('CPU-AMD-7600',   'ram_type',      'Chuẩn RAM hỗ trợ',    'DDR5',         NULL,  'Tương thích', 1, 5),
    ('CPU-AMD-7800X3D','socket',        'Socket',              'AM5',          NULL,  'Tương thích', 1, 1),
    ('CPU-AMD-7800X3D','cores_threads', 'Số nhân / Số luồng',  '8 / 16',       NULL,  'Hiệu năng',   0, 2),
    ('CPU-AMD-7800X3D','boost_clock',   'Xung nhịp tối đa',    '5.0',          'GHz','Hiệu năng',   0, 3),
    ('CPU-AMD-7800X3D','tdp_watt',      'Công suất tiêu thụ',  '120',          'W',  'Tương thích', 0, 4),
    ('CPU-AMD-7800X3D','ram_type',      'Chuẩn RAM hỗ trợ',    'DDR5',         NULL,  'Tương thích', 1, 5),
    ('GPU-ASU-4060D',  'vram',                'Dung lượng VRAM',     '8',      'GB', 'Hiệu năng',   1, 1),
    ('GPU-ASU-4060D',  'vram_type',           'Chuẩn bộ nhớ',        'GDDR6',  NULL,  'Hiệu năng',   0, 2),
    ('GPU-ASU-4060D',  'tdp_watt',            'Công suất tiêu thụ',  '115',    'W',  'Tương thích', 0, 3),
    ('GPU-ASU-4060D',  'recommended_psu_watt','Nguồn khuyến nghị',   '550',    'W',  'Tương thích', 0, 4),
    ('GPU-ASU-4060D',  'gpu_length_mm',       'Chiều dài card',      '227',    'mm', 'Kích thước',  0, 5),
    ('GPU-MSI-4070SV', 'vram',                'Dung lượng VRAM',     '12',     'GB', 'Hiệu năng',   1, 1),
    ('GPU-MSI-4070SV', 'vram_type',           'Chuẩn bộ nhớ',        'GDDR6X', NULL,  'Hiệu năng',   0, 2),
    ('GPU-MSI-4070SV', 'tdp_watt',            'Công suất tiêu thụ',  '220',    'W',  'Tương thích', 0, 3),
    ('GPU-MSI-4070SV', 'recommended_psu_watt','Nguồn khuyến nghị',   '650',    'W',  'Tương thích', 0, 4),
    ('GPU-MSI-4070SV', 'gpu_length_mm',       'Chiều dài card',      '242',    'mm', 'Kích thước',  0, 5),
    ('GPU-GIG-4080SG', 'vram',                'Dung lượng VRAM',     '16',     'GB', 'Hiệu năng',   1, 1),
    ('GPU-GIG-4080SG', 'vram_type',           'Chuẩn bộ nhớ',        'GDDR6X', NULL,  'Hiệu năng',   0, 2),
    ('GPU-GIG-4080SG', 'tdp_watt',            'Công suất tiêu thụ',  '320',    'W',  'Tương thích', 0, 3),
    ('GPU-GIG-4080SG', 'recommended_psu_watt','Nguồn khuyến nghị',   '850',    'W',  'Tương thích', 0, 4),
    ('GPU-GIG-4080SG', 'gpu_length_mm',       'Chiều dài card',      '342',    'mm', 'Kích thước',  0, 5),
    ('GPU-SAP-7700XT', 'vram',                'Dung lượng VRAM',     '12',     'GB', 'Hiệu năng',   1, 1),
    ('GPU-SAP-7700XT', 'vram_type',           'Chuẩn bộ nhớ',        'GDDR6',  NULL,  'Hiệu năng',   0, 2),
    ('GPU-SAP-7700XT', 'tdp_watt',            'Công suất tiêu thụ',  '245',    'W',  'Tương thích', 0, 3),
    ('GPU-SAP-7700XT', 'recommended_psu_watt','Nguồn khuyến nghị',   '700',    'W',  'Tương thích', 0, 4),
    ('GPU-SAP-7700XT', 'gpu_length_mm',       'Chiều dài card',      '280',    'mm', 'Kích thước',  0, 5),
    ('MB-ASU-B760MD4', 'socket',      'Socket',           'LGA1700',   NULL, 'Tương thích', 1, 1),
    ('MB-ASU-B760MD4', 'chipset',     'Chipset',          'B760',      NULL, 'Hiệu năng',   1, 2),
    ('MB-ASU-B760MD4', 'ram_type',    'Chuẩn RAM hỗ trợ', 'DDR4',      NULL, 'Tương thích', 1, 3),
    ('MB-ASU-B760MD4', 'form_factor', 'Kích thước chuẩn', 'Micro-ATX', NULL, 'Tương thích', 1, 4),
    ('MB-ASU-B760MD4', 'm2_slots',    'Số khe M.2 NVMe',  '2',         NULL, 'Kết nối',     0, 5),
    ('MB-MSI-Z790AM',  'socket',      'Socket',           'LGA1700',   NULL, 'Tương thích', 1, 1),
    ('MB-MSI-Z790AM',  'chipset',     'Chipset',          'Z790',      NULL, 'Hiệu năng',   1, 2),
    ('MB-MSI-Z790AM',  'ram_type',    'Chuẩn RAM hỗ trợ', 'DDR5',      NULL, 'Tương thích', 1, 3),
    ('MB-MSI-Z790AM',  'form_factor', 'Kích thước chuẩn', 'ATX',       NULL, 'Tương thích', 1, 4),
    ('MB-MSI-Z790AM',  'm2_slots',    'Số khe M.2 NVMe',  '4',         NULL, 'Kết nối',     0, 5),
    ('MB-GIG-B650MA',  'socket',      'Socket',           'AM5',       NULL, 'Tương thích', 1, 1),
    ('MB-GIG-B650MA',  'chipset',     'Chipset',          'B650',      NULL, 'Hiệu năng',   1, 2),
    ('MB-GIG-B650MA',  'ram_type',    'Chuẩn RAM hỗ trợ', 'DDR5',      NULL, 'Tương thích', 1, 3),
    ('MB-GIG-B650MA',  'form_factor', 'Kích thước chuẩn', 'Micro-ATX', NULL, 'Tương thích', 1, 4),
    ('MB-GIG-B650MA',  'm2_slots',    'Số khe M.2 NVMe',  '2',         NULL, 'Kết nối',     0, 5),
    ('MB-ASU-B650EF',  'socket',      'Socket',           'AM5',       NULL, 'Tương thích', 1, 1),
    ('MB-ASU-B650EF',  'chipset',     'Chipset',          'B650E',     NULL, 'Hiệu năng',   1, 2),
    ('MB-ASU-B650EF',  'ram_type',    'Chuẩn RAM hỗ trợ', 'DDR5',      NULL, 'Tương thích', 1, 3),
    ('MB-ASU-B650EF',  'form_factor', 'Kích thước chuẩn', 'ATX',       NULL, 'Tương thích', 1, 4),
    ('MB-ASU-B650EF',  'm2_slots',    'Số khe M.2 NVMe',  '3',         NULL, 'Kết nối',     0, 5),
    ('RAM-KIN-16D4',   'ram_type',    'Chuẩn RAM',        'DDR4',      NULL,  'Tương thích', 1, 1),
    ('RAM-KIN-16D4',   'capacity_gb', 'Dung lượng',       '16',        'GB', 'Hiệu năng',   1, 2),
    ('RAM-KIN-16D4',   'ram_bus',     'Tốc độ Bus',       '3200',      'MHz','Hiệu năng',   1, 3),
    ('RAM-KIN-16D4',   'cas_latency', 'Độ trễ CAS',       'CL16',      NULL,  'Hiệu năng',   0, 4),
    ('RAM-COR-32D5',   'ram_type',    'Chuẩn RAM',        'DDR5',      NULL,  'Tương thích', 1, 1),
    ('RAM-COR-32D5',   'capacity_gb', 'Dung lượng',       '32',        'GB', 'Hiệu năng',   1, 2),
    ('RAM-COR-32D5',   'ram_bus',     'Tốc độ Bus',       '5600',      'MHz','Hiệu năng',   1, 3),
    ('RAM-COR-32D5',   'cas_latency', 'Độ trễ CAS',       'CL36',      NULL,  'Hiệu năng',   0, 4),
    ('RAM-GSK-32D5N',  'ram_type',    'Chuẩn RAM',        'DDR5',      NULL,  'Tương thích', 1, 1),
    ('RAM-GSK-32D5N',  'capacity_gb', 'Dung lượng',       '32',        'GB', 'Hiệu năng',   1, 2),
    ('RAM-GSK-32D5N',  'ram_bus',     'Tốc độ Bus',       '6000',      'MHz','Hiệu năng',   1, 3),
    ('RAM-GSK-32D5N',  'cas_latency', 'Độ trễ CAS',       'CL30',      NULL,  'Hiệu năng',   0, 4),
    ('SSD-SAM-980P1T', 'capacity_gb', 'Dung lượng',       '1000',      'GB',   'Lưu trữ',   1, 1),
    ('SSD-SAM-980P1T', 'interface',   'Chuẩn giao tiếp',  'M.2 NVMe PCIe 4.0', NULL, 'Tương thích', 1, 2),
    ('SSD-SAM-980P1T', 'read_speed',  'Tốc độ đọc tối đa','7000',      'MB/s', 'Hiệu năng', 0, 3),
    ('SSD-SAM-980P1T', 'write_speed', 'Tốc độ ghi tối đa','5000',      'MB/s', 'Hiệu năng', 0, 4),
    ('SSD-WD-850X2T',  'capacity_gb', 'Dung lượng',       '2000',      'GB',   'Lưu trữ',   1, 1),
    ('SSD-WD-850X2T',  'interface',   'Chuẩn giao tiếp',  'M.2 NVMe PCIe 4.0', NULL, 'Tương thích', 1, 2),
    ('SSD-WD-850X2T',  'read_speed',  'Tốc độ đọc tối đa','7300',      'MB/s', 'Hiệu năng', 0, 3),
    ('SSD-WD-850X2T',  'write_speed', 'Tốc độ ghi tối đa','6600',      'MB/s', 'Hiệu năng', 0, 4),
    ('SSD-KIN-NV2500', 'capacity_gb', 'Dung lượng',       '500',       'GB',   'Lưu trữ',   1, 1),
    ('SSD-KIN-NV2500', 'interface',   'Chuẩn giao tiếp',  'M.2 NVMe PCIe 4.0', NULL, 'Tương thích', 1, 2),
    ('SSD-KIN-NV2500', 'read_speed',  'Tốc độ đọc tối đa','3500',      'MB/s', 'Hiệu năng', 0, 3),
    ('SSD-KIN-NV2500', 'write_speed', 'Tốc độ ghi tối đa','2100',      'MB/s', 'Hiệu năng', 0, 4),
    ('HDD-SEA-2TB',    'capacity_gb', 'Dung lượng',       '2000',      'GB',   'Lưu trữ',   1, 1),
    ('HDD-SEA-2TB',    'interface',   'Chuẩn giao tiếp',  'SATA III 3.5"', NULL, 'Tương thích', 1, 2),
    ('HDD-SEA-2TB',    'rpm',         'Tốc độ quay',      '7200',      'RPM',  'Hiệu năng', 0, 3),
    ('HDD-SEA-2TB',    'cache_mb',    'Bộ nhớ đệm',       '256',       'MB',   'Hiệu năng', 0, 4),
    ('HDD-WD-4TB',     'capacity_gb', 'Dung lượng',       '4000',      'GB',   'Lưu trữ',   1, 1),
    ('HDD-WD-4TB',     'interface',   'Chuẩn giao tiếp',  'SATA III 3.5"', NULL, 'Tương thích', 1, 2),
    ('HDD-WD-4TB',     'rpm',         'Tốc độ quay',      '5400',      'RPM',  'Hiệu năng', 0, 3),
    ('HDD-WD-4TB',     'cache_mb',    'Bộ nhớ đệm',       '256',       'MB',   'Hiệu năng', 0, 4),
    ('PSU-CM-650B',    'psu_wattage',       'Công suất thực', '650',           'W',  'Tương thích', 1, 1),
    ('PSU-CM-650B',    'efficiency_rating', 'Chuẩn hiệu suất','80 Plus Bronze',NULL,  'Hiệu năng',   1, 2),
    ('PSU-CM-650B',    'modular_type',      'Kiểu dây cáp',   'Non-Modular',   NULL,  'Thiết kế',    0, 3),
    ('PSU-COR-RM750E', 'psu_wattage',       'Công suất thực', '750',           'W',  'Tương thích', 1, 1),
    ('PSU-COR-RM750E', 'efficiency_rating', 'Chuẩn hiệu suất','80 Plus Gold',  NULL,  'Hiệu năng',   1, 2),
    ('PSU-COR-RM750E', 'modular_type',      'Kiểu dây cáp',   'Full Modular',  NULL,  'Thiết kế',    0, 3),
    ('PSU-SEA-GX850',  'psu_wattage',       'Công suất thực', '850',           'W',  'Tương thích', 1, 1),
    ('PSU-SEA-GX850',  'efficiency_rating', 'Chuẩn hiệu suất','80 Plus Gold',  NULL,  'Hiệu năng',   1, 2),
    ('PSU-SEA-GX850',  'modular_type',      'Kiểu dây cáp',   'Full Modular',  NULL,  'Thiết kế',    0, 3),
    ('CASE-NZX-H5F',   'supported_form_factors', 'Mainboard hỗ trợ',     'ATX, Micro-ATX, Mini-ITX', NULL,  'Tương thích', 1, 1),
    ('CASE-NZX-H5F',   'max_gpu_length_mm',      'Chiều dài GPU tối đa', '365',                      'mm', 'Kích thước',  0, 2),
    ('CASE-NZX-H5F',   'max_cooler_height_mm',   'Chiều cao tản khí max','165',                      'mm', 'Kích thước',  0, 3),
    ('CASE-DC-CH370',  'supported_form_factors', 'Mainboard hỗ trợ',     'Micro-ATX, Mini-ITX',      NULL,  'Tương thích', 1, 1),
    ('CASE-DC-CH370',  'max_gpu_length_mm',      'Chiều dài GPU tối đa', '320',                      'mm', 'Kích thước',  0, 2),
    ('CASE-DC-CH370',  'max_cooler_height_mm',   'Chiều cao tản khí max','165',                      'mm', 'Kích thước',  0, 3),
    ('CLR-DC-AK400D',  'cooler_type',       'Loại tản nhiệt',   'Tản nhiệt khí',     NULL,  'Thiết kế',    1, 1),
    ('CLR-DC-AK400D',  'supported_sockets', 'Socket hỗ trợ',    'LGA1700, AM5, AM4', NULL,  'Tương thích', 1, 2),
    ('CLR-DC-AK400D',  'cooler_height_mm',  'Chiều cao tản',    '156',               'mm', 'Kích thước',  0, 3),
    ('CLR-DC-AK400D',  'tdp_support_watt',  'TDP hỗ trợ tối đa','220',               'W',  'Hiệu năng',   0, 4),
    ('CLR-TR-PA120SE', 'cooler_type',       'Loại tản nhiệt',   'Tản khí tháp đôi',  NULL,  'Thiết kế',    1, 1),
    ('CLR-TR-PA120SE', 'supported_sockets', 'Socket hỗ trợ',    'LGA1700, AM5, AM4', NULL,  'Tương thích', 1, 2),
    ('CLR-TR-PA120SE', 'cooler_height_mm',  'Chiều cao tản',    '155',               'mm', 'Kích thước',  0, 3),
    ('CLR-TR-PA120SE', 'tdp_support_watt',  'TDP hỗ trợ tối đa','260',               'W',  'Hiệu năng',   0, 4),
    ('CLR-NZX-K240',   'cooler_type',       'Loại tản nhiệt',   'Tản nước AIO',      NULL,  'Thiết kế',    1, 1),
    ('CLR-NZX-K240',   'supported_sockets', 'Socket hỗ trợ',    'LGA1700, AM5, AM4', NULL,  'Tương thích', 1, 2),
    ('CLR-NZX-K240',   'radiator_size_mm',  'Kích thước Rad',   '240',               'mm', 'Kích thước',  0, 3),
    ('CLR-NZX-K240',   'tdp_support_watt',  'TDP hỗ trợ tối đa','300',               'W',  'Hiệu năng',   0, 4),
    ('ACC-TG-KRYO1G',  'thermal_conductivity', 'Độ dẫn nhiệt',  '12.5',  'W/mK', 'Hiệu năng', 0, 1),
    ('ACC-TG-KRYO1G',  'weight_g',             'Khối lượng',    '1',     'g',    'Thông số',  0, 2),
    ('ACC-COR-AR120',  'fan_size_mm',          'Kích thước quạt', '120', 'mm',   'Kích thước',0, 1),
    ('ACC-COR-AR120',  'fan_speed_rpm',        'Tốc độ tối đa',   '1850','RPM',  'Hiệu năng', 0, 2),
    ('ACC-COR-AR120',  'noise_level_dba',      'Độ ồn tối đa',    '27.3','dBA',  'Hiệu năng', 0, 3)
) AS s(sku,spec_key,spec_name,spec_value,spec_unit,spec_group,is_filterable,sort_order)
JOIN products p ON p.sku = s.sku;

    INSERT INTO pc_builds (user_id, name, purpose, total_price, estimated_wattage)
    VALUES ((SELECT id FROM users WHERE email = 'khach1@pcgear.vn'), 'PC Gaming 2K RTX 4070 Super', 'Gaming 2K', 0, 425);

    INSERT INTO pc_build_items (build_id, slot_type, product_id, quantity)
    SELECT 1, slot_type, p.id, 1
    FROM (VALUES
        ('CPU',       'CPU-AMD-7600'),
        ('MAINBOARD', 'MB-GIG-B650MA'),
        ('RAM',       'RAM-GSK-32D5N'),
        ('GPU',       'GPU-MSI-4070SV'),
        ('SSD',       'SSD-SAM-980P1T'),
        ('PSU',       'PSU-COR-RM750E'),
        ('CASE',      'CASE-NZX-H5F'),
        ('COOLER',    'CLR-TR-PA120SE')
    ) AS items(slot_type, sku)
    JOIN products p ON p.sku = items.sku;

UPDATE pc_builds SET total_price = (
    SELECT SUM(p.price * i.quantity)
    FROM pc_build_items i JOIN products p ON p.id = i.product_id
    WHERE i.build_id = pc_builds.id
);

    INSERT INTO orders (user_id, order_code, receiver_name, receiver_phone, shipping_address, note, subtotal_price, discount_amount, final_price, payment_method, payment_status, shipping_status, paid_at, created_at, updated_at)
    VALUES ((SELECT id FROM users WHERE email = 'khach1@pcgear.vn'), 'PCG-2026-0001', 'Nguyễn Minh Khoa', '0902111222', '45 Lê Lợi, Quận 1, TP.HCM', 'Giao giờ hành chính', 9970000, 0, 9970000, 'BANK_TRANSFER', 'PAID', 'DELIVERED', DATEADD(DAY, -10, CURRENT_TIMESTAMP), DATEADD(DAY, -10, CURRENT_TIMESTAMP), DATEADD(DAY, -10, CURRENT_TIMESTAMP));

    INSERT INTO order_details (order_id, product_id, product_name_snapshot, quantity, price)
    SELECT 1, id, name, 1, price FROM products WHERE id IN ((SELECT id FROM products WHERE sku = 'CPU-INT-13400F'), (SELECT id FROM products WHERE sku = 'MB-ASU-B760MD4'), (SELECT id FROM products WHERE sku = 'RAM-KIN-16D4'));

    INSERT INTO transaction_histories (order_id, transaction_code, payment_gateway, amount, status, paid_at, created_at)
    VALUES (1, 'BANK-SEED-0001', 'BANK_TRANSFER', 9970000, 'SUCCESS', DATEADD(DAY, -10, CURRENT_TIMESTAMP), DATEADD(DAY, -10, CURRENT_TIMESTAMP));

    INSERT INTO reviews (user_id, order_id, product_id, rating, comment, created_at)
    VALUES ((SELECT id FROM users WHERE email = 'khach1@pcgear.vn'), 1, (SELECT id FROM products WHERE sku = 'CPU-INT-13400F'), 5, 'CPU Intel Core i5-13400F chạy rất mát, chiến game mượt và đóng gói cẩn thận!', DATEADD(DAY, -7, CURRENT_TIMESTAMP));

    INSERT INTO orders (user_id, order_code, receiver_name, receiver_phone, shipping_address, note, subtotal_price, discount_amount, final_price, payment_method, payment_status, shipping_status, paid_at, created_at, updated_at)
    VALUES ((SELECT id FROM users WHERE email = 'khach2@pcgear.vn'), 'PCG-2026-0002', 'Trần Thảo Vy', '0903333444', '120 Nguyễn Trãi, Quận 5, TP.HCM', NULL, 10580000, 0, 10580000, 'BANK_TRANSFER', 'PAID', 'DELIVERED', DATEADD(DAY, -6, CURRENT_TIMESTAMP), DATEADD(DAY, -6, CURRENT_TIMESTAMP), DATEADD(DAY, -6, CURRENT_TIMESTAMP));

    INSERT INTO order_details (order_id, product_id, product_name_snapshot, quantity, price)
    SELECT 2, id, name, 1, price FROM products WHERE id IN ((SELECT id FROM products WHERE sku = 'GPU-ASU-4060D'), (SELECT id FROM products WHERE sku = 'SSD-SAM-980P1T'));

    INSERT INTO transaction_histories (order_id, transaction_code, payment_gateway, amount, status, paid_at, created_at)
    VALUES (2, 'BANK-SEED-0002', 'BANK_TRANSFER', 10580000, 'SUCCESS', DATEADD(DAY, -6, CURRENT_TIMESTAMP), DATEADD(DAY, -6, CURRENT_TIMESTAMP));

    INSERT INTO reviews (user_id, order_id, product_id, rating, comment, created_at)
    VALUES ((SELECT id FROM users WHERE email = 'khach2@pcgear.vn'), 2, (SELECT id FROM products WHERE sku = 'GPU-ASU-4060D'), 5, 'RTX 4060 êm ru, nhiệt độ full load chỉ khoảng 63 độ, giao hàng nhanh.', DATEADD(DAY, -3, CURRENT_TIMESTAMP));

    INSERT INTO orders (user_id, order_code, receiver_name, receiver_phone, shipping_address, note, subtotal_price, discount_amount, final_price, payment_method, payment_status, shipping_status, paid_at, created_at, updated_at)
    VALUES ((SELECT id FROM users WHERE email = 'khach3@pcgear.vn'), 'PCG-2026-0003', 'Lê Hoàng Nam', '0904555666', '88 Hoàng Diệu 2, TP. Thủ Đức, TP.HCM', 'Gọi trước 15 phút', 19170000, 0, 19170000, 'COD', 'PAID', 'DELIVERED', DATEADD(DAY, -4, CURRENT_TIMESTAMP), DATEADD(DAY, -4, CURRENT_TIMESTAMP), DATEADD(DAY, -4, CURRENT_TIMESTAMP));

    INSERT INTO order_details (order_id, product_id, product_name_snapshot, quantity, price)
    SELECT 3, id, name, 1, price FROM products WHERE id IN ((SELECT id FROM products WHERE sku = 'CPU-AMD-7800X3D'), (SELECT id FROM products WHERE sku = 'MB-GIG-B650MA'), (SELECT id FROM products WHERE sku = 'RAM-GSK-32D5N'));

    INSERT INTO transaction_histories (order_id, transaction_code, payment_gateway, amount, status, paid_at, created_at)
    VALUES (3, 'COD-TRX-0003', 'COD', 19170000, 'SUCCESS', DATEADD(DAY, -4, CURRENT_TIMESTAMP), DATEADD(DAY, -4, CURRENT_TIMESTAMP));

    INSERT INTO reviews (user_id, order_id, product_id, rating, comment, created_at)
    VALUES ((SELECT id FROM users WHERE email = 'khach3@pcgear.vn'), 3, (SELECT id FROM products WHERE sku = 'CPU-AMD-7800X3D'), 5, 'Ryzen 7 7800X3D chơi Valorant và CS2 FPS cực cao, shop tư vấn nhiệt tình.', DATEADD(DAY, -2, CURRENT_TIMESTAMP));

    INSERT INTO orders (user_id, order_code, receiver_name, receiver_phone, shipping_address, note, subtotal_price, discount_amount, final_price, payment_method, payment_status, shipping_status, paid_at, created_at, updated_at)
    VALUES ((SELECT id FROM users WHERE email = 'khach1@pcgear.vn'), 'PCG-2026-0004', 'Nguyễn Minh Khoa', '0902111222', '45 Lê Lợi, Quận 1, TP.HCM', NULL, 19580000, 0, 19580000, 'BANK_TRANSFER', 'PAID', 'DELIVERING', DATEADD(DAY, -2, CURRENT_TIMESTAMP), DATEADD(DAY, -2, CURRENT_TIMESTAMP), DATEADD(DAY, -2, CURRENT_TIMESTAMP));

    INSERT INTO order_details (order_id, product_id, product_name_snapshot, quantity, price)
    SELECT 4, id, name, 1, price FROM products WHERE id IN ((SELECT id FROM products WHERE sku = 'GPU-MSI-4070SV'), (SELECT id FROM products WHERE sku = 'PSU-COR-RM750E'));

    INSERT INTO transaction_histories (order_id, transaction_code, payment_gateway, amount, status, paid_at, created_at)
    VALUES (4, 'BANK-SEED-0004', 'BANK_TRANSFER', 19580000, 'SUCCESS', DATEADD(DAY, -2, CURRENT_TIMESTAMP), DATEADD(DAY, -2, CURRENT_TIMESTAMP));

    INSERT INTO orders (user_id, order_code, receiver_name, receiver_phone, shipping_address, note, subtotal_price, discount_amount, final_price, payment_method, payment_status, shipping_status, paid_at, created_at, updated_at)
    VALUES ((SELECT id FROM users WHERE email = 'khach2@pcgear.vn'), 'PCG-2026-0005', 'Trần Thảo Vy', '0903333444', '120 Nguyễn Trãi, Quận 5, TP.HCM', 'Kiểm tra kỹ kính cường lực trước khi giao', 3325000, 0, 3325000, 'COD', 'PENDING', 'PROCESSING', NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

    INSERT INTO order_details (order_id, product_id, product_name_snapshot, quantity, price)
    SELECT 5, id, name, 1, price FROM products WHERE id IN ((SELECT id FROM products WHERE sku = 'CASE-NZX-H5F'), (SELECT id FROM products WHERE sku = 'CLR-TR-PA120SE'), (SELECT id FROM products WHERE sku = 'ACC-TG-KRYO1G'));

    INSERT INTO messages (sender_id, receiver_id, type, content, is_read, created_at)
    VALUES
        ((SELECT id FROM users WHERE email = 'khach1@pcgear.vn'), (SELECT id FROM users WHERE email = 'admin@pcgear.vn'), 0, 'Chào shop, CPU Ryzen 5 7600 có tương thích với Mainboard Gigabyte B650M AORUS Elite AX không ạ?', 1, DATEADD(MINUTE, -30, CURRENT_TIMESTAMP)),
        ((SELECT id FROM users WHERE email = 'admin@pcgear.vn'), (SELECT id FROM users WHERE email = 'khach1@pcgear.vn'), 1, 'Chào bạn! Hoàn toàn tương thích ạ, cả hai đều dùng Socket AM5 và hỗ trợ RAM DDR5. Bạn cần tư vấn thêm RAM và nguồn phù hợp không ạ?', 1, DATEADD(MINUTE, -25, CURRENT_TIMESTAMP));

INSERT INTO support_conversations(customer_id,created_at,updated_at)
 SELECT sender_id,MIN(created_at),MAX(created_at) FROM messages WHERE type=0 GROUP BY sender_id;
UPDATE messages SET conversation_id=(SELECT id FROM support_conversations WHERE customer_id=CASE WHEN messages.type=0 THEN messages.sender_id ELSE messages.receiver_id END);

-- A cancelled transfer fixture keeps historical bank audit data without affecting revenue or stock.
INSERT INTO orders(user_id,order_code,shipping_address,subtotal_price,discount_amount,final_price,
                   payment_method,payment_status,shipping_status)
SELECT id,'BANK-QA-CANCELLED','QA only',100000,0,100000,'BANK_TRANSFER','CANCELLED','CANCELLED'
FROM users WHERE email='khach3@pcgear.vn';
INSERT INTO transaction_histories(order_id,transaction_code,payment_gateway,amount,status,actor_id,bank_action)
SELECT id,'EVENT:QA-CANCEL','BANK_TRANSFER',final_price,'FAILED',user_id,'CANCEL'
FROM orders WHERE order_code='BANK-QA-CANCELLED';
