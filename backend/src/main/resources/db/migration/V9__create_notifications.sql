CREATE TABLE notifications (
                               id BIGINT IDENTITY(1,1) PRIMARY KEY,
                               user_id BIGINT NOT NULL,
                               incident_id BIGINT NULL,
                               type NVARCHAR(50) NOT NULL,
                               title NVARCHAR(150) NOT NULL,
                               body NVARCHAR(500) NOT NULL,
                               is_read BIT NOT NULL CONSTRAINT DF_notifications_is_read DEFAULT 0,
                               read_at DATETIME2 NULL,
                               target_url NVARCHAR(255) NULL,
                               is_deleted BIT NOT NULL CONSTRAINT DF_notifications_is_deleted DEFAULT 0,
                               deleted_at DATETIME2 NULL,
                               created_at DATETIME2 NOT NULL CONSTRAINT DF_notifications_created_at DEFAULT SYSDATETIME(),
                               updated_at DATETIME2 NOT NULL CONSTRAINT DF_notifications_updated_at DEFAULT SYSDATETIME(),

                               CONSTRAINT FK_notifications_user
                                   FOREIGN KEY (user_id) REFERENCES users(id),

                               CONSTRAINT FK_notifications_incident
                                   FOREIGN KEY (incident_id) REFERENCES incidents(id),

                               CONSTRAINT CK_notifications_type CHECK (type IN (
                                                                                'INCIDENT_CREATED',
                                                                                'STATUS_CHANGED',
                                                                                'MESSAGE_PUBLIC',
                                                                                'MESSAGE_INTERNAL',
                                                                                'ATTACHMENT_UPLOADED',
                                                                                'PRIORITY_CHANGED',
                                                                                'TEAM_CHANGED',
                                                                                'TECHNICIAN_ASSIGNED',
                                                                                'ASSIGNEE_REMOVED',
                                                                                'INCIDENT_RESOLVED',
                                                                                'INCIDENT_CLOSED'
                                   ))
);

CREATE INDEX IX_notifications_user_created_at
    ON notifications(user_id, created_at DESC);

CREATE INDEX IX_notifications_user_read_deleted
    ON notifications(user_id, is_read, is_deleted);

CREATE INDEX IX_notifications_incident_id
    ON notifications(incident_id);