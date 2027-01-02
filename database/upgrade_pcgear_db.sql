-- PCGear Store V1.5.1 | SQL Server | NANG CAP PCGearDB DANG CO
-- Bao gom V1.1 - V1.5 + chuyen anh placeholder. Khong tao du lieu mau.
-- Chay nguyen file mot lan (SSMS), sau khi sao luu va dung website.
-- Khong DROP database/table, khong DELETE du lieu. Moi buoc chay cung transaction.
-- Chi dung cho PCGearDB tu du an PCGear Store goc, hoac V1.1-V1.5.
USE PCGearDB;
GO
SET NOCOUNT ON;
SET XACT_ABORT ON;
IF DB_NAME() <> N'PCGearDB'
    THROW 51000, N'Wrong database. Connect to existing PCGearDB.', 1;
IF @@TRANCOUNT <> 0
    THROW 51000, N'Run this script in a fresh SSMS connection with no open transaction.', 1;
IF OBJECT_ID(N'dbo.users',N'U') IS NULL OR OBJECT_ID(N'dbo.products',N'U') IS NULL
    OR OBJECT_ID(N'dbo.orders',N'U') IS NULL OR OBJECT_ID(N'dbo.coupons',N'U') IS NULL
    THROW 51000, N'Existing PCGear Store schema required. For a new database use pcgear_db.sql.', 1;
BEGIN TRY
    BEGIN TRANSACTION;

    -- V1.1
    EXEC sys.sp_executesql N'IF COL_LENGTH(''dbo.users'',''session_version'') IS NULL
    ALTER TABLE dbo.users ADD session_version BIGINT NOT NULL CONSTRAINT DF_users_session_version DEFAULT 0;
IF COL_LENGTH(''dbo.orders'',''completed_at'') IS NULL
    ALTER TABLE dbo.orders ADD completed_at DATETIME2 NULL;
IF COL_LENGTH(''dbo.orders'',''hidden_by_customer'') IS NULL
    ALTER TABLE dbo.orders ADD hidden_by_customer BIT NOT NULL CONSTRAINT DF_orders_hidden DEFAULT 0;
IF COL_LENGTH(''dbo.reviews'',''is_visible'') IS NULL
    ALTER TABLE dbo.reviews ADD is_visible BIT NOT NULL CONSTRAINT DF_reviews_visible DEFAULT 1;
IF OBJECT_ID(''dbo.inventory_transactions'',''U'') IS NULL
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
IF OBJECT_ID(''dbo.order_status_history'',''U'') IS NULL
BEGIN
    CREATE TABLE dbo.order_status_history (
        id BIGINT IDENTITY PRIMARY KEY, order_id INT NOT NULL REFERENCES dbo.orders(id),
        payment_status VARCHAR(50) NOT NULL, shipping_status VARCHAR(50) NOT NULL,
        event_type VARCHAR(40) NOT NULL, reason NVARCHAR(500) NULL,
        actor_id INT NULL REFERENCES dbo.users(id), created_at DATETIME2 NOT NULL
    );
    CREATE INDEX IX_order_history_order ON dbo.order_status_history(order_id,id);
END;
IF OBJECT_ID(''dbo.addresses'',''U'') IS NULL
BEGIN
    CREATE TABLE dbo.addresses (
        id INT IDENTITY PRIMARY KEY, user_id INT NOT NULL REFERENCES dbo.users(id),
        label NVARCHAR(80) NOT NULL, phone VARCHAR(20) NOT NULL, address NVARCHAR(500) NOT NULL
    );
    CREATE INDEX IX_addresses_user ON dbo.addresses(user_id,id);
END;
IF OBJECT_ID(''dbo.contact_requests'',''U'') IS NULL
BEGIN
    CREATE TABLE dbo.contact_requests (
        id BIGINT IDENTITY PRIMARY KEY, full_name NVARCHAR(120) NOT NULL,
        email VARCHAR(150) NOT NULL, phone VARCHAR(20), subject NVARCHAR(150) NOT NULL,
        message NVARCHAR(1000) NOT NULL, created_at DATETIME2 NOT NULL, resolved BIT NOT NULL DEFAULT 0
    );
END;';

    -- V1.2
    EXEC sys.sp_executesql N'IF COL_LENGTH(''dbo.orders'',''checkout_fingerprint'') IS NULL
    ALTER TABLE dbo.orders ADD checkout_fingerprint VARCHAR(64) NULL;
IF COL_LENGTH(''dbo.addresses'',''is_default'') IS NULL
    ALTER TABLE dbo.addresses ADD is_default BIT NOT NULL CONSTRAINT DF_addresses_default DEFAULT 0;
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name=''UX_addresses_default'' AND object_id=OBJECT_ID(''dbo.addresses''))
    EXEC(N''CREATE UNIQUE INDEX UX_addresses_default ON dbo.addresses(user_id) WHERE is_default=1'');
IF COL_LENGTH(''dbo.inventory_transactions'',''reason'') IS NULL
    ALTER TABLE dbo.inventory_transactions ADD reason NVARCHAR(500) NULL;
IF COL_LENGTH(''dbo.orders'',''shipping_fee'') IS NULL
    ALTER TABLE dbo.orders ADD shipping_fee DECIMAL(18,2) NOT NULL CONSTRAINT DF_orders_shipping_fee DEFAULT 0;
IF COL_LENGTH(''dbo.order_details'',''product_sku_snapshot'') IS NULL
    ALTER TABLE dbo.order_details ADD product_sku_snapshot VARCHAR(100) NULL;
IF OBJECT_ID(''dbo.account_status_history'',''U'') IS NULL
    CREATE TABLE dbo.account_status_history(id BIGINT IDENTITY PRIMARY KEY,user_id INT NOT NULL REFERENCES dbo.users(id),
        actor_id INT NOT NULL REFERENCES dbo.users(id),is_active BIT NOT NULL,reason NVARCHAR(500) NOT NULL,created_at DATETIME2 NOT NULL);';

    -- V1.3
    EXEC sys.sp_executesql N'IF COL_LENGTH(''dbo.users'',''email_verified_at'') IS NULL
    ALTER TABLE dbo.users ADD email_verified_at DATETIME2 NULL;
IF OBJECT_ID(''dbo.email_challenges'',''U'') IS NULL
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
        CONSTRAINT CK_challenge_purpose CHECK(purpose IN (''REGISTER'',''RESET''))
    );
IF OBJECT_ID(''dbo.email_outbox'',''U'') IS NULL
    CREATE TABLE dbo.email_outbox(
        id BIGINT IDENTITY PRIMARY KEY, order_id INT NOT NULL REFERENCES dbo.orders(id),
        recipient VARCHAR(255) NOT NULL, subject NVARCHAR(255) NOT NULL, body NVARCHAR(2000) NOT NULL,
        state VARCHAR(20) NOT NULL, attempts INT NOT NULL, next_attempt_at DATETIME2 NOT NULL,
        created_at DATETIME2 NOT NULL, sent_at DATETIME2 NULL, claim_id VARCHAR(36) NULL
    );
IF NOT EXISTS(SELECT 1 FROM sys.indexes WHERE name=''IX_email_outbox_ready'' AND object_id=OBJECT_ID(''dbo.email_outbox''))
    CREATE INDEX IX_email_outbox_ready ON dbo.email_outbox(state,next_attempt_at,id);';

    -- V1.5
    EXEC sys.sp_executesql N'IF COL_LENGTH(''dbo.coupons'',''restricted_user_id'') IS NULL
    ALTER TABLE dbo.coupons ADD restricted_user_id INT NULL REFERENCES dbo.users(id);
IF COL_LENGTH(''dbo.coupons'',''restricted_product_id'') IS NULL
    ALTER TABLE dbo.coupons ADD restricted_product_id INT NULL REFERENCES dbo.products(id);
IF COL_LENGTH(''dbo.coupons'',''price_floor'') IS NULL
    ALTER TABLE dbo.coupons ADD price_floor DECIMAL(18,2) NULL;
IF NOT EXISTS(SELECT 1 FROM sys.check_constraints WHERE name=''ck_coupon_scope_v15'' AND parent_object_id=OBJECT_ID(N''dbo.coupons''))
    EXEC(N''ALTER TABLE dbo.coupons WITH CHECK ADD CONSTRAINT ck_coupon_scope_v15 CHECK((restricted_user_id IS NULL AND restricted_product_id IS NULL AND price_floor IS NULL) OR (restricted_user_id IS NOT NULL AND restricted_product_id IS NOT NULL AND price_floor IS NOT NULL AND price_floor>0 AND discount_type=''''FIXED'''' AND usage_limit IS NOT NULL AND usage_limit=1))'');
IF OBJECT_ID(''dbo.competitive_campaigns'',''U'') IS NULL
CREATE TABLE dbo.competitive_campaigns(
 id INT IDENTITY PRIMARY KEY, kind VARCHAR(10) NOT NULL CHECK(kind IN (''BATTLE'',''FLASH'')),
 product_id INT NOT NULL REFERENCES dbo.products(id), title NVARCHAR(120) NOT NULL,
 step_discount DECIMAL(18,2) NOT NULL CHECK(step_discount>0),
 target_helpers INT NOT NULL CHECK(target_helpers BETWEEN 1 AND 30),
 price_floor DECIMAL(18,2) NOT NULL CHECK(price_floor>0),
 claim_limit INT NOT NULL CHECK(claim_limit BETWEEN 1 AND 10000),
 claimed_count INT NOT NULL DEFAULT 0,
 starts_at DATETIME2 NOT NULL, ends_at DATETIME2 NOT NULL,
 enabled BIT NOT NULL DEFAULT 1,
 CHECK(kind<>''FLASH'' OR target_helpers=1),
 CHECK(claimed_count>=0 AND claimed_count<=claim_limit), CHECK(ends_at>starts_at)
);
IF OBJECT_ID(''dbo.competitive_claims'',''U'') IS NULL
CREATE TABLE dbo.competitive_claims(
 token VARCHAR(36) PRIMARY KEY, campaign_id INT NOT NULL REFERENCES dbo.competitive_campaigns(id),
 owner_id INT NOT NULL REFERENCES dbo.users(id), helpers INT NOT NULL DEFAULT 0 CHECK(helpers BETWEEN 0 AND 30),
 expires_at DATETIME2 NOT NULL, coupon_id INT NULL REFERENCES dbo.coupons(id),
 created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
 CONSTRAINT uq_competitive_owner UNIQUE(campaign_id,owner_id)
);
IF OBJECT_ID(''dbo.competitive_supports'',''U'') IS NULL
CREATE TABLE dbo.competitive_supports(
 token VARCHAR(36) NOT NULL REFERENCES dbo.competitive_claims(token),
 helper_id INT NOT NULL REFERENCES dbo.users(id), created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
 PRIMARY KEY(token,helper_id)
);
IF OBJECT_ID(''dbo.price_alerts'',''U'') IS NULL
CREATE TABLE dbo.price_alerts(
 id BIGINT IDENTITY PRIMARY KEY, user_id INT NOT NULL REFERENCES dbo.users(id),
 product_id INT NOT NULL REFERENCES dbo.products(id), target_price DECIMAL(18,2) NOT NULL CHECK(target_price>0),
 state VARCHAR(15) NOT NULL CHECK(state IN (''WATCHING'',''SENDING'',''SENT'',''FAILED'',''CANCELLED'')),
 attempts INT NOT NULL DEFAULT 0 CHECK(attempts BETWEEN 0 AND 5),
 next_attempt_at DATETIME2 NOT NULL, claim_id VARCHAR(36) NULL, sent_at DATETIME2 NULL,
 CONSTRAINT uq_price_alert UNIQUE(user_id,product_id)
);';

    -- Chuyen anh placeholder cua SKU mau sang anh cuc bo (giu anh tuy chinh)
    EXEC sys.sp_executesql N';WITH LocalImages(sku, img_url) AS (
    SELECT ''CPU-INT-13400F'', N''/images/products/cpu-int-13400f.jpg'' UNION ALL
    SELECT ''CPU-INT-14700K'', N''/images/products/cpu-int-14700k.jpg'' UNION ALL
    SELECT ''CPU-AMD-7600'',   N''/images/products/cpu-amd-7600.jpg''   UNION ALL
    SELECT ''CPU-AMD-7800X3D'',N''/images/products/cpu-amd-7800x3d.jpg''UNION ALL
    SELECT ''GPU-ASU-4060D'',  N''/images/products/gpu-asu-4060d.jpg''  UNION ALL
    SELECT ''GPU-MSI-4070SV'', N''/images/products/gpu-msi-4070sv.jpg'' UNION ALL
    SELECT ''GPU-GIG-4080SG'', N''/images/products/gpu-gig-4080sg.jpg'' UNION ALL
    SELECT ''GPU-SAP-7700XT'', N''/images/products/gpu-sap-7700xt.jpg'' UNION ALL
    SELECT ''MB-ASU-B760MD4'', N''/images/products/mb-asu-b760md4.jpg'' UNION ALL
    SELECT ''MB-MSI-Z790AM'',  N''/images/products/mb-msi-z790am.jpg''  UNION ALL
    SELECT ''MB-GIG-B650MA'',  N''/images/products/mb-gig-b650ma.jpg''  UNION ALL
    SELECT ''MB-ASU-B650EF'',  N''/images/products/mb-asu-b650ef.jpg''  UNION ALL
    SELECT ''RAM-KIN-16D4'',   N''/images/products/ram-kin-16d4.jpg''   UNION ALL
    SELECT ''RAM-COR-32D5'',   N''/images/products/ram-cor-32d5.jpg''   UNION ALL
    SELECT ''RAM-GSK-32D5N'',  N''/images/products/ram-gsk-32d5n.jpg''  UNION ALL
    SELECT ''SSD-SAM-980P1T'', N''/images/products/ssd-sam-980p1t.jpg'' UNION ALL
    SELECT ''SSD-WD-850X2T'',  N''/images/products/ssd-wd-850x2t.jpg''  UNION ALL
    SELECT ''SSD-KIN-NV2500'', N''/images/products/ssd-kin-nv2500.jpg'' UNION ALL
    SELECT ''HDD-SEA-2TB'',    N''/images/products/hdd-sea-2tb.jpg''    UNION ALL
    SELECT ''HDD-WD-4TB'',     N''/images/products/hdd-wd-4tb.jpg''     UNION ALL
    SELECT ''PSU-CM-650B'',    N''/images/products/psu-cm-650b.jpg''    UNION ALL
    SELECT ''PSU-COR-RM750E'', N''/images/products/psu-cor-rm750e.jpg'' UNION ALL
    SELECT ''PSU-SEA-GX850'',  N''/images/products/psu-sea-gx850.jpg''  UNION ALL
    SELECT ''CASE-NZX-H5F'',   N''/images/products/case-nzx-h5f.jpg''   UNION ALL
    SELECT ''CASE-DC-CH370'',  N''/images/products/case-dc-ch370.jpg''  UNION ALL
    SELECT ''CLR-DC-AK400D'',  N''/images/products/clr-dc-ak400d.jpg''  UNION ALL
    SELECT ''CLR-TR-PA120SE'', N''/images/products/clr-tr-pa120se.jpg'' UNION ALL
    SELECT ''CLR-NZX-K240'',   N''/images/products/clr-nzx-k240.jpg''   UNION ALL
    SELECT ''ACC-TG-KRYO1G'',  N''/images/products/acc-tg-kryo1g.jpg''  UNION ALL
    SELECT ''ACC-COR-AR120'',  N''/images/products/acc-cor-ar120.jpg''
)
UPDATE p
SET p.thumbnail_url = li.img_url,
    p.updated_at = SYSDATETIME()
FROM dbo.products p
JOIN LocalImages li ON li.sku = p.sku
WHERE p.thumbnail_url LIKE N''https://placehold.co/%''
   OR p.thumbnail_url IS NULL
   OR p.thumbnail_url = N'''';

;WITH LocalImages(sku, img_url) AS (
    SELECT ''CPU-INT-13400F'', N''/images/products/cpu-int-13400f.jpg'' UNION ALL
    SELECT ''CPU-INT-14700K'', N''/images/products/cpu-int-14700k.jpg'' UNION ALL
    SELECT ''CPU-AMD-7600'',   N''/images/products/cpu-amd-7600.jpg''   UNION ALL
    SELECT ''CPU-AMD-7800X3D'',N''/images/products/cpu-amd-7800x3d.jpg''UNION ALL
    SELECT ''GPU-ASU-4060D'',  N''/images/products/gpu-asu-4060d.jpg''  UNION ALL
    SELECT ''GPU-MSI-4070SV'', N''/images/products/gpu-msi-4070sv.jpg'' UNION ALL
    SELECT ''GPU-GIG-4080SG'', N''/images/products/gpu-gig-4080sg.jpg'' UNION ALL
    SELECT ''GPU-SAP-7700XT'', N''/images/products/gpu-sap-7700xt.jpg'' UNION ALL
    SELECT ''MB-ASU-B760MD4'', N''/images/products/mb-asu-b760md4.jpg'' UNION ALL
    SELECT ''MB-MSI-Z790AM'',  N''/images/products/mb-msi-z790am.jpg''  UNION ALL
    SELECT ''MB-GIG-B650MA'',  N''/images/products/mb-gig-b650ma.jpg''  UNION ALL
    SELECT ''MB-ASU-B650EF'',  N''/images/products/mb-asu-b650ef.jpg''  UNION ALL
    SELECT ''RAM-KIN-16D4'',   N''/images/products/ram-kin-16d4.jpg''   UNION ALL
    SELECT ''RAM-COR-32D5'',   N''/images/products/ram-cor-32d5.jpg''   UNION ALL
    SELECT ''RAM-GSK-32D5N'',  N''/images/products/ram-gsk-32d5n.jpg''  UNION ALL
    SELECT ''SSD-SAM-980P1T'', N''/images/products/ssd-sam-980p1t.jpg'' UNION ALL
    SELECT ''SSD-WD-850X2T'',  N''/images/products/ssd-wd-850x2t.jpg''  UNION ALL
    SELECT ''SSD-KIN-NV2500'', N''/images/products/ssd-kin-nv2500.jpg'' UNION ALL
    SELECT ''HDD-SEA-2TB'',    N''/images/products/hdd-sea-2tb.jpg''    UNION ALL
    SELECT ''HDD-WD-4TB'',     N''/images/products/hdd-wd-4tb.jpg''     UNION ALL
    SELECT ''PSU-CM-650B'',    N''/images/products/psu-cm-650b.jpg''    UNION ALL
    SELECT ''PSU-COR-RM750E'', N''/images/products/psu-cor-rm750e.jpg'' UNION ALL
    SELECT ''PSU-SEA-GX850'',  N''/images/products/psu-sea-gx850.jpg''  UNION ALL
    SELECT ''CASE-NZX-H5F'',   N''/images/products/case-nzx-h5f.jpg''   UNION ALL
    SELECT ''CASE-DC-CH370'',  N''/images/products/case-dc-ch370.jpg''  UNION ALL
    SELECT ''CLR-DC-AK400D'',  N''/images/products/clr-dc-ak400d.jpg''  UNION ALL
    SELECT ''CLR-TR-PA120SE'', N''/images/products/clr-tr-pa120se.jpg'' UNION ALL
    SELECT ''CLR-NZX-K240'',   N''/images/products/clr-nzx-k240.jpg''   UNION ALL
    SELECT ''ACC-TG-KRYO1G'',  N''/images/products/acc-tg-kryo1g.jpg''  UNION ALL
    SELECT ''ACC-COR-AR120'',  N''/images/products/acc-cor-ar120.jpg''
)
UPDATE pi
SET pi.image_url = li.img_url
FROM dbo.product_images pi
JOIN dbo.products p ON p.id = pi.product_id
JOIN LocalImages li ON li.sku = p.sku
WHERE pi.image_url LIKE N''https://placehold.co/%''
   OR pi.image_url IS NULL
   OR pi.image_url = N'''';

SELECT COUNT(*) AS remaining_placeholders
FROM dbo.products
WHERE thumbnail_url LIKE N''https://placehold.co/%'';';

    -- Kiem tra schema dich truoc khi commit (cho phep bang tuy chinh).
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
    -- V1.6.1: preserve historical rows, reject retired methods for new writes.
    EXEC sys.sp_executesql N'
    IF OBJECT_ID(''dbo.ck_orders_payment_method'') IS NOT NULL
        ALTER TABLE dbo.orders DROP CONSTRAINT ck_orders_payment_method;
    IF EXISTS (SELECT 1 FROM dbo.orders WHERE payment_method NOT IN (''COD'',''BANK_TRANSFER''))
        ALTER TABLE dbo.orders WITH NOCHECK ADD CONSTRAINT ck_orders_payment_method CHECK(payment_method IN (''COD'',''BANK_TRANSFER''));
    ELSE
        ALTER TABLE dbo.orders WITH CHECK ADD CONSTRAINT ck_orders_payment_method CHECK(payment_method IN (''COD'',''BANK_TRANSFER''));
    DECLARE @gatewayDefault sysname;
    SELECT @gatewayDefault=d.name FROM sys.default_constraints d JOIN sys.columns c
      ON d.parent_object_id=c.object_id AND d.parent_column_id=c.column_id
      WHERE c.object_id=OBJECT_ID(''dbo.transaction_histories'') AND c.name=''payment_gateway'';
    IF @gatewayDefault IS NOT NULL EXEC(''ALTER TABLE dbo.transaction_histories DROP CONSTRAINT ''+QUOTENAME(@gatewayDefault));
    ALTER TABLE dbo.transaction_histories ADD CONSTRAINT df_tx_gateway DEFAULT ''COD'' FOR payment_gateway;
    ';
    IF EXISTS (
        SELECT 1 FROM (VALUES
        (N'users'),
        (N'categories'),
        (N'brands'),
        (N'products'),
        (N'product_images'),
        (N'product_specifications'),
        (N'carts'),
        (N'cart_products'),
        (N'pc_builds'),
        (N'pc_build_items'),
        (N'coupons'),
        (N'orders'),
        (N'order_details'),
        (N'transaction_histories'),
        (N'reviews'),
        (N'messages'),
        (N'inventory_transactions'),
        (N'order_status_history'),
        (N'addresses'),
        (N'contact_requests'),
        (N'account_status_history'),
        (N'email_challenges'),
        (N'email_outbox'),
        (N'competitive_campaigns'),
        (N'competitive_claims'),
        (N'competitive_supports'),
        (N'price_alerts'), (N'support_conversations'), (N'support_events')
        ) AS required(table_name)
        WHERE OBJECT_ID(N'dbo.'+required.table_name,N'U') IS NULL
    )
        THROW 51000, N'Missing required PCGearStore table; upgrade rolled back.', 1;
    COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
SELECT COUNT(*) AS TotalTables
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_TYPE='BASE TABLE' AND TABLE_SCHEMA='dbo';
SELECT name AS competitive_table FROM sys.tables
WHERE schema_id=SCHEMA_ID('dbo') AND name IN
('competitive_campaigns','competitive_claims','competitive_supports','price_alerts');
PRINT N'PCGearDB: upgrade completed.';
GO
