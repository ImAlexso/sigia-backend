-- Usuarios estándar (clientes / empleados que crean incidencias)

INSERT INTO users (first_name, last_name, email, password_hash, team_id)
VALUES
    ('Ana', 'García', 'user1@incidencias.com', 'user123', NULL),
    ('Luis', 'Martínez', 'user2@incidencias.com', 'user123', NULL),
    ('Sara', 'López', 'user3@incidencias.com', 'user123', NULL),
    ('David', 'Fernández', 'user4@incidencias.com', 'user123', NULL);

-- Asignar rol USER (asumimos role_id = 1)

INSERT INTO user_roles (user_id, role_id)
SELECT id, 1
FROM users
WHERE email IN (
                'user1@incidencias.com',
                'user2@incidencias.com',
                'user3@incidencias.com',
                'user4@incidencias.com'
    );