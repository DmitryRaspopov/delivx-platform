--liquibase formatted sql

--changeset dmitry-ur:insert-default-roles
INSERT INTO roles (name)
VALUES ('ROLE_ADMIN'),
       ('ROLE_USER');
--rollback DELETE FROM roles WHERE name IN ('ROLE_ADMIN', 'ROLE_USER');