-- Usuarios estándar (clientes / empleados que crean incidencias)

INSERT INTO users (first_name, last_name, email, password_hash, team_id)
SELECT v.first_name, v.last_name, v.email, '$2a$10$FU5RiRfvuTs/d8rRdsBqtuppbRsHUiFoBcA/oQKxx/AimezoR9L4m', NULL
FROM (VALUES
          ('Alejandro', 'User', 'user1@incidencias.com'),
          ('Beatriz', 'User', 'user2@incidencias.com'),
          ('Carmen', 'User', 'user3@incidencias.com'),
          ('Diego', 'User', 'user4@incidencias.com'),
          ('Eva', 'User', 'user5@incidencias.com'),
          ('Fernando', 'User', 'user6@incidencias.com'),
          ('Gabriela', 'User', 'user7@incidencias.com'),
          ('Hector', 'User', 'user8@incidencias.com'),
          ('Isabel', 'User', 'user9@incidencias.com'),
          ('Jorge', 'User', 'user10@incidencias.com')
     ) v(first_name, last_name, email)
WHERE NOT EXISTS (
    SELECT 1
    FROM users u
    WHERE u.email = v.email
);

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
         JOIN roles r ON r.name = 'USER'
WHERE u.email IN (
                  'user1@incidencias.com',
                  'user2@incidencias.com',
                  'user3@incidencias.com',
                  'user4@incidencias.com',
                  'user5@incidencias.com',
                  'user6@incidencias.com',
                  'user7@incidencias.com',
                  'user8@incidencias.com',
                  'user9@incidencias.com',
                  'user10@incidencias.com'
    )
  AND NOT EXISTS (
    SELECT 1
    FROM user_roles ur
    WHERE ur.user_id = u.id
      AND ur.role_id = r.id
);
