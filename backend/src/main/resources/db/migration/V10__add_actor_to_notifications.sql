ALTER TABLE notifications ADD actor_id BIGINT NULL;
ALTER TABLE notifications ADD actor_email NVARCHAR(255) NULL;
ALTER TABLE notifications ADD actor_name NVARCHAR(150) NULL;

CREATE INDEX IX_notifications_actor_id
    ON notifications(actor_id);