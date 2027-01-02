-- V1.5.1: CHI DUNG KHI CAI MOI (chua co PCGearDB). Neu da co DB, dung upgrade_pcgear_db.sql.
-- ============================================================================
-- PCGear Store - Database Initialization Script (SQL Server / Azure SQL Edge)
-- Database Name : PCGearDB
-- Safe Mode     : KHONG DROP / SUA / XOA database Assignment_1.
--                 Neu PCGearDB da ton tai, KHONG DROP va KHONG ghi de du lieu.
-- Encoding      : NVARCHAR / NVARCHAR(MAX) cho du lieu tieng Viet.
-- Currency      : DECIMAL(18, 2) cho toan bo cot tien te (VND).
-- Passwords     : Du lieu mau luu dang BCrypt ($2a$10$...), KHONG plaintext.
-- ============================================================================

SET NOCOUNT ON;
GO

-- 1. Tao database PCGearDB neu chua ton tai (khong dung vao Assignment_1)
IF DB_ID(N'PCGearDB') IS NULL
BEGIN
    CREATE DATABASE PCGearDB;
END
GO

USE PCGearDB;
GO

-- ============================================================================
-- 2. TAO CAC BANG (16 BANG - CHUAN HOA, DAY DU PK, FK, UNIQUE, CHECK)
-- ============================================================================

-- 2.1. USERS
IF OBJECT_ID(N'dbo.users', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.users (
        id          INT IDENTITY(1,1) PRIMARY KEY,
        full_name   NVARCHAR(255) NOT NULL,
        email       VARCHAR(255)  NOT NULL,
        password    VARCHAR(255)  NOT NULL,
        phone       VARCHAR(20)   NULL,
        address     NVARCHAR(500) NULL,
        role        VARCHAR(50)   NOT NULL CONSTRAINT df_users_role DEFAULT 'USER',
        is_active   BIT           NOT NULL CONSTRAINT df_users_is_active DEFAULT 1,
        created_at  DATETIME2     NOT NULL CONSTRAINT df_users_created_at DEFAULT SYSDATETIME(),
        updated_at  DATETIME2     NOT NULL CONSTRAINT df_users_updated_at DEFAULT SYSDATETIME(),
        CONSTRAINT uq_users_email UNIQUE (email),
        CONSTRAINT ck_users_role CHECK (role IN ('USER', 'ADMIN', 'STAFF'))
    );
END
GO

-- 2.2. CATEGORIES
IF OBJECT_ID(N'dbo.categories', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.categories (
        id            INT IDENTITY(1,1) PRIMARY KEY,
        code          VARCHAR(50)   NOT NULL,
        name          NVARCHAR(255) NOT NULL,
        slug          VARCHAR(150)  NOT NULL,
        description   NVARCHAR(500) NULL,
        icon          VARCHAR(100)  NULL,
        display_order INT           NOT NULL CONSTRAINT df_categories_display_order DEFAULT 0,
        is_active     BIT           NOT NULL CONSTRAINT df_categories_is_active DEFAULT 1,
        CONSTRAINT uq_categories_code UNIQUE (code),
        CONSTRAINT uq_categories_slug UNIQUE (slug),
        CONSTRAINT ck_categories_display_order CHECK (display_order >= 0)
    );
END
GO

-- 2.3. BRANDS
IF OBJECT_ID(N'dbo.brands', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.brands (
        id          INT IDENTITY(1,1) PRIMARY KEY,
        name        NVARCHAR(150) NOT NULL,
        slug        VARCHAR(150)  NOT NULL,
        logo_url    NVARCHAR(500) NULL,
        description NVARCHAR(500) NULL,
        is_active   BIT           NOT NULL CONSTRAINT df_brands_is_active DEFAULT 1,
        CONSTRAINT uq_brands_name UNIQUE (name),
        CONSTRAINT uq_brands_slug UNIQUE (slug)
    );
END
GO

-- 2.4. PRODUCTS
IF OBJECT_ID(N'dbo.products', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.products (
        id              INT IDENTITY(1,1) PRIMARY KEY,
        sku             VARCHAR(100)   NOT NULL,
        name            NVARCHAR(255)  NOT NULL,
        slug            VARCHAR(255)   NOT NULL,
        category_id     INT            NOT NULL,
        brand_id        INT            NOT NULL,
        original_price  DECIMAL(18, 2) NULL,
        price           DECIMAL(18, 2) NOT NULL,
        stock_quantity  INT            NOT NULL CONSTRAINT df_products_stock DEFAULT 0,
        warranty_months INT            NOT NULL CONSTRAINT df_products_warranty DEFAULT 12,
        thumbnail_url   NVARCHAR(500)  NULL,
        short_specs     NVARCHAR(500)  NULL,
        description     NVARCHAR(MAX)  NULL,
        is_featured     BIT            NOT NULL CONSTRAINT df_products_featured DEFAULT 0,
        is_active       BIT            NOT NULL CONSTRAINT df_products_active DEFAULT 1,
        created_at      DATETIME2      NOT NULL CONSTRAINT df_products_created_at DEFAULT SYSDATETIME(),
        updated_at      DATETIME2      NOT NULL CONSTRAINT df_products_updated_at DEFAULT SYSDATETIME(),
        CONSTRAINT uq_products_sku UNIQUE (sku),
        CONSTRAINT uq_products_slug UNIQUE (slug),
        CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES dbo.categories(id),
        CONSTRAINT fk_products_brand FOREIGN KEY (brand_id) REFERENCES dbo.brands(id),
        CONSTRAINT ck_products_price CHECK (price > 0),
        CONSTRAINT ck_products_original_price CHECK (original_price IS NULL OR original_price >= price),
        CONSTRAINT ck_products_stock CHECK (stock_quantity >= 0),
        CONSTRAINT ck_products_warranty CHECK (warranty_months >= 0)
    );
END
GO

-- 2.5. PRODUCT_IMAGES
IF OBJECT_ID(N'dbo.product_images', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.product_images (
        id          INT IDENTITY(1,1) PRIMARY KEY,
        product_id  INT           NOT NULL,
        image_url   NVARCHAR(500) NOT NULL,
        is_primary  BIT           NOT NULL CONSTRAINT df_product_images_primary DEFAULT 0,
        sort_order  INT           NOT NULL CONSTRAINT df_product_images_order DEFAULT 0,
        CONSTRAINT fk_product_images_product FOREIGN KEY (product_id) REFERENCES dbo.products(id) ON DELETE CASCADE,
        CONSTRAINT ck_product_images_order CHECK (sort_order >= 0)
    );
END
GO

-- 2.6. PRODUCT_SPECIFICATIONS (Thong so linh hoat, chong trung theo product_id + spec_key)
IF OBJECT_ID(N'dbo.product_specifications', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.product_specifications (
        id            INT IDENTITY(1,1) PRIMARY KEY,
        product_id    INT           NOT NULL,
        spec_key      VARCHAR(100)  NOT NULL,
        spec_name     NVARCHAR(150) NOT NULL,
        spec_value    NVARCHAR(255) NOT NULL,
        spec_unit     NVARCHAR(50)  NULL,
        spec_group    NVARCHAR(100) NULL,
        is_filterable BIT           NOT NULL CONSTRAINT df_product_specs_filterable DEFAULT 0,
        sort_order    INT           NOT NULL CONSTRAINT df_product_specs_order DEFAULT 0,
        CONSTRAINT fk_product_specs_product FOREIGN KEY (product_id) REFERENCES dbo.products(id) ON DELETE CASCADE,
        CONSTRAINT uq_product_specs_product_key UNIQUE (product_id, spec_key),
        CONSTRAINT ck_product_specs_order CHECK (sort_order >= 0)
    );
END
GO

-- 2.7. CARTS
IF OBJECT_ID(N'dbo.carts', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.carts (
        id          INT IDENTITY(1,1) PRIMARY KEY,
        user_id     INT       NOT NULL,
        updated_at  DATETIME2 NOT NULL CONSTRAINT df_carts_updated_at DEFAULT SYSDATETIME(),
        CONSTRAINT uq_carts_user UNIQUE (user_id),
        CONSTRAINT fk_carts_user FOREIGN KEY (user_id) REFERENCES dbo.users(id)
    );
END
GO

-- 2.8. CART_PRODUCTS
IF OBJECT_ID(N'dbo.cart_products', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.cart_products (
        cart_id    INT       NOT NULL,
        product_id INT       NOT NULL,
        quantity   INT       NOT NULL,
        added_at   DATETIME2 NOT NULL CONSTRAINT df_cart_products_added_at DEFAULT SYSDATETIME(),
        CONSTRAINT pk_cart_products PRIMARY KEY (cart_id, product_id),
        CONSTRAINT fk_cart_products_cart FOREIGN KEY (cart_id) REFERENCES dbo.carts(id) ON DELETE CASCADE,
        CONSTRAINT fk_cart_products_product FOREIGN KEY (product_id) REFERENCES dbo.products(id),
        CONSTRAINT ck_cart_products_quantity CHECK (quantity > 0)
    );
END
GO

-- 2.9. PC_BUILDS
IF OBJECT_ID(N'dbo.pc_builds', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.pc_builds (
        id                INT IDENTITY(1,1) PRIMARY KEY,
        user_id           INT            NOT NULL,
        name              NVARCHAR(255)  NOT NULL,
        purpose           NVARCHAR(100)  NULL,
        total_price       DECIMAL(18, 2) NOT NULL CONSTRAINT df_pc_builds_total DEFAULT 0,
        estimated_wattage INT            NOT NULL CONSTRAINT df_pc_builds_wattage DEFAULT 0,
        created_at        DATETIME2      NOT NULL CONSTRAINT df_pc_builds_created_at DEFAULT SYSDATETIME(),
        updated_at        DATETIME2      NOT NULL CONSTRAINT df_pc_builds_updated_at DEFAULT SYSDATETIME(),
        CONSTRAINT fk_pc_builds_user FOREIGN KEY (user_id) REFERENCES dbo.users(id),
        CONSTRAINT ck_pc_builds_total CHECK (total_price >= 0),
        CONSTRAINT ck_pc_builds_wattage CHECK (estimated_wattage >= 0)
    );
END
GO

-- 2.10. PC_BUILD_ITEMS
IF OBJECT_ID(N'dbo.pc_build_items', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.pc_build_items (
        id         INT IDENTITY(1,1) PRIMARY KEY,
        build_id   INT         NOT NULL,
        slot_type  VARCHAR(50) NOT NULL,
        product_id INT         NOT NULL,
        quantity   INT         NOT NULL CONSTRAINT df_pc_build_items_qty DEFAULT 1,
        CONSTRAINT fk_pc_build_items_build FOREIGN KEY (build_id) REFERENCES dbo.pc_builds(id) ON DELETE CASCADE,
        CONSTRAINT fk_pc_build_items_product FOREIGN KEY (product_id) REFERENCES dbo.products(id),
        CONSTRAINT uq_pc_build_items_build_slot_product UNIQUE (build_id, slot_type, product_id),
        CONSTRAINT ck_pc_build_items_slot CHECK (slot_type IN ('CPU','GPU','MAINBOARD','RAM','SSD','HDD','PSU','CASE','COOLER','ACCESSORY')),
        CONSTRAINT ck_pc_build_items_qty CHECK (quantity > 0)
    );
END
GO

-- 2.11. COUPONS
IF OBJECT_ID(N'dbo.coupons', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.coupons (
        id                  INT IDENTITY(1,1) PRIMARY KEY,
        code                VARCHAR(50)    NOT NULL,
        description         NVARCHAR(255)  NULL,
        discount_type       VARCHAR(20)    NOT NULL,
        discount_value      DECIMAL(18, 2) NOT NULL,
        min_order_amount    DECIMAL(18, 2) NOT NULL CONSTRAINT df_coupons_min_order DEFAULT 0,
        max_discount_amount DECIMAL(18, 2) NULL,
        usage_limit         INT            NULL,
        used_count          INT            NOT NULL CONSTRAINT df_coupons_used DEFAULT 0,
        start_date          DATETIME2      NOT NULL,
        end_date            DATETIME2      NOT NULL,
        is_active           BIT            NOT NULL CONSTRAINT df_coupons_active DEFAULT 1,
        CONSTRAINT uq_coupons_code UNIQUE (code),
        CONSTRAINT ck_coupons_type CHECK (discount_type IN ('PERCENT', 'FIXED')),
        CONSTRAINT ck_coupons_value CHECK (discount_value > 0),
        CONSTRAINT ck_coupons_min_order CHECK (min_order_amount >= 0),
        CONSTRAINT ck_coupons_max_discount CHECK (max_discount_amount IS NULL OR max_discount_amount >= 0),
        CONSTRAINT ck_coupons_usage_limit CHECK (usage_limit IS NULL OR usage_limit > 0),
        CONSTRAINT ck_coupons_used_count CHECK (used_count >= 0),
        CONSTRAINT ck_coupons_dates CHECK (end_date > start_date)
    );
END
GO

-- 2.12. ORDERS
IF OBJECT_ID(N'dbo.orders', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.orders (
        id               INT IDENTITY(1,1) PRIMARY KEY,
        user_id          INT            NOT NULL,
        order_code       VARCHAR(100)   NOT NULL,
        receiver_name    NVARCHAR(255)  NULL,
        receiver_phone   VARCHAR(20)    NULL,
        shipping_address NVARCHAR(500)  NOT NULL,
        note             NVARCHAR(500)  NULL,
        coupon_id        INT            NULL,
        subtotal_price   DECIMAL(18, 2) NOT NULL,
        discount_amount  DECIMAL(18, 2) NOT NULL CONSTRAINT df_orders_discount DEFAULT 0,
        final_price      DECIMAL(18, 2) NOT NULL,
        payment_method   VARCHAR(50)    NOT NULL,
        payment_status   VARCHAR(50)    NOT NULL CONSTRAINT df_orders_payment_status DEFAULT 'PENDING',
        shipping_status  VARCHAR(50)    NOT NULL CONSTRAINT df_orders_shipping_status DEFAULT 'PENDING',
        paid_at          DATETIME2      NULL,
        created_at       DATETIME2      NOT NULL CONSTRAINT df_orders_created_at DEFAULT SYSDATETIME(),
        updated_at       DATETIME2      NOT NULL CONSTRAINT df_orders_updated_at DEFAULT SYSDATETIME(),
        CONSTRAINT uq_orders_code UNIQUE (order_code),
        CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES dbo.users(id),
        CONSTRAINT fk_orders_coupon FOREIGN KEY (coupon_id) REFERENCES dbo.coupons(id),
        CONSTRAINT ck_orders_subtotal CHECK (subtotal_price >= 0),
        CONSTRAINT ck_orders_discount CHECK (discount_amount >= 0),
        CONSTRAINT ck_orders_final CHECK (final_price >= 0),
        CONSTRAINT ck_orders_payment_method CHECK (payment_method IN ('COD', 'BANK_TRANSFER')),
        CONSTRAINT ck_orders_payment_status CHECK (payment_status IN ('PENDING', 'PAID', 'UNPAID', 'FAILED', 'CANCELLED', 'REFUNDED')),
        CONSTRAINT ck_orders_shipping_status CHECK (shipping_status IN ('PENDING', 'PROCESSING', 'PACKAGING', 'DELIVERING', 'DELIVERED', 'CANCELLED'))
    );
END
GO

-- 2.13. ORDER_DETAILS
IF OBJECT_ID(N'dbo.order_details', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.order_details (
        order_id              INT            NOT NULL,
        product_id            INT            NOT NULL,
        product_name_snapshot NVARCHAR(255)  NOT NULL,
        quantity              INT            NOT NULL,
        price                 DECIMAL(18, 2) NOT NULL,
        CONSTRAINT pk_order_details PRIMARY KEY (order_id, product_id),
        CONSTRAINT fk_order_details_order FOREIGN KEY (order_id) REFERENCES dbo.orders(id) ON DELETE CASCADE,
        CONSTRAINT fk_order_details_product FOREIGN KEY (product_id) REFERENCES dbo.products(id),
        CONSTRAINT ck_order_details_qty CHECK (quantity > 0),
        CONSTRAINT ck_order_details_price CHECK (price > 0)
    );
END
GO

-- 2.14. TRANSACTION_HISTORIES
IF OBJECT_ID(N'dbo.transaction_histories', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.transaction_histories (
        id               INT IDENTITY(1,1) PRIMARY KEY,
        order_id         INT            NOT NULL,
        transaction_code VARCHAR(255)   NOT NULL,
        payment_gateway  VARCHAR(50)    NOT NULL CONSTRAINT df_tx_gateway DEFAULT 'COD',
        amount           DECIMAL(18, 2) NOT NULL,
        status           VARCHAR(50)    NOT NULL,
        raw_response     NVARCHAR(MAX)  NULL,
        paid_at          DATETIME2      NULL,
        created_at       DATETIME2      NOT NULL CONSTRAINT df_tx_created_at DEFAULT SYSDATETIME(),
        CONSTRAINT fk_tx_order FOREIGN KEY (order_id) REFERENCES dbo.orders(id) ON DELETE CASCADE,
        CONSTRAINT ck_tx_amount CHECK (amount >= 0),
        CONSTRAINT ck_tx_status CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED', 'REFUNDED'))
    );
END
GO

-- 2.15. REVIEWS
IF OBJECT_ID(N'dbo.reviews', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.reviews (
        id         INT IDENTITY(1,1) PRIMARY KEY,
        user_id    INT           NOT NULL,
        order_id   INT           NOT NULL,
        product_id INT           NOT NULL,
        rating     INT           NOT NULL,
        comment    NVARCHAR(MAX) NOT NULL,
        created_at DATETIME2     NOT NULL CONSTRAINT df_reviews_created_at DEFAULT SYSDATETIME(),
        CONSTRAINT fk_reviews_user FOREIGN KEY (user_id) REFERENCES dbo.users(id),
        CONSTRAINT fk_reviews_order FOREIGN KEY (order_id) REFERENCES dbo.orders(id),
        CONSTRAINT fk_reviews_product FOREIGN KEY (product_id) REFERENCES dbo.products(id),
        CONSTRAINT uq_review_per_order_product UNIQUE (user_id, order_id, product_id),
        CONSTRAINT ck_reviews_rating CHECK (rating BETWEEN 1 AND 5)
    );
END
GO

-- 2.16. MESSAGES (He thong chat realtime User <-> Admin)
IF OBJECT_ID(N'dbo.messages', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.messages (
        id          BIGINT IDENTITY(1,1) PRIMARY KEY,
        sender_id   INT           NOT NULL,
        receiver_id INT           NULL,
        type        INT           NOT NULL CONSTRAINT df_messages_type DEFAULT 0,
        content     NVARCHAR(MAX) NOT NULL,
        is_read     BIT           NOT NULL CONSTRAINT df_messages_is_read DEFAULT 0,
        created_at  DATETIME2     NOT NULL CONSTRAINT df_messages_created_at DEFAULT SYSDATETIME(),
        CONSTRAINT fk_messages_sender FOREIGN KEY (sender_id) REFERENCES dbo.users(id),
        CONSTRAINT fk_messages_receiver FOREIGN KEY (receiver_id) REFERENCES dbo.users(id),
        CONSTRAINT ck_messages_type CHECK (type IN (0, 1))
    );
END
GO

-- ============================================================================
-- 3. INDEXES TOI UU TRUY VAN
-- ============================================================================
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'ix_products_category_active' AND object_id = OBJECT_ID(N'dbo.products'))
    CREATE INDEX ix_products_category_active ON dbo.products(category_id, is_active);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'ix_products_brand_active' AND object_id = OBJECT_ID(N'dbo.products'))
    CREATE INDEX ix_products_brand_active ON dbo.products(brand_id, is_active);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'ix_products_price' AND object_id = OBJECT_ID(N'dbo.products'))
    CREATE INDEX ix_products_price ON dbo.products(price);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'ix_product_specs_key_value' AND object_id = OBJECT_ID(N'dbo.product_specifications'))
    CREATE INDEX ix_product_specs_key_value ON dbo.product_specifications(spec_key, spec_value);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'ix_orders_user_created' AND object_id = OBJECT_ID(N'dbo.orders'))
    CREATE INDEX ix_orders_user_created ON dbo.orders(user_id, created_at DESC);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'ix_orders_created_payment' AND object_id = OBJECT_ID(N'dbo.orders'))
    CREATE INDEX ix_orders_created_payment ON dbo.orders(created_at, payment_status);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'ix_messages_sender_receiver' AND object_id = OBJECT_ID(N'dbo.messages'))
    CREATE INDEX ix_messages_sender_receiver ON dbo.messages(sender_id, receiver_id, created_at);
GO

-- ============================================================================
-- 4. DU LIEU MAU (IDEMPOTENT - CHAY LAI KHONG TRUNG LAP)
-- ============================================================================

-- 4.1. USERS (Mat khau da bam bang BCrypt cost 10 - KHONG LUU PLAINTEXT)
-- Tai khoan dev mac dinh:
--   admin@pcgear.vn  (ADMIN)
--   khach1@pcgear.vn / khach2@pcgear.vn / khach3@pcgear.vn (USER)
IF NOT EXISTS (SELECT 1 FROM dbo.users WHERE email = 'admin@pcgear.vn')
    INSERT INTO dbo.users (full_name, email, password, phone, address, role, is_active)
    VALUES (N'Quản Trị Viên PCGear', 'admin@pcgear.vn', '$2a$10$ua4JxHPCwa67FtIE56SNTOQ579fjOjWj10jdHjL2q2bJ1hJEpQ852', '0901000001', N'165 Võ Văn Ngân, TP. Thủ Đức, TP.HCM', 'ADMIN', 1);

IF NOT EXISTS (SELECT 1 FROM dbo.users WHERE email = 'khach1@pcgear.vn')
    INSERT INTO dbo.users (full_name, email, password, phone, address, role, is_active)
    VALUES (N'Nguyễn Minh Khoa', 'khach1@pcgear.vn', '$2a$10$UwemcgbK5LbA6HD79ei3lOS96tr0nXSuQiQwRPPe8I9.6ViVUY.vG', '0902111222', N'45 Lê Lợi, Quận 1, TP.HCM', 'USER', 1);

IF NOT EXISTS (SELECT 1 FROM dbo.users WHERE email = 'khach2@pcgear.vn')
    INSERT INTO dbo.users (full_name, email, password, phone, address, role, is_active)
    VALUES (N'Trần Thảo Vy', 'khach2@pcgear.vn', '$2a$10$crL.X57BIy7ZriNCxxvzGOzK6ehAuOfUnirhg37PhkAvgAzHYOahe', '0903333444', N'120 Nguyễn Trãi, Quận 5, TP.HCM', 'USER', 1);

IF NOT EXISTS (SELECT 1 FROM dbo.users WHERE email = 'khach3@pcgear.vn')
    INSERT INTO dbo.users (full_name, email, password, phone, address, role, is_active)
    VALUES (N'Lê Hoàng Nam', 'khach3@pcgear.vn', '$2a$10$A9HRh1j2bqx.jLsWGndbtOvriG/vqqiOaCNIBGDae.tOL3Je4fuaO', '0904555666', N'88 Hoàng Diệu 2, TP. Thủ Đức, TP.HCM', 'USER', 1);
GO

-- 4.2. CATEGORIES (10 nhom linh kien PC)
MERGE dbo.categories AS target
USING (VALUES
    ('CPU',       N'Vi xử lý (CPU)',        'cpu',       N'Bộ vi xử lý Intel Core và AMD Ryzen chính hãng',               'memory',         1),
    ('GPU',       N'Card đồ họa (GPU/VGA)', 'gpu',       N'Card màn hình NVIDIA GeForce RTX và AMD Radeon RX',            'videogame_asset',2),
    ('MAINBOARD', N'Bo mạch chủ (Mainboard)','mainboard', N'Bo mạch chủ socket LGA1700, AM5 hỗ trợ DDR4/DDR5',            'developer_board',3),
    ('RAM',       N'Bộ nhớ trong (RAM)',    'ram',       N'RAM DDR4, DDR5 hiệu năng cao cho gaming và đồ họa',            'sd_storage',     4),
    ('SSD',       N'Ổ cứng SSD',            'ssd',       N'Ổ cứng thể rắn NVMe PCIe Gen4 tốc độ đọc ghi cao',             'hard_drive',     5),
    ('HDD',       N'Ổ cứng HDD',            'hdd',       N'Ổ cứng cơ dung lượng lớn lưu trữ dữ liệu và game',             'storage',        6),
    ('PSU',       N'Nguồn máy tính (PSU)',  'psu',       N'Bộ nguồn chuẩn 80 Plus Bronze/Gold, ATX 3.0 ổn định',          'bolt',           7),
    ('CASE',      N'Vỏ máy tính (Case)',    'case',      N'Vỏ case thoáng khí chuẩn ATX, Micro-ATX, kính cường lực',      'dns',            8),
    ('COOLER',    N'Tản nhiệt (Cooler)',    'cooler',    N'Tản nhiệt khí và tản nhiệt nước AIO cho CPU hiệu năng cao',    'mode_fan',       9),
    ('ACCESSORY', N'Phụ kiện PC',           'phu-kien',  N'Keo tản nhiệt, quạt case RGB, dây nối dài và phụ kiện lắp máy','extension',     10)
) AS src(code, name, slug, description, icon, display_order)
ON target.code = src.code
WHEN NOT MATCHED THEN
    INSERT (code, name, slug, description, icon, display_order, is_active)
    VALUES (src.code, src.name, src.slug, src.description, src.icon, src.display_order, 1);
GO

-- 4.3. BRANDS (18 thuong hieu linh kien uy tin)
MERGE dbo.brands AS target
USING (VALUES
    (N'Intel',           'intel',           N'Tập đoàn công nghệ vi xử lý hàng đầu thế giới'),
    (N'AMD',             'amd',             N'Nhà sản xuất CPU Ryzen và GPU Radeon hiệu năng cao'),
    (N'ASUS',            'asus',            N'Thương hiệu bo mạch chủ và card đồ họa ROG / TUF Gaming'),
    (N'MSI',             'msi',             N'Thương hiệu phần cứng gaming cao cấp'),
    (N'Gigabyte',        'gigabyte',        N'Thương hiệu Mainboard và VGA AORUS / Gaming OC'),
    (N'Sapphire',        'sapphire',        N'Đối tác hàng đầu chuyên sản xuất card đồ họa AMD Radeon'),
    (N'Kingston',        'kingston',        N'Thương hiệu RAM Fury và SSD NVMe phổ biến'),
    (N'Corsair',         'corsair',         N'Thương hiệu RAM, PSU, Case và phụ kiện gaming cao cấp'),
    (N'G.Skill',         'gskill',          N'Chuyên gia bộ nhớ RAM hiệu năng cao Trident Z'),
    (N'Samsung',         'samsung',         N'Nhà sản xuất ổ cứng SSD NVMe hàng đầu'),
    (N'Western Digital', 'western-digital', N'Thương hiệu ổ cứng WD Black SSD và WD Blue HDD'),
    (N'Seagate',         'seagate',         N'Thương hiệu ổ cứng lưu trữ Barracuda uy tín'),
    (N'Cooler Master',   'cooler-master',   N'Thương hiệu nguồn máy tính, tản nhiệt và vỏ case'),
    (N'Seasonic',        'seasonic',        N'Thương hiệu nguồn máy tính cao cấp đạt chuẩn Nhật Bản'),
    (N'NZXT',            'nzxt',            N'Thương hiệu vỏ case và tản nhiệt nước AIO thiết kế tối giản'),
    (N'DeepCool',        'deepcool',        N'Thương hiệu tản nhiệt khí, tản nước và case tối ưu giá'),
    (N'Thermalright',    'thermalright',    N'Thương hiệu tản nhiệt khí hiệu năng/giá thành vượt trội'),
    (N'Thermal Grizzly', 'thermal-grizzly', N'Chuyên gia keo tản nhiệt hiệu năng cao đến từ Đức')
) AS src(name, slug, description)
ON target.slug = src.slug
WHEN NOT MATCHED THEN
    INSERT (name, slug, description, is_active)
    VALUES (src.name, src.slug, src.description, 1);
GO

-- 4.4. PRODUCTS (30 linh kien PC day du 10 danh muc)
DECLARE @catCPU       INT = (SELECT id FROM dbo.categories WHERE code = 'CPU');
DECLARE @catGPU       INT = (SELECT id FROM dbo.categories WHERE code = 'GPU');
DECLARE @catMB        INT = (SELECT id FROM dbo.categories WHERE code = 'MAINBOARD');
DECLARE @catRAM       INT = (SELECT id FROM dbo.categories WHERE code = 'RAM');
DECLARE @catSSD       INT = (SELECT id FROM dbo.categories WHERE code = 'SSD');
DECLARE @catHDD       INT = (SELECT id FROM dbo.categories WHERE code = 'HDD');
DECLARE @catPSU       INT = (SELECT id FROM dbo.categories WHERE code = 'PSU');
DECLARE @catCASE      INT = (SELECT id FROM dbo.categories WHERE code = 'CASE');
DECLARE @catCOOLER    INT = (SELECT id FROM dbo.categories WHERE code = 'COOLER');
DECLARE @catACC       INT = (SELECT id FROM dbo.categories WHERE code = 'ACCESSORY');

DECLARE @bIntel       INT = (SELECT id FROM dbo.brands WHERE slug = 'intel');
DECLARE @bAMD         INT = (SELECT id FROM dbo.brands WHERE slug = 'amd');
DECLARE @bASUS        INT = (SELECT id FROM dbo.brands WHERE slug = 'asus');
DECLARE @bMSI         INT = (SELECT id FROM dbo.brands WHERE slug = 'msi');
DECLARE @bGigabyte    INT = (SELECT id FROM dbo.brands WHERE slug = 'gigabyte');
DECLARE @bSapphire    INT = (SELECT id FROM dbo.brands WHERE slug = 'sapphire');
DECLARE @bKingston    INT = (SELECT id FROM dbo.brands WHERE slug = 'kingston');
DECLARE @bCorsair     INT = (SELECT id FROM dbo.brands WHERE slug = 'corsair');
DECLARE @bGSkill      INT = (SELECT id FROM dbo.brands WHERE slug = 'gskill');
DECLARE @bSamsung     INT = (SELECT id FROM dbo.brands WHERE slug = 'samsung');
DECLARE @bWD          INT = (SELECT id FROM dbo.brands WHERE slug = 'western-digital');
DECLARE @bSeagate     INT = (SELECT id FROM dbo.brands WHERE slug = 'seagate');
DECLARE @bCM          INT = (SELECT id FROM dbo.brands WHERE slug = 'cooler-master');
DECLARE @bSeasonic    INT = (SELECT id FROM dbo.brands WHERE slug = 'seasonic');
DECLARE @bNZXT        INT = (SELECT id FROM dbo.brands WHERE slug = 'nzxt');
DECLARE @bDeepCool    INT = (SELECT id FROM dbo.brands WHERE slug = 'deepcool');
DECLARE @bThermalright INT = (SELECT id FROM dbo.brands WHERE slug = 'thermalright');
DECLARE @bTG          INT = (SELECT id FROM dbo.brands WHERE slug = 'thermal-grizzly');

MERGE dbo.products AS target
USING (VALUES
    -- === 4 CPU ===
    ('CPU-INT-13400F', N'Intel Core i5-13400F (Up to 4.6GHz, 10 Nhân 16 Luồng)', 'intel-core-i5-13400f', @catCPU, @bIntel, 5690000, 4890000, 25, 36,
     N'/images/products/cpu-int-13400f.jpg',
     N'LGA1700 | 10C/16T | Boost 4.6 GHz | TDP 65W',
     N'CPU Intel Core i5-13400F thế hệ 13 với kiến trúc Hybrid (6 P-Core + 4 E-Core), hiệu năng/giá xuất sắc cho PC gaming tầm trung và làm việc đa nhiệm.', 1),

    ('CPU-INT-14700K', N'Intel Core i7-14700K (Up to 5.6GHz, 20 Nhân 28 Luồng)', 'intel-core-i7-14700k', @catCPU, @bIntel, 11490000, 10490000, 15, 36,
     N'/images/products/cpu-int-14700k.jpg',
     N'LGA1700 | 20C/28T | Boost 5.6 GHz | TDP 125W',
     N'CPU Intel Core i7-14700K mở khóa ép xung, 20 nhân 28 luồng mạnh mẽ cho dựng phim 4K, render 3D và gaming FPS cao.', 1),

    ('CPU-AMD-7600', N'AMD Ryzen 5 7600 (Up to 5.1GHz, 6 Nhân 12 Luồng, AM5)', 'amd-ryzen-5-7600', @catCPU, @bAMD, 5790000, 5190000, 22, 36,
     N'/images/products/cpu-amd-7600.jpg',
     N'AM5 | 6C/12T | Boost 5.1 GHz | TDP 65W',
     N'Vi xử lý AMD Ryzen 5 7600 kiến trúc Zen 4 tiết kiệm điện, nền tảng AM5 dễ nâng cấp lâu dài, hỗ trợ RAM DDR5 và PCIe 5.0.', 0),

    ('CPU-AMD-7800X3D', N'AMD Ryzen 7 7800X3D (Up to 5.0GHz, 96MB L3 Cache, AM5)', 'amd-ryzen-7-7800x3d', @catCPU, @bAMD, 11990000, 10990000, 12, 36,
     N'/images/products/cpu-amd-7800x3d.jpg',
     N'AM5 | 8C/16T | 96MB 3D V-Cache | TDP 120W',
     N'Ông vua CPU gaming với công nghệ AMD 3D V-Cache 96MB, tối ưu vượt trội khung hình trong các tựa game AAA và eSports.', 1),

    -- === 4 GPU ===
    ('GPU-ASU-4060D', N'ASUS Dual GeForce RTX 4060 OC Edition 8GB GDDR6', 'asus-dual-rtx-4060-oc-8gb', @catGPU, @bASUS, 8990000, 8190000, 20, 36,
     N'/images/products/gpu-asu-4060d.jpg',
     N'8GB GDDR6 | TDP 115W | PSU 550W | Dài 227mm',
     N'Card đồ họa kiến trúc Ada Lovelace hỗ trợ DLSS 3 và Frame Generation, mát mẻ, tiết kiệm điện, lý tưởng cho gaming Full HD.', 1),

    ('GPU-MSI-4070SV', N'MSI GeForce RTX 4070 Super Ventus 2X OC 12GB GDDR6X', 'msi-rtx-4070-super-ventus-2x-12gb', @catGPU, @bMSI, 17990000, 16890000, 14, 36,
     N'/images/products/gpu-msi-4070sv.jpg',
     N'12GB GDDR6X | TDP 220W | PSU 650W | Dài 242mm',
     N'Sức mạnh đồ họa 2K QHD vượt trội với 12GB GDDR6X, thiết kế 2 quạt nhỏ gọn dễ lắp nhiều loại vỏ case.', 1),

    ('GPU-GIG-4080SG', N'Gigabyte GeForce RTX 4080 Super Gaming OC 16GB GDDR6X', 'gigabyte-rtx-4080-super-gaming-oc-16gb', @catGPU, @bGigabyte, 31990000, 29990000, 6, 36,
     N'/images/products/gpu-gig-4080sg.jpg',
     N'16GB GDDR6X | TDP 320W | PSU 850W | Dài 342mm',
     N'Card đồ họa cao cấp chiến mượt game 4K Ray Tracing và tăng tốc AI/render 3D với hệ thống tản nhiệt 3 quạt Windforce.', 1),

    ('GPU-SAP-7700XT', N'Sapphire Pulse AMD Radeon RX 7700 XT 12GB GDDR6', 'sapphire-pulse-rx-7700-xt-12gb', @catGPU, @bSapphire, 12990000, 11890000, 11, 36,
     N'/images/products/gpu-sap-7700xt.jpg',
     N'12GB GDDR6 | TDP 245W | PSU 700W | Dài 280mm',
     N'Card đồ họa AMD RDNA 3 với 12GB VRAM băng thông rộng, hiệu năng thuần 2K ấn tượng trong tầm giá.', 0),

    -- === 4 MAINBOARD ===
    ('MB-ASU-B760MD4', N'ASUS TUF Gaming B760M-Plus WiFi D4 (LGA1700, DDR4, mATX)', 'asus-tuf-b760m-plus-wifi-d4', @catMB, @bASUS, 4490000, 3990000, 18, 36,
     N'/images/products/mb-asu-b760md4.jpg',
     N'LGA1700 | B760 | DDR4 | Micro-ATX | WiFi 6',
     N'Bo mạch chủ chuẩn quân đội TUF Gaming với dàn VRM 12+1 phase bền bỉ, WiFi 6 tích hợp, tối ưu chi phí dùng RAM DDR4.', 1),

    ('MB-MSI-Z790AM', N'MSI PRO Z790-A Max WiFi (LGA1700, DDR5, ATX)', 'msi-pro-z790-a-max-wifi', @catMB, @bMSI, 6990000, 6490000, 10, 36,
     N'/images/products/mb-msi-z790am.jpg',
     N'LGA1700 | Z790 | DDR5 | ATX | 4x M.2 | WiFi 7',
     N'Mainboard chipset Z790 hỗ trợ ép xung CPU Intel Gen 13/14, 4 khe M.2 NVMe và kết nối mạng WiFi 7 tốc độ cao.', 0),

    ('MB-GIG-B650MA', N'Gigabyte B650M AORUS Elite AX (AM5, DDR5, mATX)', 'gigabyte-b650m-aorus-elite-ax', @catMB, @bGigabyte, 5290000, 4790000, 16, 36,
     N'/images/products/mb-gig-b650ma.jpg',
     N'AM5 | B650 | DDR5 | Micro-ATX | WiFi 6E',
     N'Bo mạch chủ AM5 quốc dân với tản nhiệt VRM lớn, hỗ trợ đầy đủ AMD Ryzen 7000/9000 và RAM DDR5 EXPO.', 1),

    ('MB-ASU-B650EF', N'ASUS ROG Strix B650E-F Gaming WiFi (AM5, DDR5, ATX)', 'asus-rog-strix-b650e-f-wifi', @catMB, @bASUS, 7890000, 7290000, 9, 36,
     N'/images/products/mb-asu-b650ef.jpg',
     N'AM5 | B650E | DDR5 | ATX | PCIe 5.0 | WiFi 6E',
     N'Mainboard ROG Strix cao cấp hỗ trợ PCIe 5.0 cho cả khe VGA và khe M.2, âm thanh SupremeFX chất lượng cao.', 0),

    -- === 3 RAM ===
    ('RAM-KIN-16D4', N'Kingston Fury Beast 16GB (2x8GB) DDR4 3200MHz CL16', 'kingston-fury-beast-16gb-ddr4-3200', @catRAM, @bKingston, 1250000, 1090000, 40, 36,
     N'/images/products/ram-kin-16d4.jpg',
     N'DDR4 | 16GB (2x8GB) | Bus 3200 MHz | CL16',
     N'Bộ kit RAM Dual Channel ổn định, tản nhiệt nhôm thấp tương thích mọi tản nhiệt khí, hỗ trợ Intel XMP.', 0),

    ('RAM-COR-32D5', N'Corsair Vengeance 32GB (2x16GB) DDR5 5600MHz CL36', 'corsair-vengeance-32gb-ddr5-5600', @catRAM, @bCorsair, 2990000, 2690000, 30, 36,
     N'/images/products/ram-cor-32d5.jpg',
     N'DDR5 | 32GB (2x16GB) | Bus 5600 MHz | CL36',
     N'Bộ nhớ DDR5 dung lượng 32GB đáp ứng tốt lập trình, đồ họa và gaming hiện đại, tản nhiệt nhôm tối giản.', 1),

    ('RAM-GSK-32D5N', N'G.Skill Trident Z5 Neo RGB 32GB (2x16GB) DDR5 6000MHz CL30', 'gskill-trident-z5-neo-rgb-32gb-ddr5-6000', @catRAM, @bGSkill, 3690000, 3390000, 18, 36,
     N'/images/products/ram-gsk-32d5n.jpg',
     N'DDR5 | 32GB (2x16GB) | Bus 6000 MHz | CL30 | EXPO',
     N'Kit RAM DDR5 độ trễ thấp CL30 tối ưu hoàn hảo cho CPU AMD Ryzen 7000, tích hợp LED RGB rực rỡ.', 1),

    -- === 3 SSD ===
    ('SSD-SAM-980P1T', N'Samsung 980 PRO 1TB NVMe M.2 PCIe Gen4 x4', 'samsung-980-pro-1tb-nvme', @catSSD, @bSamsung, 2690000, 2390000, 35, 60,
     N'/images/products/ssd-sam-980p1t.jpg',
     N'1TB | M.2 NVMe PCIe 4.0 | Đọc 7000 MB/s | Ghi 5000 MB/s',
     N'Ổ cứng SSD NVMe cao cấp của Samsung với bộ nhớ đệm DRAM, độ bền 600 TBW và bảo hành chính hãng 5 năm.', 1),

    ('SSD-WD-850X2T', N'WD Black SN850X 2TB NVMe M.2 PCIe Gen4 x4', 'wd-black-sn850x-2tb-nvme', @catSSD, @bWD, 4990000, 4490000, 15, 60,
     N'/images/products/ssd-wd-850x2t.jpg',
     N'2TB | M.2 NVMe PCIe 4.0 | Đọc 7300 MB/s | Ghi 6600 MB/s',
     N'SSD hiệu năng đỉnh cao cho game thủ và nhà sáng tạo nội dung cần dung lượng lớn và tốc độ tải game tức thì.', 0),

    ('SSD-KIN-NV2500', N'Kingston NV2 500GB NVMe M.2 PCIe Gen4 x4', 'kingston-nv2-500gb-nvme', @catSSD, @bKingston, 1050000, 890000, 50, 36,
     N'/images/products/ssd-kin-nv2500.jpg',
     N'500GB | M.2 NVMe PCIe 4.0 | Đọc 3500 MB/s | Ghi 2100 MB/s',
     N'Giải pháp SSD NVMe giá tốt cho bộ PC văn phòng và gaming phổ thông, khởi động Windows trong vài giây.', 0),

    -- === 2 HDD ===
    ('HDD-SEA-2TB', N'Seagate Barracuda 2TB 3.5 inch SATA III 7200RPM', 'seagate-barracuda-2tb-hdd', @catHDD, @bSeagate, 1690000, 1490000, 30, 24,
     N'/images/products/hdd-sea-2tb.jpg',
     N'2TB | SATA III 3.5 inch | 7200 RPM | Cache 256MB',
     N'Ổ cứng cơ tốc độ quay 7200 RPM đáng tin cậy cho lưu trữ dữ liệu cá nhân, ảnh RAW và thư viện game.', 0),

    ('HDD-WD-4TB', N'Western Digital Blue 4TB 3.5 inch SATA III 5400RPM', 'wd-blue-4tb-hdd', @catHDD, @bWD, 2690000, 2390000, 20, 24,
     N'/images/products/hdd-wd-4tb.jpg',
     N'4TB | SATA III 3.5 inch | 5400 RPM | Cache 256MB',
     N'Ổ cứng dung lượng lớn vận hành êm ái, mát mẻ, phù hợp lưu trữ phim ảnh, backup dữ liệu lâu dài.', 0),

    -- === 3 PSU ===
    ('PSU-CM-650B', N'Cooler Master MWE Bronze 650W V2 (80 Plus Bronze)', 'cooler-master-mwe-650w-bronze', @catPSU, @bCM, 1590000, 1390000, 28, 60,
     N'/images/products/psu-cm-650b.jpg',
     N'650W | 80 Plus Bronze | Non-Modular | ATX',
     N'Bộ nguồn 650W mạch DC-to-DC ổn định điện áp, phù hợp cấu hình tầm trung RTX 4060 / RTX 4070.', 0),

    ('PSU-COR-RM750E', N'Corsair RM750e 750W 80 Plus Gold Full Modular ATX 3.0', 'corsair-rm750e-750w-gold-atx3', @catPSU, @bCorsair, 2990000, 2690000, 20, 84,
     N'/images/products/psu-cor-rm750e.jpg',
     N'750W | 80 Plus Gold | Full Modular | ATX 3.0',
     N'Nguồn chuẩn ATX 3.0 đi kèm cáp 12VHPWR cho VGA RTX 40 series, dây rời gọn gàng và quạt vận hành cực êm.', 1),

    ('PSU-SEA-GX850', N'Seasonic Focus GX-850 850W 80 Plus Gold Full Modular ATX 3.0', 'seasonic-focus-gx-850-gold', @catPSU, @bSeasonic, 3890000, 3590000, 12, 120,
     N'/images/products/psu-sea-gx850.jpg',
     N'850W | 80 Plus Gold | Full Modular | ATX 3.0',
     N'Nguồn cao cấp tụ Nhật 100%, công suất thực 850W gánh thoải mái RTX 4080 Super, bảo hành lên tới 10 năm.', 0),

    -- === 2 CASE ===
    ('CASE-NZX-H5F', N'NZXT H5 Flow Mid Tower (Kính cường lực, ATX, Đen)', 'nzxt-h5-flow-mid-tower', @catCASE, @bNZXT, 2490000, 2190000, 18, 24,
     N'/images/products/case-nzx-h5f.jpg',
     N'ATX / mATX / ITX | Max GPU 365mm | Max Cooler 165mm',
     N'Vỏ case Mid Tower mặt lưới thoáng khí cùng quạt hướng gió trực tiếp làm mát GPU, đi dây cực kỳ dễ dàng.', 1),

    ('CASE-DC-CH370', N'DeepCool CH370 Micro-ATX (Kính cường lực, Đen)', 'deepcool-ch370-matx', @catCASE, @bDeepCool, 1390000, 1190000, 24, 12,
     N'/images/products/case-dc-ch370.jpg',
     N'Micro-ATX / Mini-ITX | Max GPU 320mm | Max Cooler 165mm',
     N'Vỏ case nhỏ gọn cho mainboard Micro-ATX, hỗ trợ giá đỡ VGA tích hợp và móc treo tai nghe tiện lợi.', 0),

    -- === 3 COOLER ===
    ('CLR-DC-AK400D', N'DeepCool AK400 Digital (Tản khí, Màn hình hiển thị nhiệt độ)', 'deepcool-ak400-digital', @catCOOLER, @bDeepCool, 1050000, 890000, 32, 36,
     N'/images/products/clr-dc-ak400d.jpg',
     N'Tản khí | LGA1700 / AM5 / AM4 | Cao 156mm | TDP 220W',
     N'Tản nhiệt khí 4 ống đồng kèm màn hình LED hiển thị nhiệt độ CPU thời gian thực, rất đẹp và hiệu quả cho i5/Ryzen 5.', 0),

    ('CLR-TR-PA120SE', N'Thermalright Peerless Assassin 120 SE (Tản khí tháp đôi)', 'thermalright-peerless-assassin-120-se', @catCOOLER, @bThermalright, 1090000, 950000, 26, 24,
     N'/images/products/clr-tr-pa120se.jpg',
     N'Tản khí tháp đôi | LGA1700 / AM5 / AM4 | Cao 155mm | TDP 260W',
     N'Tản nhiệt khí 2 tháp 6 ống đồng hiệu năng ngang tản cao cấp, giải nhiệt tốt cho Ryzen 7 7800X3D và Core i7.', 1),

    ('CLR-NZX-K240', N'NZXT Kraken 240 AIO Liquid Cooler (Màn hình LCD)', 'nzxt-kraken-240-aio', @catCOOLER, @bNZXT, 3790000, 3490000, 12, 72,
     N'/images/products/clr-nzx-k240.jpg',
     N'Tản nước AIO 240mm | LGA1700 / AM5 / AM4 | TDP 300W',
     N'Tản nhiệt nước AIO 240mm bơm Asetek thế hệ 7 kết hợp màn hình LCD 1.54 inch tùy biến hiển thị thông số hệ thống.', 0),

    -- === 2 ACCESSORY ===
    ('ACC-TG-KRYO1G', N'Keo tản nhiệt Thermal Grizzly Kryonaut 1g (12.5 W/mK)', 'thermal-grizzly-kryonaut-1g', @catACC, @bTG, 220000, 185000, 80, 12,
     N'/images/products/acc-tg-kryo1g.jpg',
     N'Keo tản nhiệt | 12.5 W/mK | Không dẫn điện | 1g',
     N'Keo tản nhiệt cao cấp sản xuất tại Đức, không khô ở nhiệt độ cao, giảm nhiệt CPU/GPU rõ rệt.', 0),

    ('ACC-COR-AR120', N'Bộ 3 Quạt Case Corsair AR120 RGB 120mm PWM', 'corsair-ar120-rgb-triple-pack', @catACC, @bCorsair, 1190000, 990000, 35, 24,
     N'/images/products/acc-cor-ar120.jpg',
     N'3x Fan 120mm | PWM 1850 RPM | ARGB 5V | 27.3 dBA',
     N'Bộ 3 quạt case 120mm hỗ trợ đồng bộ LED ARGB trực tiếp qua bo mạch chủ, lưu lượng gió mạnh và êm.', 0)
) AS src(sku, name, slug, category_id, brand_id, original_price, price, stock_quantity, warranty_months, thumbnail_url, short_specs, description, is_featured)
ON target.sku = src.sku
WHEN NOT MATCHED THEN
    INSERT (sku, name, slug, category_id, brand_id, original_price, price, stock_quantity, warranty_months, thumbnail_url, short_specs, description, is_featured, is_active)
    VALUES (src.sku, src.name, src.slug, src.category_id, src.brand_id, src.original_price, src.price, src.stock_quantity, src.warranty_months, src.thumbnail_url, src.short_specs, src.description, src.is_featured, 1);
GO

-- 4.5. PRODUCT_IMAGES (Anh chinh cho tung san pham)
INSERT INTO dbo.product_images (product_id, image_url, is_primary, sort_order)
SELECT p.id, p.thumbnail_url, 1, 1
FROM dbo.products p
WHERE p.thumbnail_url IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM dbo.product_images pi WHERE pi.product_id = p.id AND pi.is_primary = 1
  );
GO

-- 4.6. PRODUCT_SPECIFICATIONS (Thong so chuan hoa spec_key & spec_unit cho toan bo 30 san pham)
;WITH SpecSeed(sku, spec_key, spec_name, spec_value, spec_unit, spec_group, is_filterable, sort_order) AS (
    -- CPU: Intel Core i5-13400F
    SELECT 'CPU-INT-13400F', 'socket',        N'Socket',              N'LGA1700',      NULL,  N'Tương thích', 1, 1 UNION ALL
    SELECT 'CPU-INT-13400F', 'cores_threads', N'Số nhân / Số luồng',  N'10 / 16',      NULL,  N'Hiệu năng',   0, 2 UNION ALL
    SELECT 'CPU-INT-13400F', 'boost_clock',   N'Xung nhịp tối đa',    N'4.6',          N'GHz',N'Hiệu năng',   0, 3 UNION ALL
    SELECT 'CPU-INT-13400F', 'tdp_watt',      N'Công suất tiêu thụ',  N'65',           N'W',  N'Tương thích', 0, 4 UNION ALL
    SELECT 'CPU-INT-13400F', 'ram_type',      N'Chuẩn RAM hỗ trợ',    N'DDR4, DDR5',   NULL,  N'Tương thích', 1, 5 UNION ALL

    -- CPU: Intel Core i7-14700K
    SELECT 'CPU-INT-14700K', 'socket',        N'Socket',              N'LGA1700',      NULL,  N'Tương thích', 1, 1 UNION ALL
    SELECT 'CPU-INT-14700K', 'cores_threads', N'Số nhân / Số luồng',  N'20 / 28',      NULL,  N'Hiệu năng',   0, 2 UNION ALL
    SELECT 'CPU-INT-14700K', 'boost_clock',   N'Xung nhịp tối đa',    N'5.6',          N'GHz',N'Hiệu năng',   0, 3 UNION ALL
    SELECT 'CPU-INT-14700K', 'tdp_watt',      N'Công suất tiêu thụ',  N'125',          N'W',  N'Tương thích', 0, 4 UNION ALL
    SELECT 'CPU-INT-14700K', 'ram_type',      N'Chuẩn RAM hỗ trợ',    N'DDR4, DDR5',   NULL,  N'Tương thích', 1, 5 UNION ALL

    -- CPU: AMD Ryzen 5 7600
    SELECT 'CPU-AMD-7600',   'socket',        N'Socket',              N'AM5',          NULL,  N'Tương thích', 1, 1 UNION ALL
    SELECT 'CPU-AMD-7600',   'cores_threads', N'Số nhân / Số luồng',  N'6 / 12',       NULL,  N'Hiệu năng',   0, 2 UNION ALL
    SELECT 'CPU-AMD-7600',   'boost_clock',   N'Xung nhịp tối đa',    N'5.1',          N'GHz',N'Hiệu năng',   0, 3 UNION ALL
    SELECT 'CPU-AMD-7600',   'tdp_watt',      N'Công suất tiêu thụ',  N'65',           N'W',  N'Tương thích', 0, 4 UNION ALL
    SELECT 'CPU-AMD-7600',   'ram_type',      N'Chuẩn RAM hỗ trợ',    N'DDR5',         NULL,  N'Tương thích', 1, 5 UNION ALL

    -- CPU: AMD Ryzen 7 7800X3D
    SELECT 'CPU-AMD-7800X3D','socket',        N'Socket',              N'AM5',          NULL,  N'Tương thích', 1, 1 UNION ALL
    SELECT 'CPU-AMD-7800X3D','cores_threads', N'Số nhân / Số luồng',  N'8 / 16',       NULL,  N'Hiệu năng',   0, 2 UNION ALL
    SELECT 'CPU-AMD-7800X3D','boost_clock',   N'Xung nhịp tối đa',    N'5.0',          N'GHz',N'Hiệu năng',   0, 3 UNION ALL
    SELECT 'CPU-AMD-7800X3D','tdp_watt',      N'Công suất tiêu thụ',  N'120',          N'W',  N'Tương thích', 0, 4 UNION ALL
    SELECT 'CPU-AMD-7800X3D','ram_type',      N'Chuẩn RAM hỗ trợ',    N'DDR5',         NULL,  N'Tương thích', 1, 5 UNION ALL

    -- GPU: ASUS RTX 4060
    SELECT 'GPU-ASU-4060D',  'vram',                N'Dung lượng VRAM',     N'8',      N'GB', N'Hiệu năng',   1, 1 UNION ALL
    SELECT 'GPU-ASU-4060D',  'vram_type',           N'Chuẩn bộ nhớ',        N'GDDR6',  NULL,  N'Hiệu năng',   0, 2 UNION ALL
    SELECT 'GPU-ASU-4060D',  'tdp_watt',            N'Công suất tiêu thụ',  N'115',    N'W',  N'Tương thích', 0, 3 UNION ALL
    SELECT 'GPU-ASU-4060D',  'recommended_psu_watt',N'Nguồn khuyến nghị',   N'550',    N'W',  N'Tương thích', 0, 4 UNION ALL
    SELECT 'GPU-ASU-4060D',  'gpu_length_mm',       N'Chiều dài card',      N'227',    N'mm', N'Kích thước',  0, 5 UNION ALL

    -- GPU: MSI RTX 4070 Super
    SELECT 'GPU-MSI-4070SV', 'vram',                N'Dung lượng VRAM',     N'12',     N'GB', N'Hiệu năng',   1, 1 UNION ALL
    SELECT 'GPU-MSI-4070SV', 'vram_type',           N'Chuẩn bộ nhớ',        N'GDDR6X', NULL,  N'Hiệu năng',   0, 2 UNION ALL
    SELECT 'GPU-MSI-4070SV', 'tdp_watt',            N'Công suất tiêu thụ',  N'220',    N'W',  N'Tương thích', 0, 3 UNION ALL
    SELECT 'GPU-MSI-4070SV', 'recommended_psu_watt',N'Nguồn khuyến nghị',   N'650',    N'W',  N'Tương thích', 0, 4 UNION ALL
    SELECT 'GPU-MSI-4070SV', 'gpu_length_mm',       N'Chiều dài card',      N'242',    N'mm', N'Kích thước',  0, 5 UNION ALL

    -- GPU: Gigabyte RTX 4080 Super
    SELECT 'GPU-GIG-4080SG', 'vram',                N'Dung lượng VRAM',     N'16',     N'GB', N'Hiệu năng',   1, 1 UNION ALL
    SELECT 'GPU-GIG-4080SG', 'vram_type',           N'Chuẩn bộ nhớ',        N'GDDR6X', NULL,  N'Hiệu năng',   0, 2 UNION ALL
    SELECT 'GPU-GIG-4080SG', 'tdp_watt',            N'Công suất tiêu thụ',  N'320',    N'W',  N'Tương thích', 0, 3 UNION ALL
    SELECT 'GPU-GIG-4080SG', 'recommended_psu_watt',N'Nguồn khuyến nghị',   N'850',    N'W',  N'Tương thích', 0, 4 UNION ALL
    SELECT 'GPU-GIG-4080SG', 'gpu_length_mm',       N'Chiều dài card',      N'342',    N'mm', N'Kích thước',  0, 5 UNION ALL

    -- GPU: Sapphire RX 7700 XT
    SELECT 'GPU-SAP-7700XT', 'vram',                N'Dung lượng VRAM',     N'12',     N'GB', N'Hiệu năng',   1, 1 UNION ALL
    SELECT 'GPU-SAP-7700XT', 'vram_type',           N'Chuẩn bộ nhớ',        N'GDDR6',  NULL,  N'Hiệu năng',   0, 2 UNION ALL
    SELECT 'GPU-SAP-7700XT', 'tdp_watt',            N'Công suất tiêu thụ',  N'245',    N'W',  N'Tương thích', 0, 3 UNION ALL
    SELECT 'GPU-SAP-7700XT', 'recommended_psu_watt',N'Nguồn khuyến nghị',   N'700',    N'W',  N'Tương thích', 0, 4 UNION ALL
    SELECT 'GPU-SAP-7700XT', 'gpu_length_mm',       N'Chiều dài card',      N'280',    N'mm', N'Kích thước',  0, 5 UNION ALL

    -- MAINBOARD: ASUS TUF B760M D4
    SELECT 'MB-ASU-B760MD4', 'socket',      N'Socket',           N'LGA1700',   NULL, N'Tương thích', 1, 1 UNION ALL
    SELECT 'MB-ASU-B760MD4', 'chipset',     N'Chipset',          N'B760',      NULL, N'Hiệu năng',   1, 2 UNION ALL
    SELECT 'MB-ASU-B760MD4', 'ram_type',    N'Chuẩn RAM hỗ trợ', N'DDR4',      NULL, N'Tương thích', 1, 3 UNION ALL
    SELECT 'MB-ASU-B760MD4', 'form_factor', N'Kích thước chuẩn', N'Micro-ATX', NULL, N'Tương thích', 1, 4 UNION ALL
    SELECT 'MB-ASU-B760MD4', 'm2_slots',    N'Số khe M.2 NVMe',  N'2',         NULL, N'Kết nối',     0, 5 UNION ALL

    -- MAINBOARD: MSI PRO Z790-A Max WiFi
    SELECT 'MB-MSI-Z790AM',  'socket',      N'Socket',           N'LGA1700',   NULL, N'Tương thích', 1, 1 UNION ALL
    SELECT 'MB-MSI-Z790AM',  'chipset',     N'Chipset',          N'Z790',      NULL, N'Hiệu năng',   1, 2 UNION ALL
    SELECT 'MB-MSI-Z790AM',  'ram_type',    N'Chuẩn RAM hỗ trợ', N'DDR5',      NULL, N'Tương thích', 1, 3 UNION ALL
    SELECT 'MB-MSI-Z790AM',  'form_factor', N'Kích thước chuẩn', N'ATX',       NULL, N'Tương thích', 1, 4 UNION ALL
    SELECT 'MB-MSI-Z790AM',  'm2_slots',    N'Số khe M.2 NVMe',  N'4',         NULL, N'Kết nối',     0, 5 UNION ALL

    -- MAINBOARD: Gigabyte B650M AORUS Elite AX
    SELECT 'MB-GIG-B650MA',  'socket',      N'Socket',           N'AM5',       NULL, N'Tương thích', 1, 1 UNION ALL
    SELECT 'MB-GIG-B650MA',  'chipset',     N'Chipset',          N'B650',      NULL, N'Hiệu năng',   1, 2 UNION ALL
    SELECT 'MB-GIG-B650MA',  'ram_type',    N'Chuẩn RAM hỗ trợ', N'DDR5',      NULL, N'Tương thích', 1, 3 UNION ALL
    SELECT 'MB-GIG-B650MA',  'form_factor', N'Kích thước chuẩn', N'Micro-ATX', NULL, N'Tương thích', 1, 4 UNION ALL
    SELECT 'MB-GIG-B650MA',  'm2_slots',    N'Số khe M.2 NVMe',  N'2',         NULL, N'Kết nối',     0, 5 UNION ALL

    -- MAINBOARD: ASUS ROG Strix B650E-F
    SELECT 'MB-ASU-B650EF',  'socket',      N'Socket',           N'AM5',       NULL, N'Tương thích', 1, 1 UNION ALL
    SELECT 'MB-ASU-B650EF',  'chipset',     N'Chipset',          N'B650E',     NULL, N'Hiệu năng',   1, 2 UNION ALL
    SELECT 'MB-ASU-B650EF',  'ram_type',    N'Chuẩn RAM hỗ trợ', N'DDR5',      NULL, N'Tương thích', 1, 3 UNION ALL
    SELECT 'MB-ASU-B650EF',  'form_factor', N'Kích thước chuẩn', N'ATX',       NULL, N'Tương thích', 1, 4 UNION ALL
    SELECT 'MB-ASU-B650EF',  'm2_slots',    N'Số khe M.2 NVMe',  N'3',         NULL, N'Kết nối',     0, 5 UNION ALL

    -- RAM: Kingston 16GB DDR4
    SELECT 'RAM-KIN-16D4',   'ram_type',    N'Chuẩn RAM',        N'DDR4',      NULL,  N'Tương thích', 1, 1 UNION ALL
    SELECT 'RAM-KIN-16D4',   'capacity_gb', N'Dung lượng',       N'16',        N'GB', N'Hiệu năng',   1, 2 UNION ALL
    SELECT 'RAM-KIN-16D4',   'ram_bus',     N'Tốc độ Bus',       N'3200',      N'MHz',N'Hiệu năng',   1, 3 UNION ALL
    SELECT 'RAM-KIN-16D4',   'cas_latency', N'Độ trễ CAS',       N'CL16',      NULL,  N'Hiệu năng',   0, 4 UNION ALL

    -- RAM: Corsair 32GB DDR5
    SELECT 'RAM-COR-32D5',   'ram_type',    N'Chuẩn RAM',        N'DDR5',      NULL,  N'Tương thích', 1, 1 UNION ALL
    SELECT 'RAM-COR-32D5',   'capacity_gb', N'Dung lượng',       N'32',        N'GB', N'Hiệu năng',   1, 2 UNION ALL
    SELECT 'RAM-COR-32D5',   'ram_bus',     N'Tốc độ Bus',       N'5600',      N'MHz',N'Hiệu năng',   1, 3 UNION ALL
    SELECT 'RAM-COR-32D5',   'cas_latency', N'Độ trễ CAS',       N'CL36',      NULL,  N'Hiệu năng',   0, 4 UNION ALL

    -- RAM: G.Skill 32GB DDR5 6000
    SELECT 'RAM-GSK-32D5N',  'ram_type',    N'Chuẩn RAM',        N'DDR5',      NULL,  N'Tương thích', 1, 1 UNION ALL
    SELECT 'RAM-GSK-32D5N',  'capacity_gb', N'Dung lượng',       N'32',        N'GB', N'Hiệu năng',   1, 2 UNION ALL
    SELECT 'RAM-GSK-32D5N',  'ram_bus',     N'Tốc độ Bus',       N'6000',      N'MHz',N'Hiệu năng',   1, 3 UNION ALL
    SELECT 'RAM-GSK-32D5N',  'cas_latency', N'Độ trễ CAS',       N'CL30',      NULL,  N'Hiệu năng',   0, 4 UNION ALL

    -- SSD: Samsung 980 PRO 1TB
    SELECT 'SSD-SAM-980P1T', 'capacity_gb', N'Dung lượng',       N'1000',      N'GB',   N'Lưu trữ',   1, 1 UNION ALL
    SELECT 'SSD-SAM-980P1T', 'interface',   N'Chuẩn giao tiếp',  N'M.2 NVMe PCIe 4.0', NULL, N'Tương thích', 1, 2 UNION ALL
    SELECT 'SSD-SAM-980P1T', 'read_speed',  N'Tốc độ đọc tối đa',N'7000',      N'MB/s', N'Hiệu năng', 0, 3 UNION ALL
    SELECT 'SSD-SAM-980P1T', 'write_speed', N'Tốc độ ghi tối đa',N'5000',      N'MB/s', N'Hiệu năng', 0, 4 UNION ALL

    -- SSD: WD Black SN850X 2TB
    SELECT 'SSD-WD-850X2T',  'capacity_gb', N'Dung lượng',       N'2000',      N'GB',   N'Lưu trữ',   1, 1 UNION ALL
    SELECT 'SSD-WD-850X2T',  'interface',   N'Chuẩn giao tiếp',  N'M.2 NVMe PCIe 4.0', NULL, N'Tương thích', 1, 2 UNION ALL
    SELECT 'SSD-WD-850X2T',  'read_speed',  N'Tốc độ đọc tối đa',N'7300',      N'MB/s', N'Hiệu năng', 0, 3 UNION ALL
    SELECT 'SSD-WD-850X2T',  'write_speed', N'Tốc độ ghi tối đa',N'6600',      N'MB/s', N'Hiệu năng', 0, 4 UNION ALL

    -- SSD: Kingston NV2 500GB
    SELECT 'SSD-KIN-NV2500', 'capacity_gb', N'Dung lượng',       N'500',       N'GB',   N'Lưu trữ',   1, 1 UNION ALL
    SELECT 'SSD-KIN-NV2500', 'interface',   N'Chuẩn giao tiếp',  N'M.2 NVMe PCIe 4.0', NULL, N'Tương thích', 1, 2 UNION ALL
    SELECT 'SSD-KIN-NV2500', 'read_speed',  N'Tốc độ đọc tối đa',N'3500',      N'MB/s', N'Hiệu năng', 0, 3 UNION ALL
    SELECT 'SSD-KIN-NV2500', 'write_speed', N'Tốc độ ghi tối đa',N'2100',      N'MB/s', N'Hiệu năng', 0, 4 UNION ALL

    -- HDD: Seagate 2TB
    SELECT 'HDD-SEA-2TB',    'capacity_gb', N'Dung lượng',       N'2000',      N'GB',   N'Lưu trữ',   1, 1 UNION ALL
    SELECT 'HDD-SEA-2TB',    'interface',   N'Chuẩn giao tiếp',  N'SATA III 3.5"', NULL, N'Tương thích', 1, 2 UNION ALL
    SELECT 'HDD-SEA-2TB',    'rpm',         N'Tốc độ quay',      N'7200',      N'RPM',  N'Hiệu năng', 0, 3 UNION ALL
    SELECT 'HDD-SEA-2TB',    'cache_mb',    N'Bộ nhớ đệm',       N'256',       N'MB',   N'Hiệu năng', 0, 4 UNION ALL

    -- HDD: WD Blue 4TB
    SELECT 'HDD-WD-4TB',     'capacity_gb', N'Dung lượng',       N'4000',      N'GB',   N'Lưu trữ',   1, 1 UNION ALL
    SELECT 'HDD-WD-4TB',     'interface',   N'Chuẩn giao tiếp',  N'SATA III 3.5"', NULL, N'Tương thích', 1, 2 UNION ALL
    SELECT 'HDD-WD-4TB',     'rpm',         N'Tốc độ quay',      N'5400',      N'RPM',  N'Hiệu năng', 0, 3 UNION ALL
    SELECT 'HDD-WD-4TB',     'cache_mb',    N'Bộ nhớ đệm',       N'256',       N'MB',   N'Hiệu năng', 0, 4 UNION ALL

    -- PSU: Cooler Master 650W
    SELECT 'PSU-CM-650B',    'psu_wattage',       N'Công suất thực', N'650',           N'W',  N'Tương thích', 1, 1 UNION ALL
    SELECT 'PSU-CM-650B',    'efficiency_rating', N'Chuẩn hiệu suất',N'80 Plus Bronze',NULL,  N'Hiệu năng',   1, 2 UNION ALL
    SELECT 'PSU-CM-650B',    'modular_type',      N'Kiểu dây cáp',   N'Non-Modular',   NULL,  N'Thiết kế',    0, 3 UNION ALL

    -- PSU: Corsair RM750e
    SELECT 'PSU-COR-RM750E', 'psu_wattage',       N'Công suất thực', N'750',           N'W',  N'Tương thích', 1, 1 UNION ALL
    SELECT 'PSU-COR-RM750E', 'efficiency_rating', N'Chuẩn hiệu suất',N'80 Plus Gold',  NULL,  N'Hiệu năng',   1, 2 UNION ALL
    SELECT 'PSU-COR-RM750E', 'modular_type',      N'Kiểu dây cáp',   N'Full Modular',  NULL,  N'Thiết kế',    0, 3 UNION ALL

    -- PSU: Seasonic GX-850
    SELECT 'PSU-SEA-GX850',  'psu_wattage',       N'Công suất thực', N'850',           N'W',  N'Tương thích', 1, 1 UNION ALL
    SELECT 'PSU-SEA-GX850',  'efficiency_rating', N'Chuẩn hiệu suất',N'80 Plus Gold',  NULL,  N'Hiệu năng',   1, 2 UNION ALL
    SELECT 'PSU-SEA-GX850',  'modular_type',      N'Kiểu dây cáp',   N'Full Modular',  NULL,  N'Thiết kế',    0, 3 UNION ALL

    -- CASE: NZXT H5 Flow
    SELECT 'CASE-NZX-H5F',   'supported_form_factors', N'Mainboard hỗ trợ',     N'ATX, Micro-ATX, Mini-ITX', NULL,  N'Tương thích', 1, 1 UNION ALL
    SELECT 'CASE-NZX-H5F',   'max_gpu_length_mm',      N'Chiều dài GPU tối đa', N'365',                      N'mm', N'Kích thước',  0, 2 UNION ALL
    SELECT 'CASE-NZX-H5F',   'max_cooler_height_mm',   N'Chiều cao tản khí max',N'165',                      N'mm', N'Kích thước',  0, 3 UNION ALL

    -- CASE: DeepCool CH370
    SELECT 'CASE-DC-CH370',  'supported_form_factors', N'Mainboard hỗ trợ',     N'Micro-ATX, Mini-ITX',      NULL,  N'Tương thích', 1, 1 UNION ALL
    SELECT 'CASE-DC-CH370',  'max_gpu_length_mm',      N'Chiều dài GPU tối đa', N'320',                      N'mm', N'Kích thước',  0, 2 UNION ALL
    SELECT 'CASE-DC-CH370',  'max_cooler_height_mm',   N'Chiều cao tản khí max',N'165',                      N'mm', N'Kích thước',  0, 3 UNION ALL

    -- COOLER: DeepCool AK400 Digital
    SELECT 'CLR-DC-AK400D',  'cooler_type',       N'Loại tản nhiệt',   N'Tản nhiệt khí',     NULL,  N'Thiết kế',    1, 1 UNION ALL
    SELECT 'CLR-DC-AK400D',  'supported_sockets', N'Socket hỗ trợ',    N'LGA1700, AM5, AM4', NULL,  N'Tương thích', 1, 2 UNION ALL
    SELECT 'CLR-DC-AK400D',  'cooler_height_mm',  N'Chiều cao tản',    N'156',               N'mm', N'Kích thước',  0, 3 UNION ALL
    SELECT 'CLR-DC-AK400D',  'tdp_support_watt',  N'TDP hỗ trợ tối đa',N'220',               N'W',  N'Hiệu năng',   0, 4 UNION ALL

    -- COOLER: Thermalright Peerless Assassin 120 SE
    SELECT 'CLR-TR-PA120SE', 'cooler_type',       N'Loại tản nhiệt',   N'Tản khí tháp đôi',  NULL,  N'Thiết kế',    1, 1 UNION ALL
    SELECT 'CLR-TR-PA120SE', 'supported_sockets', N'Socket hỗ trợ',    N'LGA1700, AM5, AM4', NULL,  N'Tương thích', 1, 2 UNION ALL
    SELECT 'CLR-TR-PA120SE', 'cooler_height_mm',  N'Chiều cao tản',    N'155',               N'mm', N'Kích thước',  0, 3 UNION ALL
    SELECT 'CLR-TR-PA120SE', 'tdp_support_watt',  N'TDP hỗ trợ tối đa',N'260',               N'W',  N'Hiệu năng',   0, 4 UNION ALL

    -- COOLER: NZXT Kraken 240 AIO
    SELECT 'CLR-NZX-K240',   'cooler_type',       N'Loại tản nhiệt',   N'Tản nước AIO',      NULL,  N'Thiết kế',    1, 1 UNION ALL
    SELECT 'CLR-NZX-K240',   'supported_sockets', N'Socket hỗ trợ',    N'LGA1700, AM5, AM4', NULL,  N'Tương thích', 1, 2 UNION ALL
    SELECT 'CLR-NZX-K240',   'radiator_size_mm',  N'Kích thước Rad',   N'240',               N'mm', N'Kích thước',  0, 3 UNION ALL
    SELECT 'CLR-NZX-K240',   'tdp_support_watt',  N'TDP hỗ trợ tối đa',N'300',               N'W',  N'Hiệu năng',   0, 4 UNION ALL

    -- ACCESSORY: Thermal Grizzly Kryonaut 1g
    SELECT 'ACC-TG-KRYO1G',  'thermal_conductivity', N'Độ dẫn nhiệt',  N'12.5',  N'W/mK', N'Hiệu năng', 0, 1 UNION ALL
    SELECT 'ACC-TG-KRYO1G',  'weight_g',             N'Khối lượng',    N'1',     N'g',    N'Thông số',  0, 2 UNION ALL

    -- ACCESSORY: Corsair AR120 RGB
    SELECT 'ACC-COR-AR120',  'fan_size_mm',          N'Kích thước quạt', N'120', N'mm',   N'Kích thước',0, 1 UNION ALL
    SELECT 'ACC-COR-AR120',  'fan_speed_rpm',        N'Tốc độ tối đa',   N'1850',N'RPM',  N'Hiệu năng', 0, 2 UNION ALL
    SELECT 'ACC-COR-AR120',  'noise_level_dba',      N'Độ ồn tối đa',    N'27.3',N'dBA',  N'Hiệu năng', 0, 3
)
INSERT INTO dbo.product_specifications (product_id, spec_key, spec_name, spec_value, spec_unit, spec_group, is_filterable, sort_order)
SELECT p.id, s.spec_key, s.spec_name, s.spec_value, s.spec_unit, s.spec_group, s.is_filterable, s.sort_order
FROM SpecSeed s
JOIN dbo.products p ON p.sku = s.sku
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.product_specifications ps
    WHERE ps.product_id = p.id AND ps.spec_key = s.spec_key
);
GO

-- 4.7. COUPONS (3 ma giam gia mau)
MERGE dbo.coupons AS target
USING (VALUES
    ('PCGEAR10',   N'Giảm 10% tối đa 500.000đ cho đơn từ 3.000.000đ', 'PERCENT', 10.00,     3000000.00, 500000.00, 100, '2026-01-01', '2027-12-31'),
    ('BUILDPC500', N'Giảm trực tiếp 500.000đ cho đơn build PC từ 15.000.000đ', 'FIXED', 500000.00, 15000000.00, 500000.00, 50,  '2026-01-01', '2027-12-31'),
    ('WELCOME100', N'Giảm 100.000đ cho khách hàng mới đơn từ 1.000.000đ',      'FIXED', 100000.00, 1000000.00,  100000.00, 200, '2026-01-01', '2027-12-31')
) AS src(code, description, discount_type, discount_value, min_order_amount, max_discount_amount, usage_limit, start_date, end_date)
ON target.code = src.code
WHEN NOT MATCHED THEN
    INSERT (code, description, discount_type, discount_value, min_order_amount, max_discount_amount, usage_limit, used_count, start_date, end_date, is_active)
    VALUES (src.code, src.description, src.discount_type, src.discount_value, src.min_order_amount, src.max_discount_amount, src.usage_limit, 0, src.start_date, src.end_date, 1);
GO

-- 4.8. PC_BUILDS & PC_BUILD_ITEMS (1 cau hinh PC mau)
DECLARE @u1 INT = (SELECT id FROM dbo.users WHERE email = 'khach1@pcgear.vn');
IF @u1 IS NOT NULL AND NOT EXISTS (SELECT 1 FROM dbo.pc_builds WHERE user_id = @u1 AND name = N'PC Gaming 2K RTX 4070 Super')
BEGIN
    INSERT INTO dbo.pc_builds (user_id, name, purpose, total_price, estimated_wattage)
    VALUES (@u1, N'PC Gaming 2K RTX 4070 Super', N'Gaming 2K', 0, 425);

    DECLARE @buildId INT = SCOPE_IDENTITY();

    INSERT INTO dbo.pc_build_items (build_id, slot_type, product_id, quantity)
    SELECT @buildId, slot_type, p.id, 1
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
    JOIN dbo.products p ON p.sku = items.sku;

    UPDATE dbo.pc_builds
    SET total_price = (
        SELECT SUM(p.price * i.quantity)
        FROM dbo.pc_build_items i
        JOIN dbo.products p ON p.id = i.product_id
        WHERE i.build_id = @buildId
    )
    WHERE id = @buildId;
END
GO

-- 4.9. ORDERS, ORDER_DETAILS, TRANSACTION_HISTORIES, REVIEWS (Du lieu giao dich thang hien tai cho Dashboard)
DECLARE @u1 INT = (SELECT id FROM dbo.users WHERE email = 'khach1@pcgear.vn');
DECLARE @u2 INT = (SELECT id FROM dbo.users WHERE email = 'khach2@pcgear.vn');
DECLARE @u3 INT = (SELECT id FROM dbo.users WHERE email = 'khach3@pcgear.vn');
DECLARE @now DATETIME2 = SYSDATETIME();

-- Don hang 1: PAID + DELIVERED (VietQR) - Cach day 10 ngay
IF NOT EXISTS (SELECT 1 FROM dbo.orders WHERE order_code = 'PCG-2026-0001')
BEGIN
    DECLARE @p1 INT = (SELECT id FROM dbo.products WHERE sku = 'CPU-INT-13400F');
    DECLARE @p2 INT = (SELECT id FROM dbo.products WHERE sku = 'MB-ASU-B760MD4');
    DECLARE @p3 INT = (SELECT id FROM dbo.products WHERE sku = 'RAM-KIN-16D4');
    DECLARE @d1 DATETIME2 = DATEADD(DAY, -10, @now);

    INSERT INTO dbo.orders (user_id, order_code, receiver_name, receiver_phone, shipping_address, note, subtotal_price, discount_amount, final_price, payment_method, payment_status, shipping_status, paid_at, created_at, updated_at)
    VALUES (@u1, 'PCG-2026-0001', N'Nguyễn Minh Khoa', '0902111222', N'45 Lê Lợi, Quận 1, TP.HCM', N'Giao giờ hành chính', 9970000, 0, 9970000, 'BANK_TRANSFER', 'PAID', 'DELIVERED', @d1, @d1, @d1);

    DECLARE @o1 INT = SCOPE_IDENTITY();
    INSERT INTO dbo.order_details (order_id, product_id, product_name_snapshot, quantity, price)
    SELECT @o1, id, name, 1, price FROM dbo.products WHERE id IN (@p1, @p2, @p3);

    INSERT INTO dbo.transaction_histories (order_id, transaction_code, payment_gateway, amount, status, paid_at, created_at)
    VALUES (@o1, 'BANK-SEED-0001', 'BANK_TRANSFER', 9970000, 'SUCCESS', @d1, @d1);

    INSERT INTO dbo.reviews (user_id, order_id, product_id, rating, comment, created_at)
    VALUES (@u1, @o1, @p1, 5, N'CPU Intel Core i5-13400F chạy rất mát, chiến game mượt và đóng gói cẩn thận!', DATEADD(DAY, -7, @now));
END

-- Don hang 2: PAID + DELIVERED (VietQR) - Cach day 6 ngay
IF NOT EXISTS (SELECT 1 FROM dbo.orders WHERE order_code = 'PCG-2026-0002')
BEGIN
    DECLARE @p4 INT = (SELECT id FROM dbo.products WHERE sku = 'GPU-ASU-4060D');
    DECLARE @p5 INT = (SELECT id FROM dbo.products WHERE sku = 'SSD-SAM-980P1T');
    DECLARE @d2 DATETIME2 = DATEADD(DAY, -6, @now);

    INSERT INTO dbo.orders (user_id, order_code, receiver_name, receiver_phone, shipping_address, note, subtotal_price, discount_amount, final_price, payment_method, payment_status, shipping_status, paid_at, created_at, updated_at)
    VALUES (@u2, 'PCG-2026-0002', N'Trần Thảo Vy', '0903333444', N'120 Nguyễn Trãi, Quận 5, TP.HCM', NULL, 10580000, 0, 10580000, 'BANK_TRANSFER', 'PAID', 'DELIVERED', @d2, @d2, @d2);

    DECLARE @o2 INT = SCOPE_IDENTITY();
    INSERT INTO dbo.order_details (order_id, product_id, product_name_snapshot, quantity, price)
    SELECT @o2, id, name, 1, price FROM dbo.products WHERE id IN (@p4, @p5);

    INSERT INTO dbo.transaction_histories (order_id, transaction_code, payment_gateway, amount, status, paid_at, created_at)
    VALUES (@o2, 'BANK-SEED-0002', 'BANK_TRANSFER', 10580000, 'SUCCESS', @d2, @d2);

    INSERT INTO dbo.reviews (user_id, order_id, product_id, rating, comment, created_at)
    VALUES (@u2, @o2, @p4, 5, N'RTX 4060 êm ru, nhiệt độ full load chỉ khoảng 63 độ, giao hàng nhanh.', DATEADD(DAY, -3, @now));
END

-- Don hang 3: PAID + DELIVERED (COD) - Cach day 4 ngay
IF NOT EXISTS (SELECT 1 FROM dbo.orders WHERE order_code = 'PCG-2026-0003')
BEGIN
    DECLARE @p6 INT = (SELECT id FROM dbo.products WHERE sku = 'CPU-AMD-7800X3D');
    DECLARE @p7 INT = (SELECT id FROM dbo.products WHERE sku = 'MB-GIG-B650MA');
    DECLARE @p8 INT = (SELECT id FROM dbo.products WHERE sku = 'RAM-GSK-32D5N');
    DECLARE @d3 DATETIME2 = DATEADD(DAY, -4, @now);

    INSERT INTO dbo.orders (user_id, order_code, receiver_name, receiver_phone, shipping_address, note, subtotal_price, discount_amount, final_price, payment_method, payment_status, shipping_status, paid_at, created_at, updated_at)
    VALUES (@u3, 'PCG-2026-0003', N'Lê Hoàng Nam', '0904555666', N'88 Hoàng Diệu 2, TP. Thủ Đức, TP.HCM', N'Gọi trước 15 phút', 19170000, 0, 19170000, 'COD', 'PAID', 'DELIVERED', @d3, @d3, @d3);

    DECLARE @o3 INT = SCOPE_IDENTITY();
    INSERT INTO dbo.order_details (order_id, product_id, product_name_snapshot, quantity, price)
    SELECT @o3, id, name, 1, price FROM dbo.products WHERE id IN (@p6, @p7, @p8);

    INSERT INTO dbo.transaction_histories (order_id, transaction_code, payment_gateway, amount, status, paid_at, created_at)
    VALUES (@o3, 'COD-TRX-0003', 'COD', 19170000, 'SUCCESS', @d3, @d3);

    INSERT INTO dbo.reviews (user_id, order_id, product_id, rating, comment, created_at)
    VALUES (@u3, @o3, @p6, 5, N'Ryzen 7 7800X3D chơi Valorant và CS2 FPS cực cao, shop tư vấn nhiệt tình.', DATEADD(DAY, -2, @now));
END

-- Don hang 4: PAID + DELIVERING (VietQR) - Cach day 2 ngay
IF NOT EXISTS (SELECT 1 FROM dbo.orders WHERE order_code = 'PCG-2026-0004')
BEGIN
    DECLARE @p9  INT = (SELECT id FROM dbo.products WHERE sku = 'GPU-MSI-4070SV');
    DECLARE @p10 INT = (SELECT id FROM dbo.products WHERE sku = 'PSU-COR-RM750E');
    DECLARE @d4  DATETIME2 = DATEADD(DAY, -2, @now);

    INSERT INTO dbo.orders (user_id, order_code, receiver_name, receiver_phone, shipping_address, note, subtotal_price, discount_amount, final_price, payment_method, payment_status, shipping_status, paid_at, created_at, updated_at)
    VALUES (@u1, 'PCG-2026-0004', N'Nguyễn Minh Khoa', '0902111222', N'45 Lê Lợi, Quận 1, TP.HCM', NULL, 19580000, 0, 19580000, 'BANK_TRANSFER', 'PAID', 'DELIVERING', @d4, @d4, @d4);

    DECLARE @o4 INT = SCOPE_IDENTITY();
    INSERT INTO dbo.order_details (order_id, product_id, product_name_snapshot, quantity, price)
    SELECT @o4, id, name, 1, price FROM dbo.products WHERE id IN (@p9, @p10);

    INSERT INTO dbo.transaction_histories (order_id, transaction_code, payment_gateway, amount, status, paid_at, created_at)
    VALUES (@o4, 'BANK-SEED-0004', 'BANK_TRANSFER', 19580000, 'SUCCESS', @d4, @d4);
END

-- Don hang 5: PENDING + PROCESSING (COD) - Hom nay
IF NOT EXISTS (SELECT 1 FROM dbo.orders WHERE order_code = 'PCG-2026-0005')
BEGIN
    DECLARE @p11 INT = (SELECT id FROM dbo.products WHERE sku = 'CASE-NZX-H5F');
    DECLARE @p12 INT = (SELECT id FROM dbo.products WHERE sku = 'CLR-TR-PA120SE');
    DECLARE @p13 INT = (SELECT id FROM dbo.products WHERE sku = 'ACC-TG-KRYO1G');

    INSERT INTO dbo.orders (user_id, order_code, receiver_name, receiver_phone, shipping_address, note, subtotal_price, discount_amount, final_price, payment_method, payment_status, shipping_status, paid_at, created_at, updated_at)
    VALUES (@u2, 'PCG-2026-0005', N'Trần Thảo Vy', '0903333444', N'120 Nguyễn Trãi, Quận 5, TP.HCM', N'Kiểm tra kỹ kính cường lực trước khi giao', 3325000, 0, 3325000, 'COD', 'PENDING', 'PROCESSING', NULL, @now, @now);

    DECLARE @o5 INT = SCOPE_IDENTITY();
    INSERT INTO dbo.order_details (order_id, product_id, product_name_snapshot, quantity, price)
    SELECT @o5, id, name, 1, price FROM dbo.products WHERE id IN (@p11, @p12, @p13);
END
GO

-- 4.10. MESSAGES (Tin nhan mau giua khach hang va Admin)
DECLARE @u1 INT = (SELECT id FROM dbo.users WHERE email = 'khach1@pcgear.vn');
DECLARE @adminId INT = (SELECT id FROM dbo.users WHERE email = 'admin@pcgear.vn');

IF @u1 IS NOT NULL AND @adminId IS NOT NULL AND NOT EXISTS (SELECT 1 FROM dbo.messages)
BEGIN
    INSERT INTO dbo.messages (sender_id, receiver_id, type, content, is_read, created_at)
    VALUES
        (@u1, @adminId, 0, N'Chào shop, CPU Ryzen 5 7600 có tương thích với Mainboard Gigabyte B650M AORUS Elite AX không ạ?', 1, DATEADD(MINUTE, -30, SYSDATETIME())),
        (@adminId, @u1, 1, N'Chào bạn! Hoàn toàn tương thích ạ, cả hai đều dùng Socket AM5 và hỗ trợ RAM DDR5. Bạn cần tư vấn thêm RAM và nguồn phù hợp không ạ?', 1, DATEADD(MINUTE, -25, SYSDATETIME()));
END
GO

-- ============================================================================
-- 5. KIEM TRA NHANH SO LUONG DU LIEU SAU KHI KHOI TAO
-- ============================================================================
SELECT N'users' AS table_name, COUNT(*) AS row_count FROM dbo.users
UNION ALL SELECT N'categories', COUNT(*) FROM dbo.categories
UNION ALL SELECT N'brands', COUNT(*) FROM dbo.brands
UNION ALL SELECT N'products', COUNT(*) FROM dbo.products
UNION ALL SELECT N'product_images', COUNT(*) FROM dbo.product_images
UNION ALL SELECT N'product_specifications', COUNT(*) FROM dbo.product_specifications
UNION ALL SELECT N'coupons', COUNT(*) FROM dbo.coupons
UNION ALL SELECT N'pc_builds', COUNT(*) FROM dbo.pc_builds
UNION ALL SELECT N'pc_build_items', COUNT(*) FROM dbo.pc_build_items
UNION ALL SELECT N'orders', COUNT(*) FROM dbo.orders
UNION ALL SELECT N'order_details', COUNT(*) FROM dbo.order_details
UNION ALL SELECT N'transaction_histories', COUNT(*) FROM dbo.transaction_histories
UNION ALL SELECT N'reviews', COUNT(*) FROM dbo.reviews
UNION ALL SELECT N'messages', COUNT(*) FROM dbo.messages;
GO

-- PCGear Store v1.1. Run after pcgear_db.sql, or on a backed-up existing PCGearDB.
USE PCGearDB;
GO
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF COL_LENGTH('dbo.users','session_version') IS NULL
    ALTER TABLE dbo.users ADD session_version BIGINT NOT NULL CONSTRAINT DF_users_session_version DEFAULT 0;
IF COL_LENGTH('dbo.orders','completed_at') IS NULL
    ALTER TABLE dbo.orders ADD completed_at DATETIME2 NULL;
IF COL_LENGTH('dbo.orders','hidden_by_customer') IS NULL
    ALTER TABLE dbo.orders ADD hidden_by_customer BIT NOT NULL CONSTRAINT DF_orders_hidden DEFAULT 0;
IF COL_LENGTH('dbo.reviews','is_visible') IS NULL
    ALTER TABLE dbo.reviews ADD is_visible BIT NOT NULL CONSTRAINT DF_reviews_visible DEFAULT 1;
IF OBJECT_ID('dbo.inventory_transactions','U') IS NULL
BEGIN
    CREATE TABLE dbo.inventory_transactions (
        id BIGINT IDENTITY PRIMARY KEY, product_id INT NOT NULL REFERENCES dbo.products(id),
        order_id INT NULL REFERENCES dbo.orders(id), quantity_before INT NOT NULL CHECK(quantity_before>=0),
        quantity_after INT NOT NULL CHECK(quantity_after>=0), quantity_delta INT NOT NULL,
        event_type VARCHAR(40) NOT NULL, actor_id INT NULL REFERENCES dbo.users(id), created_at DATETIME2 NOT NULL,
        CHECK(quantity_delta=quantity_after-quantity_before)
    );
    CREATE INDEX IX_inventory_product ON dbo.inventory_transactions(product_id,id);
END;
IF OBJECT_ID('dbo.order_status_history','U') IS NULL
BEGIN
    CREATE TABLE dbo.order_status_history (
        id BIGINT IDENTITY PRIMARY KEY, order_id INT NOT NULL REFERENCES dbo.orders(id),
        payment_status VARCHAR(50) NOT NULL, shipping_status VARCHAR(50) NOT NULL,
        event_type VARCHAR(40) NOT NULL, reason NVARCHAR(500) NULL,
        actor_id INT NULL REFERENCES dbo.users(id), created_at DATETIME2 NOT NULL
    );
    CREATE INDEX IX_order_history_order ON dbo.order_status_history(order_id,id);
END;
IF OBJECT_ID('dbo.addresses','U') IS NULL
BEGIN
    CREATE TABLE dbo.addresses (
        id INT IDENTITY PRIMARY KEY, user_id INT NOT NULL REFERENCES dbo.users(id),
        label NVARCHAR(80) NOT NULL, phone VARCHAR(20) NOT NULL, address NVARCHAR(500) NOT NULL
    );
    CREATE INDEX IX_addresses_user ON dbo.addresses(user_id,id);
END;
IF OBJECT_ID('dbo.contact_requests','U') IS NULL
BEGIN
    CREATE TABLE dbo.contact_requests (
        id BIGINT IDENTITY PRIMARY KEY, full_name NVARCHAR(120) NOT NULL,
        email VARCHAR(150) NOT NULL, phone VARCHAR(20), subject NVARCHAR(150) NOT NULL,
        message NVARCHAR(1000) NOT NULL, created_at DATETIME2 NOT NULL, resolved BIT NOT NULL DEFAULT 0
    );
END;
COMMIT;
GO

-- V1.2 additive migration; apply after V1.1 or use full fresh seed.
USE PCGearDB;
GO
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF COL_LENGTH('dbo.orders','checkout_fingerprint') IS NULL
    ALTER TABLE dbo.orders ADD checkout_fingerprint VARCHAR(64) NULL;
IF COL_LENGTH('dbo.addresses','is_default') IS NULL
    ALTER TABLE dbo.addresses ADD is_default BIT NOT NULL CONSTRAINT DF_addresses_default DEFAULT 0;
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name='UX_addresses_default' AND object_id=OBJECT_ID('dbo.addresses'))
    EXEC(N'CREATE UNIQUE INDEX UX_addresses_default ON dbo.addresses(user_id) WHERE is_default=1');
IF COL_LENGTH('dbo.inventory_transactions','reason') IS NULL
    ALTER TABLE dbo.inventory_transactions ADD reason NVARCHAR(500) NULL;
IF COL_LENGTH('dbo.orders','shipping_fee') IS NULL
    ALTER TABLE dbo.orders ADD shipping_fee DECIMAL(18,2) NOT NULL CONSTRAINT DF_orders_shipping_fee DEFAULT 0;
IF COL_LENGTH('dbo.order_details','product_sku_snapshot') IS NULL
    ALTER TABLE dbo.order_details ADD product_sku_snapshot VARCHAR(100) NULL;
IF OBJECT_ID('dbo.account_status_history','U') IS NULL
    CREATE TABLE dbo.account_status_history(id BIGINT IDENTITY PRIMARY KEY,user_id INT NOT NULL REFERENCES dbo.users(id),
        actor_id INT NOT NULL REFERENCES dbo.users(id),is_active BIT NOT NULL,reason NVARCHAR(500) NOT NULL,created_at DATETIME2 NOT NULL);
COMMIT;
GO
-- Apply after V1.2, additive; email_verified_at NULL for legacy accounts (not asserted verified).
USE PCGearDB;
GO
SET XACT_ABORT ON;
BEGIN TRANSACTION;
IF COL_LENGTH('dbo.users','email_verified_at') IS NULL
    ALTER TABLE dbo.users ADD email_verified_at DATETIME2 NULL;
IF OBJECT_ID('dbo.email_challenges','U') IS NULL
    CREATE TABLE dbo.email_challenges(
        challenge_id VARCHAR(36) NOT NULL PRIMARY KEY,
        email VARCHAR(255) NOT NULL, purpose VARCHAR(10) NOT NULL,
        code_digest VARCHAR(64) NOT NULL, expires_at DATETIME2 NOT NULL,
        next_send_at DATETIME2 NOT NULL, window_start DATETIME2 NOT NULL,
        send_count INT NOT NULL, attempts_left INT NOT NULL, consumed BIT NOT NULL,
        full_name NVARCHAR(255) NULL, password_hash VARCHAR(255) NULL, phone VARCHAR(20) NULL, address NVARCHAR(500) NULL,
        user_id INT NULL, user_version BIGINT NULL,
        CONSTRAINT UX_email_challenge_scope UNIQUE(email,purpose),
        CONSTRAINT CK_challenge_attempts CHECK(attempts_left BETWEEN 0 AND 5),
        CONSTRAINT CK_challenge_purpose CHECK(purpose IN ('REGISTER','RESET'))
    );
IF OBJECT_ID('dbo.email_outbox','U') IS NULL
    CREATE TABLE dbo.email_outbox(
        id BIGINT IDENTITY PRIMARY KEY, order_id INT NOT NULL REFERENCES dbo.orders(id),
        recipient VARCHAR(255) NOT NULL, subject NVARCHAR(255) NOT NULL, body NVARCHAR(2000) NOT NULL,
        state VARCHAR(20) NOT NULL, attempts INT NOT NULL, next_attempt_at DATETIME2 NOT NULL,
        created_at DATETIME2 NOT NULL, sent_at DATETIME2 NULL, claim_id VARCHAR(36) NULL
    );
IF NOT EXISTS(SELECT 1 FROM sys.indexes WHERE name='IX_email_outbox_ready' AND object_id=OBJECT_ID('dbo.email_outbox'))
    CREATE INDEX IX_email_outbox_ready ON dbo.email_outbox(state,next_attempt_at,id);
COMMIT;
GO
USE PCGearDB;
GO
SET XACT_ABORT ON;
BEGIN TRY
BEGIN TRANSACTION;
IF OBJECT_ID(N'dbo.orders',N'U') IS NULL OR OBJECT_ID(N'dbo.email_outbox',N'U') IS NULL
    THROW 51000, N'Run V1.1 through V1.3 migrations first.', 1;
IF EXISTS(SELECT 1 FROM sys.check_constraints WHERE name='ck_orders_payment_method' AND parent_object_id=OBJECT_ID(N'dbo.orders'))
    ALTER TABLE dbo.orders DROP CONSTRAINT ck_orders_payment_method;
ALTER TABLE dbo.orders WITH CHECK ADD CONSTRAINT ck_orders_payment_method CHECK(payment_method IN ('COD','BANK_TRANSFER'));

COMMIT TRANSACTION;
END TRY
BEGIN CATCH
IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
THROW;
END CATCH;
GO
USE PCGearDB;
GO
SET XACT_ABORT ON;
BEGIN TRY
BEGIN TRANSACTION;
IF COL_LENGTH('dbo.coupons','restricted_user_id') IS NULL
    ALTER TABLE dbo.coupons ADD restricted_user_id INT NULL REFERENCES dbo.users(id);
IF COL_LENGTH('dbo.coupons','restricted_product_id') IS NULL
    ALTER TABLE dbo.coupons ADD restricted_product_id INT NULL REFERENCES dbo.products(id);
IF COL_LENGTH('dbo.coupons','price_floor') IS NULL
    ALTER TABLE dbo.coupons ADD price_floor DECIMAL(18,2) NULL;
IF NOT EXISTS(SELECT 1 FROM sys.check_constraints WHERE name='ck_coupon_scope_v15' AND parent_object_id=OBJECT_ID(N'dbo.coupons'))
    EXEC(N'ALTER TABLE dbo.coupons WITH CHECK ADD CONSTRAINT ck_coupon_scope_v15 CHECK((restricted_user_id IS NULL AND restricted_product_id IS NULL AND price_floor IS NULL) OR (restricted_user_id IS NOT NULL AND restricted_product_id IS NOT NULL AND price_floor IS NOT NULL AND price_floor>0 AND discount_type=''FIXED'' AND usage_limit IS NOT NULL AND usage_limit=1))');
IF OBJECT_ID('dbo.competitive_campaigns','U') IS NULL
CREATE TABLE dbo.competitive_campaigns(
 id INT IDENTITY PRIMARY KEY, kind VARCHAR(10) NOT NULL CHECK(kind IN ('BATTLE','FLASH')),
 product_id INT NOT NULL REFERENCES dbo.products(id), title NVARCHAR(120) NOT NULL,
 step_discount DECIMAL(18,2) NOT NULL CHECK(step_discount>0),
 target_helpers INT NOT NULL CHECK(target_helpers BETWEEN 1 AND 30),
 price_floor DECIMAL(18,2) NOT NULL CHECK(price_floor>0),
 claim_limit INT NOT NULL CHECK(claim_limit BETWEEN 1 AND 10000),
 claimed_count INT NOT NULL DEFAULT 0,
 starts_at DATETIME2 NOT NULL, ends_at DATETIME2 NOT NULL,
 enabled BIT NOT NULL DEFAULT 1,
 CHECK(kind<>'FLASH' OR target_helpers=1),
 CHECK(claimed_count>=0 AND claimed_count<=claim_limit), CHECK(ends_at>starts_at)
);
IF OBJECT_ID('dbo.competitive_claims','U') IS NULL
CREATE TABLE dbo.competitive_claims(
 token VARCHAR(36) PRIMARY KEY, campaign_id INT NOT NULL REFERENCES dbo.competitive_campaigns(id),
 owner_id INT NOT NULL REFERENCES dbo.users(id), helpers INT NOT NULL DEFAULT 0 CHECK(helpers BETWEEN 0 AND 30),
 expires_at DATETIME2 NOT NULL, coupon_id INT NULL REFERENCES dbo.coupons(id),
 created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
 CONSTRAINT uq_competitive_owner UNIQUE(campaign_id,owner_id)
);
IF OBJECT_ID('dbo.competitive_supports','U') IS NULL
CREATE TABLE dbo.competitive_supports(
 token VARCHAR(36) NOT NULL REFERENCES dbo.competitive_claims(token),
 helper_id INT NOT NULL REFERENCES dbo.users(id), created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
 PRIMARY KEY(token,helper_id)
);
IF OBJECT_ID('dbo.price_alerts','U') IS NULL
CREATE TABLE dbo.price_alerts(
 id BIGINT IDENTITY PRIMARY KEY, user_id INT NOT NULL REFERENCES dbo.users(id),
 product_id INT NOT NULL REFERENCES dbo.products(id), target_price DECIMAL(18,2) NOT NULL CHECK(target_price>0),
 state VARCHAR(15) NOT NULL CHECK(state IN ('WATCHING','SENDING','SENT','FAILED','CANCELLED')),
 attempts INT NOT NULL DEFAULT 0 CHECK(attempts BETWEEN 0 AND 5),
 next_attempt_at DATETIME2 NOT NULL, claim_id VARCHAR(36) NULL, sent_at DATETIME2 NULL,
 CONSTRAINT uq_price_alert UNIQUE(user_id,product_id)
);
COMMIT TRANSACTION;
END TRY
BEGIN CATCH
IF @@TRANCOUNT>0 ROLLBACK TRANSACTION;
THROW;
END CATCH;
GO

-- V1.6 unified support + bank ledger
SET XACT_ABORT ON;
BEGIN TRY
BEGIN TRANSACTION;
EXEC sys.sp_executesql N'IF EXISTS (SELECT 1 FROM sys.columns WHERE object_id=OBJECT_ID(''dbo.users'') AND name=''session_version'' AND system_type_id=56)
BEGIN
 DECLARE @defaultName sysname;
 SELECT @defaultName=d.name FROM sys.default_constraints d JOIN sys.columns c ON c.object_id=d.parent_object_id AND c.column_id=d.parent_column_id WHERE c.object_id=OBJECT_ID(''dbo.users'') AND c.name=''session_version'';
 IF @defaultName IS NOT NULL EXEC(''ALTER TABLE dbo.users DROP CONSTRAINT ''+QUOTENAME(@defaultName));
 ALTER TABLE dbo.users ALTER COLUMN session_version BIGINT NOT NULL;
 ALTER TABLE dbo.users ADD CONSTRAINT DF_users_session_version DEFAULT 0 FOR session_version;
END;
';
EXEC sys.sp_executesql N' IF OBJECT_ID(''dbo.users'') IS NULL OR OBJECT_ID(''dbo.messages'') IS NULL
    THROW 50001, ''Select a PCGear database first'', 1;
 IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(''dbo.users'')
            AND name=''ck_users_role'' AND definition NOT LIKE ''%STAFF%'')
    ALTER TABLE dbo.users DROP CONSTRAINT ck_users_role;
 IF OBJECT_ID(''dbo.ck_users_role'') IS NULL
    ALTER TABLE dbo.users WITH CHECK ADD CONSTRAINT ck_users_role CHECK(role IN (''ADMIN'',''STAFF'',''USER''));
 IF COL_LENGTH(''dbo.users'',''session_version'') IS NULL
    ALTER TABLE dbo.users ADD session_version BIGINT NOT NULL DEFAULT 0;
 IF OBJECT_ID(''dbo.support_conversations'') IS NULL
 BEGIN
    CREATE TABLE dbo.support_conversations (
        id INT IDENTITY PRIMARY KEY,
        customer_id INT NOT NULL UNIQUE REFERENCES dbo.users(id),
        assigned_staff_id INT REFERENCES dbo.users(id),
        status VARCHAR(16) NOT NULL DEFAULT ''OPEN'',
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        started_at DATETIME2,
        first_reply_at DATETIME2,
        closed_at DATETIME2,
        transfer_note NVARCHAR(250),
        CHECK ((status=''OPEN'' AND assigned_staff_id IS NULL AND closed_at IS NULL)
            OR (status=''IN_PROGRESS'' AND assigned_staff_id IS NOT NULL AND closed_at IS NULL)
            OR (status=''CLOSED'' AND assigned_staff_id IS NOT NULL AND closed_at IS NOT NULL))
    );
    CREATE INDEX ix_support_queue ON dbo.support_conversations(status,assigned_staff_id,updated_at);
 END
 IF OBJECT_ID(''dbo.support_events'') IS NULL
 BEGIN
    CREATE TABLE dbo.support_events (
        id BIGINT IDENTITY PRIMARY KEY,
        conversation_id INT NOT NULL REFERENCES dbo.support_conversations(id),
        actor_id INT NOT NULL REFERENCES dbo.users(id),
        previous_id INT REFERENCES dbo.users(id),
        owner_id INT REFERENCES dbo.users(id),
        action_name VARCHAR(20) NOT NULL,
        note NVARCHAR(250),
        response_seconds BIGINT,
        handling_seconds BIGINT,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE INDEX ix_support_activity ON dbo.support_events(owner_id,created_at);
    CREATE INDEX ix_support_thread ON dbo.support_events(conversation_id,created_at);
 END
 IF COL_LENGTH(''dbo.messages'',''conversation_id'') IS NULL
    ALTER TABLE dbo.messages ADD conversation_id INT NULL;
 IF OBJECT_ID(''dbo.fk_message_thread'') IS NULL
    EXEC(''ALTER TABLE dbo.messages ADD CONSTRAINT fk_message_thread FOREIGN KEY(conversation_id) REFERENCES dbo.support_conversations(id)'');
 IF NOT EXISTS(SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(''dbo.messages'') AND name=''ix_thread_messages'')
    EXEC(''CREATE INDEX ix_thread_messages ON dbo.messages(conversation_id,id)'');
 EXEC(N''
    INSERT INTO dbo.support_conversations(customer_id,created_at,updated_at)
    SELECT u.id,MIN(m.created_at),MAX(m.created_at)
    FROM dbo.messages m JOIN dbo.users u ON u.id=CASE WHEN m.type=0 THEN m.sender_id ELSE m.receiver_id END
    WHERE u.role=''''USER'''' AND NOT EXISTS(SELECT 1 FROM dbo.support_conversations c WHERE c.customer_id=u.id)
    GROUP BY u.id;
    UPDATE m SET conversation_id=c.id FROM dbo.messages m JOIN dbo.support_conversations c
      ON c.customer_id=CASE WHEN m.type=0 THEN m.sender_id ELSE m.receiver_id END
      WHERE m.conversation_id IS NULL;'');
';
EXEC sys.sp_executesql N'    IF OBJECT_ID(''dbo.orders'') IS NULL OR OBJECT_ID(''dbo.transaction_histories'') IS NULL
        THROW 50101, ''Select a PCGear database first'', 1;
    IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE object_id=OBJECT_ID(''dbo.ck_orders_payment_method'')
               AND definition NOT LIKE ''%BANK_TRANSFER%'')
        ALTER TABLE dbo.orders DROP CONSTRAINT ck_orders_payment_method;
    IF OBJECT_ID(''dbo.ck_orders_payment_method'') IS NULL
        ALTER TABLE dbo.orders WITH CHECK ADD CONSTRAINT ck_orders_payment_method
            CHECK (payment_method IN (''COD'',''BANK_TRANSFER''));
    IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE object_id=OBJECT_ID(''dbo.ck_orders_payment_status'')
               AND (definition NOT LIKE ''%PENDING_VERIFICATION%'' OR definition NOT LIKE ''%REFUND_PENDING%''))
        ALTER TABLE dbo.orders DROP CONSTRAINT ck_orders_payment_status;
    IF OBJECT_ID(''dbo.ck_orders_payment_status'') IS NULL
        ALTER TABLE dbo.orders WITH CHECK ADD CONSTRAINT ck_orders_payment_status
            CHECK (payment_status IN (''PENDING'',''PAID'',''UNPAID'',''FAILED'',''CANCELLED'',''REFUNDED'',''PENDING_VERIFICATION'',''REFUND_PENDING''));
    IF COL_LENGTH(''dbo.orders'',''reported_at'') IS NULL
        ALTER TABLE dbo.orders ADD reported_at DATETIME2 NULL;
    IF COL_LENGTH(''dbo.transaction_histories'',''actor_id'') IS NULL
        ALTER TABLE dbo.transaction_histories ADD actor_id INT NULL CONSTRAINT fk_tx_actor REFERENCES dbo.users(id);
    IF COL_LENGTH(''dbo.transaction_histories'',''bank_action'') IS NULL
        ALTER TABLE dbo.transaction_histories ADD bank_action VARCHAR(24) NULL;
    IF COL_LENGTH(''dbo.transaction_histories'',''bank_note'') IS NULL
        ALTER TABLE dbo.transaction_histories ADD bank_note NVARCHAR(500) NULL;
    IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(''dbo.transaction_histories'') AND name=''uq_bank_code'')
        CREATE UNIQUE INDEX uq_bank_code ON dbo.transaction_histories(transaction_code) WHERE payment_gateway=''BANK_TRANSFER'';
';
COMMIT;
END TRY
BEGIN CATCH
IF @@TRANCOUNT>0 ROLLBACK;
THROW;
END CATCH;
GO
