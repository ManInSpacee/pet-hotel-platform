CREATE TABLE user_accounts
(
    id                   UUID PRIMARY KEY,
    username             VARCHAR(20)                                                NOT NULL UNIQUE,
    password_hash        VARCHAR(255)                                               NOT NULL,
    role                 VARCHAR(10) CHECK (role IN ('VIEWER', 'MANAGER', 'ADMIN')) NOT NULL,
    enabled              BOOLEAN                                                    NOT NULL,
    must_change_password BOOLEAN                                                    NOT NULL
);