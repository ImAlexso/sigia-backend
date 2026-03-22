CREATE TABLE roles (
                       id BIGINT IDENTITY(1,1) PRIMARY KEY,
                       name NVARCHAR(50) NOT NULL,
                       description NVARCHAR(255) NULL,
                       active BIT NOT NULL CONSTRAINT DF_roles_active DEFAULT 1,
                       created_at DATETIME2 NOT NULL CONSTRAINT DF_roles_created_at DEFAULT SYSDATETIME(),
                       updated_at DATETIME2 NOT NULL CONSTRAINT DF_roles_updated_at DEFAULT SYSDATETIME(),
                       CONSTRAINT UQ_roles_name UNIQUE (name)
);

CREATE TABLE teams (
                       id BIGINT IDENTITY(1,1) PRIMARY KEY,
                       name NVARCHAR(100) NOT NULL,
                       description NVARCHAR(255) NULL,
                       active BIT NOT NULL CONSTRAINT DF_teams_active DEFAULT 1,
                       created_at DATETIME2 NOT NULL CONSTRAINT DF_teams_created_at DEFAULT SYSDATETIME(),
                       updated_at DATETIME2 NOT NULL CONSTRAINT DF_teams_updated_at DEFAULT SYSDATETIME(),
                       CONSTRAINT UQ_teams_name UNIQUE (name)
);

CREATE TABLE categories (
                            id BIGINT IDENTITY(1,1) PRIMARY KEY,
                            name NVARCHAR(100) NOT NULL,
                            description NVARCHAR(255) NULL,
                            active BIT NOT NULL CONSTRAINT DF_categories_active DEFAULT 1,
                            created_at DATETIME2 NOT NULL CONSTRAINT DF_categories_created_at DEFAULT SYSDATETIME(),
                            updated_at DATETIME2 NOT NULL CONSTRAINT DF_categories_updated_at DEFAULT SYSDATETIME(),
                            CONSTRAINT UQ_categories_name UNIQUE (name)
);

CREATE TABLE priorities (
                            id BIGINT IDENTITY(1,1) PRIMARY KEY,
                            name NVARCHAR(50) NOT NULL,
                            level INT NOT NULL,
                            description NVARCHAR(255) NULL,
                            active BIT NOT NULL CONSTRAINT DF_priorities_active DEFAULT 1,
                            created_at DATETIME2 NOT NULL CONSTRAINT DF_priorities_created_at DEFAULT SYSDATETIME(),
                            updated_at DATETIME2 NOT NULL CONSTRAINT DF_priorities_updated_at DEFAULT SYSDATETIME(),
                            CONSTRAINT UQ_priorities_name UNIQUE (name),
                            CONSTRAINT UQ_priorities_level UNIQUE (level),
                            CONSTRAINT CK_priorities_level_positive CHECK (level > 0)
);

CREATE TABLE incident_statuses (
                                   id BIGINT IDENTITY(1,1) PRIMARY KEY,
                                   name NVARCHAR(50) NOT NULL,
                                   description NVARCHAR(255) NULL,
                                   active BIT NOT NULL CONSTRAINT DF_incident_statuses_active DEFAULT 1,
                                   created_at DATETIME2 NOT NULL CONSTRAINT DF_incident_statuses_created_at DEFAULT SYSDATETIME(),
                                   updated_at DATETIME2 NOT NULL CONSTRAINT DF_incident_statuses_updated_at DEFAULT SYSDATETIME(),
                                   CONSTRAINT UQ_incident_statuses_name UNIQUE (name)
);

CREATE TABLE users (
                       id BIGINT IDENTITY(1,1) PRIMARY KEY,
                       first_name NVARCHAR(100) NOT NULL,
                       last_name NVARCHAR(150) NOT NULL,
                       email NVARCHAR(255) NOT NULL,
                       password_hash NVARCHAR(255) NOT NULL,
                       active BIT NOT NULL CONSTRAINT DF_users_active DEFAULT 1,
                       team_id BIGINT NULL,
                       created_at DATETIME2 NOT NULL CONSTRAINT DF_users_created_at DEFAULT SYSDATETIME(),
                       updated_at DATETIME2 NOT NULL CONSTRAINT DF_users_updated_at DEFAULT SYSDATETIME(),
                       CONSTRAINT UQ_users_email UNIQUE (email),
                       CONSTRAINT FK_users_team FOREIGN KEY (team_id) REFERENCES teams(id)
);

CREATE TABLE user_roles (
                            id BIGINT IDENTITY(1,1) PRIMARY KEY,
                            user_id BIGINT NOT NULL,
                            role_id BIGINT NOT NULL,
                            created_at DATETIME2 NOT NULL CONSTRAINT DF_user_roles_created_at DEFAULT SYSDATETIME(),
                            CONSTRAINT FK_user_roles_user FOREIGN KEY (user_id) REFERENCES users(id),
                            CONSTRAINT FK_user_roles_role FOREIGN KEY (role_id) REFERENCES roles(id),
                            CONSTRAINT UQ_user_roles_user_role UNIQUE (user_id, role_id)
);

CREATE TABLE incidents (
                           id BIGINT IDENTITY(1,1) PRIMARY KEY,
                           reference_code NVARCHAR(50) NOT NULL,
                           title NVARCHAR(255) NOT NULL,
                           description NVARCHAR(MAX) NOT NULL,

                           created_by_user_id BIGINT NOT NULL,
                           assigned_technician_id BIGINT NULL,
                           current_team_id BIGINT NOT NULL,
                           category_id BIGINT NOT NULL,
                           priority_id BIGINT NOT NULL,
                           status_id BIGINT NOT NULL,

                           ai_suggested_category_id BIGINT NULL,
                           ai_suggested_priority_id BIGINT NULL,
                           ai_suggested_team_id BIGINT NULL,
                           ai_classification_summary NVARCHAR(1000) NULL,

                           resolved_at DATETIME2 NULL,
                           closed_at DATETIME2 NULL,

                           created_at DATETIME2 NOT NULL CONSTRAINT DF_incidents_created_at DEFAULT SYSDATETIME(),
                           updated_at DATETIME2 NOT NULL CONSTRAINT DF_incidents_updated_at DEFAULT SYSDATETIME(),

                           CONSTRAINT UQ_incidents_reference_code UNIQUE (reference_code),

                           CONSTRAINT FK_incidents_created_by_user FOREIGN KEY (created_by_user_id) REFERENCES users(id),
                           CONSTRAINT FK_incidents_assigned_technician FOREIGN KEY (assigned_technician_id) REFERENCES users(id),
                           CONSTRAINT FK_incidents_current_team FOREIGN KEY (current_team_id) REFERENCES teams(id),
                           CONSTRAINT FK_incidents_category FOREIGN KEY (category_id) REFERENCES categories(id),
                           CONSTRAINT FK_incidents_priority FOREIGN KEY (priority_id) REFERENCES priorities(id),
                           CONSTRAINT FK_incidents_status FOREIGN KEY (status_id) REFERENCES incident_statuses(id),
                           CONSTRAINT FK_incidents_ai_suggested_category FOREIGN KEY (ai_suggested_category_id) REFERENCES categories(id),
                           CONSTRAINT FK_incidents_ai_suggested_priority FOREIGN KEY (ai_suggested_priority_id) REFERENCES priorities(id),
                           CONSTRAINT FK_incidents_ai_suggested_team FOREIGN KEY (ai_suggested_team_id) REFERENCES teams(id)
);

CREATE TABLE incident_messages (
                                   id BIGINT IDENTITY(1,1) PRIMARY KEY,
                                   incident_id BIGINT NOT NULL,
                                   author_user_id BIGINT NOT NULL,
                                   message NVARCHAR(MAX) NOT NULL,
                                   visibility NVARCHAR(20) NOT NULL,
                                   created_at DATETIME2 NOT NULL CONSTRAINT DF_incident_messages_created_at DEFAULT SYSDATETIME(),
                                   updated_at DATETIME2 NOT NULL CONSTRAINT DF_incident_messages_updated_at DEFAULT SYSDATETIME(),

                                   CONSTRAINT FK_incident_messages_incident FOREIGN KEY (incident_id) REFERENCES incidents(id),
                                   CONSTRAINT FK_incident_messages_author FOREIGN KEY (author_user_id) REFERENCES users(id),
                                   CONSTRAINT CK_incident_messages_visibility CHECK (visibility IN ('PUBLIC', 'INTERNAL'))
);

CREATE TABLE attachments (
                             id BIGINT IDENTITY(1,1) PRIMARY KEY,
                             incident_id BIGINT NOT NULL,
                             uploaded_by_user_id BIGINT NOT NULL,
                             attachment_type NVARCHAR(30) NOT NULL,
                             blob_name NVARCHAR(500) NOT NULL,
                             original_file_name NVARCHAR(500) NOT NULL,
                             content_type NVARCHAR(100) NOT NULL,
                             file_size BIGINT NOT NULL,
                             is_deleted BIT NOT NULL CONSTRAINT DF_attachments_is_deleted DEFAULT 0,
                             deleted_at DATETIME2 NULL,
                             deleted_by_user_id BIGINT NULL,
                             created_at DATETIME2 NOT NULL CONSTRAINT DF_attachments_created_at DEFAULT SYSDATETIME(),
                             updated_at DATETIME2 NOT NULL CONSTRAINT DF_attachments_updated_at DEFAULT SYSDATETIME(),

                             CONSTRAINT FK_attachments_incident FOREIGN KEY (incident_id) REFERENCES incidents(id),
                             CONSTRAINT FK_attachments_uploaded_by FOREIGN KEY (uploaded_by_user_id) REFERENCES users(id),
                             CONSTRAINT FK_attachments_deleted_by FOREIGN KEY (deleted_by_user_id) REFERENCES users(id),
                             CONSTRAINT CK_attachments_type CHECK (attachment_type IN ('USER_EVIDENCE', 'TECHNICIAN_EVIDENCE', 'MANAGER_EVIDENCE', 'OTHER')),
                             CONSTRAINT CK_attachments_file_size_non_negative CHECK (file_size >= 0)
);

CREATE TABLE incident_events (
                                 id BIGINT IDENTITY(1,1) PRIMARY KEY,
                                 incident_id BIGINT NOT NULL,
                                 performed_by_user_id BIGINT NOT NULL,
                                 event_type NVARCHAR(50) NOT NULL,
                                 event_description NVARCHAR(1000) NOT NULL,
                                 old_value NVARCHAR(1000) NULL,
                                 new_value NVARCHAR(1000) NULL,
                                 created_at DATETIME2 NOT NULL CONSTRAINT DF_incident_events_created_at DEFAULT SYSDATETIME(),

                                 CONSTRAINT FK_incident_events_incident FOREIGN KEY (incident_id) REFERENCES incidents(id),
                                 CONSTRAINT FK_incident_events_performed_by FOREIGN KEY (performed_by_user_id) REFERENCES users(id),
                                 CONSTRAINT CK_incident_events_type CHECK (event_type IN (
                                                                                          'INCIDENT_CREATED',
                                                                                          'AI_CLASSIFICATION_ATTEMPTED',
                                                                                          'AI_CLASSIFICATION_APPLIED',
                                                                                          'AI_CLASSIFICATION_FAILED',
                                                                                          'TEAM_ASSIGNED',
                                                                                          'TECHNICIAN_ASSIGNED',
                                                                                          'ASSIGNEE_REMOVED',
                                                                                          'STATUS_CHANGED',
                                                                                          'PRIORITY_CHANGED',
                                                                                          'TEAM_CHANGED',
                                                                                          'MESSAGE_ADDED',
                                                                                          'ATTACHMENT_UPLOADED',
                                                                                          'ATTACHMENT_DELETED',
                                                                                          'INCIDENT_RESOLVED',
                                                                                          'INCIDENT_CLOSED'
                                     ))
);

ALTER TABLE teams
    ADD manager_user_id BIGINT NULL;

ALTER TABLE teams
    ADD CONSTRAINT FK_teams_manager_user
        FOREIGN KEY (manager_user_id) REFERENCES users(id);

CREATE UNIQUE INDEX IX_teams_manager_user_not_null
    ON teams(manager_user_id)
    WHERE manager_user_id IS NOT NULL;

CREATE INDEX IX_users_team_id ON users(team_id);
CREATE INDEX IX_user_roles_user_id ON user_roles(user_id);
CREATE INDEX IX_user_roles_role_id ON user_roles(role_id);

CREATE INDEX IX_incidents_created_by_user_id ON incidents(created_by_user_id);
CREATE INDEX IX_incidents_assigned_technician_id ON incidents(assigned_technician_id);
CREATE INDEX IX_incidents_current_team_id ON incidents(current_team_id);
CREATE INDEX IX_incidents_category_id ON incidents(category_id);
CREATE INDEX IX_incidents_priority_id ON incidents(priority_id);
CREATE INDEX IX_incidents_status_id ON incidents(status_id);
CREATE INDEX IX_incidents_created_at ON incidents(created_at);
CREATE INDEX IX_incidents_team_status ON incidents(current_team_id, status_id);
CREATE INDEX IX_incidents_technician_status ON incidents(assigned_technician_id, status_id);

CREATE INDEX IX_incident_messages_incident_id ON incident_messages(incident_id);
CREATE INDEX IX_incident_messages_author_user_id ON incident_messages(author_user_id);

CREATE INDEX IX_attachments_incident_id ON attachments(incident_id);
CREATE INDEX IX_attachments_uploaded_by_user_id ON attachments(uploaded_by_user_id);

CREATE INDEX IX_incident_events_incident_id ON incident_events(incident_id);
CREATE INDEX IX_incident_events_performed_by_user_id ON incident_events(performed_by_user_id);
