-- Run on the selected PCGear database after backup. No seed or password changes.
SET XACT_ABORT ON;
BEGIN TRY
 BEGIN TRANSACTION;
 IF OBJECT_ID('dbo.users') IS NULL OR OBJECT_ID('dbo.messages') IS NULL
    THROW 50001, 'Select a PCGear database first', 1;
 IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID('dbo.users')
            AND name='ck_users_role' AND definition NOT LIKE '%STAFF%')
    ALTER TABLE dbo.users DROP CONSTRAINT ck_users_role;
 IF OBJECT_ID('dbo.ck_users_role') IS NULL
    ALTER TABLE dbo.users WITH CHECK ADD CONSTRAINT ck_users_role CHECK(role IN ('ADMIN','STAFF','USER'));
 IF COL_LENGTH('dbo.users','session_version') IS NULL
    ALTER TABLE dbo.users ADD session_version INT NOT NULL DEFAULT 0;
 IF OBJECT_ID('dbo.support_conversations') IS NULL
 BEGIN
    CREATE TABLE dbo.support_conversations (
        id INT IDENTITY PRIMARY KEY,
        customer_id INT NOT NULL UNIQUE REFERENCES dbo.users(id),
        assigned_staff_id INT REFERENCES dbo.users(id),
        status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        started_at DATETIME2,
        first_reply_at DATETIME2,
        closed_at DATETIME2,
        transfer_note NVARCHAR(250),
        CHECK ((status='OPEN' AND assigned_staff_id IS NULL AND closed_at IS NULL)
            OR (status='IN_PROGRESS' AND assigned_staff_id IS NOT NULL AND closed_at IS NULL)
            OR (status='CLOSED' AND assigned_staff_id IS NOT NULL AND closed_at IS NOT NULL))
    );
    CREATE INDEX ix_support_queue ON dbo.support_conversations(status,assigned_staff_id,updated_at);
 END
 IF OBJECT_ID('dbo.support_events') IS NULL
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
 IF COL_LENGTH('dbo.messages','conversation_id') IS NULL
    ALTER TABLE dbo.messages ADD conversation_id INT NULL;
 IF OBJECT_ID('dbo.fk_message_thread') IS NULL
    EXEC('ALTER TABLE dbo.messages ADD CONSTRAINT fk_message_thread FOREIGN KEY(conversation_id) REFERENCES dbo.support_conversations(id)');
 IF NOT EXISTS(SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID('dbo.messages') AND name='ix_thread_messages')
    EXEC('CREATE INDEX ix_thread_messages ON dbo.messages(conversation_id,id)');
 EXEC(N'
    INSERT INTO dbo.support_conversations(customer_id,created_at,updated_at)
    SELECT u.id,MIN(m.created_at),MAX(m.created_at)
    FROM dbo.messages m JOIN dbo.users u ON u.id=CASE WHEN m.type=0 THEN m.sender_id ELSE m.receiver_id END
    WHERE u.role=''USER'' AND NOT EXISTS(SELECT 1 FROM dbo.support_conversations c WHERE c.customer_id=u.id)
    GROUP BY u.id;
    UPDATE m SET conversation_id=c.id FROM dbo.messages m JOIN dbo.support_conversations c
      ON c.customer_id=CASE WHEN m.type=0 THEN m.sender_id ELSE m.receiver_id END
      WHERE m.conversation_id IS NULL;');
 COMMIT;
END TRY
BEGIN CATCH
 IF @@TRANCOUNT>0 ROLLBACK;
 THROW;
END CATCH;
GO
