--liquibase formatted sql

--changeset dmitry-ur:insert-default-roles
INSERT INTO roles (name)
VALUES ('ROLE_ADMIN'),
       ('ROLE_USER');
--rollback DELETE FROM roles WHERE name IN ('ROLE_ADMIN', 'ROLE_USER');

--changeset dmitry-ur:normalize-role-names
UPDATE roles SET name = 'ADMIN' WHERE name = 'ROLE_ADMIN';
UPDATE roles SET name = 'USER' WHERE name = 'ROLE_USER';
INSERT INTO roles (name) VALUES ('MANAGER'), ('COURIER');
--rollback DELETE FROM roles WHERE name IN ('MANAGER', 'COURIER'); UPDATE roles SET name = 'ROLE_ADMIN' WHERE name = 'ADMIN'; UPDATE roles SET name = 'ROLE_USER' WHERE name = 'USER';