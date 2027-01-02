-- Select the intended PCGear catalog after backup. No seed or business data updates.
SET XACT_ABORT ON;
BEGIN TRY
    BEGIN TRANSACTION;
    IF OBJECT_ID('dbo.orders') IS NULL OR OBJECT_ID('dbo.transaction_histories') IS NULL
        THROW 50101, 'Select a PCGear database first', 1;
    IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE object_id=OBJECT_ID('dbo.ck_orders_payment_method')
               AND definition NOT LIKE '%BANK_TRANSFER%')
        ALTER TABLE dbo.orders DROP CONSTRAINT ck_orders_payment_method;
    IF OBJECT_ID('dbo.ck_orders_payment_method') IS NULL
        ALTER TABLE dbo.orders WITH CHECK ADD CONSTRAINT ck_orders_payment_method
            CHECK (payment_method IN ('COD','MOMO','BANK_TRANSFER'));
    IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE object_id=OBJECT_ID('dbo.ck_orders_payment_status')
               AND (definition NOT LIKE '%PENDING_VERIFICATION%' OR definition NOT LIKE '%REFUND_PENDING%'))
        ALTER TABLE dbo.orders DROP CONSTRAINT ck_orders_payment_status;
    IF OBJECT_ID('dbo.ck_orders_payment_status') IS NULL
        ALTER TABLE dbo.orders WITH CHECK ADD CONSTRAINT ck_orders_payment_status
            CHECK (payment_status IN ('PENDING','PAID','UNPAID','FAILED','CANCELLED','REFUNDED','PENDING_VERIFICATION','REFUND_PENDING'));
    IF COL_LENGTH('dbo.orders','reported_at') IS NULL
        ALTER TABLE dbo.orders ADD reported_at DATETIME2 NULL;
    IF COL_LENGTH('dbo.transaction_histories','actor_id') IS NULL
        ALTER TABLE dbo.transaction_histories ADD actor_id INT NULL CONSTRAINT fk_tx_actor REFERENCES dbo.users(id);
    IF COL_LENGTH('dbo.transaction_histories','bank_action') IS NULL
        ALTER TABLE dbo.transaction_histories ADD bank_action VARCHAR(24) NULL;
    IF COL_LENGTH('dbo.transaction_histories','bank_note') IS NULL
        ALTER TABLE dbo.transaction_histories ADD bank_note NVARCHAR(500) NULL;
    IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID('dbo.transaction_histories') AND name='uq_bank_code')
        CREATE UNIQUE INDEX uq_bank_code ON dbo.transaction_histories(transaction_code) WHERE payment_gateway='BANK_TRANSFER';
    COMMIT;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT>0 ROLLBACK;
    THROW;
END CATCH;
GO
