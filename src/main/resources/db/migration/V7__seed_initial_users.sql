INSERT INTO users (first_name, last_name, email, password_hash, team_id)
VALUES
    ('Admin', 'System', 'admin@incidencias.com', 'admin123', NULL),
    ('Mario', 'Manager', 'manager@incidencias.com', 'manager123', 1),
    ('Laura', 'Tecnico', 'tecnico1@incidencias.com', 'tecnico123', 1),
    ('Carlos', 'Tecnico', 'tecnico2@incidencias.com', 'tecnico123', 2);

-- Admin
INSERT INTO user_roles (user_id, role_id)
VALUES (1, 4);

-- Manager
INSERT INTO user_roles (user_id, role_id)
VALUES (2, 3);

-- Técnicos
INSERT INTO user_roles (user_id, role_id)
VALUES
    (3, 2),
    (4, 2);

UPDATE teams
SET manager_user_id = 2
WHERE id = 1;