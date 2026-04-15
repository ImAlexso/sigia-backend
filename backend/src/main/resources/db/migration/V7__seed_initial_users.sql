INSERT INTO users (first_name, last_name, email, password_hash, team_id)
SELECT 'Admin', 'System', 'admin@incidencias.com', '$2a$10$8G10pRAmwwQPdVIVF3xNneKrKZnD5Tz83IoTyUIUuI73ruvrWvRni', NULL
    WHERE NOT EXISTS (
    SELECT 1 FROM users WHERE email = 'admin@incidencias.com'
);

INSERT INTO users (first_name, last_name, email, password_hash, team_id)
SELECT 'Mario', 'Manager', 'manager-it@incidencias.com', '$2a$10$0OBNA13zr1HbegFyJI47tOdXjM66J8OABXwcwI0D77gMO/0i.2.9e', t.id
FROM teams t
WHERE t.name = 'IT_SUPPORT'
  AND NOT EXISTS (SELECT 1 FROM users WHERE email = 'manager-it@incidencias.com');

INSERT INTO users (first_name, last_name, email, password_hash, team_id)
SELECT 'Nora', 'Manager', 'manager-network@incidencias.com', '$2a$10$0OBNA13zr1HbegFyJI47tOdXjM66J8OABXwcwI0D77gMO/0i.2.9e', t.id
FROM teams t
WHERE t.name = 'NETWORK'
  AND NOT EXISTS (SELECT 1 FROM users WHERE email = 'manager-network@incidencias.com');

INSERT INTO users (first_name, last_name, email, password_hash, team_id)
SELECT 'Sergio', 'Manager', 'manager-systems@incidencias.com', '$2a$10$0OBNA13zr1HbegFyJI47tOdXjM66J8OABXwcwI0D77gMO/0i.2.9e', t.id
FROM teams t
WHERE t.name = 'SYSTEMS'
  AND NOT EXISTS (SELECT 1 FROM users WHERE email = 'manager-systems@incidencias.com');

INSERT INTO users (first_name, last_name, email, password_hash, team_id)
SELECT 'Lucia', 'Manager', 'manager-devops@incidencias.com', '$2a$10$0OBNA13zr1HbegFyJI47tOdXjM66J8OABXwcwI0D77gMO/0i.2.9e', t.id
FROM teams t
WHERE t.name = 'DEVOPS'
  AND NOT EXISTS (SELECT 1 FROM users WHERE email = 'manager-devops@incidencias.com');

INSERT INTO users (first_name, last_name, email, password_hash, team_id)
SELECT v.first_name, v.last_name, v.email, '$2a$10$zPOxEK6y49Z1OjYoLweRheejh7K//wUS2qJqEoZgd/TaeVlwPcbIG', t.id
FROM (VALUES
          ('Laura', 'Tecnico', 'tecnico1@incidencias.com', 'IT_SUPPORT'),
          ('Carlos', 'Tecnico', 'tecnico2@incidencias.com', 'IT_SUPPORT'),
          ('Ana', 'Tecnico', 'tecnico3@incidencias.com', 'IT_SUPPORT'),
          ('Pablo', 'Tecnico', 'tecnico4@incidencias.com', 'NETWORK'),
          ('Elena', 'Tecnico', 'tecnico5@incidencias.com', 'NETWORK'),
          ('David', 'Tecnico', 'tecnico6@incidencias.com', 'NETWORK'),
          ('Marta', 'Tecnico', 'tecnico7@incidencias.com', 'SYSTEMS'),
          ('Javier', 'Tecnico', 'tecnico8@incidencias.com', 'SYSTEMS'),
          ('Claudia', 'Tecnico', 'tecnico9@incidencias.com', 'SYSTEMS'),
          ('Raul', 'Tecnico', 'tecnico10@incidencias.com', 'DEVOPS'),
          ('Irene', 'Tecnico', 'tecnico11@incidencias.com', 'DEVOPS'),
          ('Victor', 'Tecnico', 'tecnico12@incidencias.com', 'DEVOPS')
     ) v(first_name, last_name, email, team_name)
         JOIN teams t ON t.name = v.team_name
WHERE NOT EXISTS (
    SELECT 1 FROM users u WHERE u.email = v.email
);

-- ADMIN role
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
         JOIN roles r ON r.name = 'ADMIN'
WHERE u.email = 'admin@incidencias.com'
  AND NOT EXISTS (
    SELECT 1
    FROM user_roles ur
    WHERE ur.user_id = u.id
      AND ur.role_id = r.id
);

-- MANAGER roles
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
         JOIN roles r ON r.name = 'MANAGER'
WHERE u.email IN (
                  'manager-it@incidencias.com',
                  'manager-network@incidencias.com',
                  'manager-systems@incidencias.com',
                  'manager-devops@incidencias.com'
    )
  AND NOT EXISTS (
    SELECT 1
    FROM user_roles ur
    WHERE ur.user_id = u.id
      AND ur.role_id = r.id
);

-- TECHNICIAN roles
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
         JOIN roles r ON r.name = 'TECHNICIAN'
WHERE u.email IN (
                  'tecnico1@incidencias.com',
                  'tecnico2@incidencias.com',
                  'tecnico3@incidencias.com',
                  'tecnico4@incidencias.com',
                  'tecnico5@incidencias.com',
                  'tecnico6@incidencias.com',
                  'tecnico7@incidencias.com',
                  'tecnico8@incidencias.com',
                  'tecnico9@incidencias.com',
                  'tecnico10@incidencias.com',
                  'tecnico11@incidencias.com',
                  'tecnico12@incidencias.com'
    )
  AND NOT EXISTS (
    SELECT 1
    FROM user_roles ur
    WHERE ur.user_id = u.id
      AND ur.role_id = r.id
);

-- Assign one manager to each team
UPDATE t
SET manager_user_id = u.id
    FROM teams t
JOIN users u ON u.email = 'manager-it@incidencias.com'
WHERE t.name = 'IT_SUPPORT';

UPDATE t
SET manager_user_id = u.id
    FROM teams t
JOIN users u ON u.email = 'manager-network@incidencias.com'
WHERE t.name = 'NETWORK';

UPDATE t
SET manager_user_id = u.id
    FROM teams t
JOIN users u ON u.email = 'manager-systems@incidencias.com'
WHERE t.name = 'SYSTEMS';

UPDATE t
SET manager_user_id = u.id
    FROM teams t
JOIN users u ON u.email = 'manager-devops@incidencias.com'
WHERE t.name = 'DEVOPS';