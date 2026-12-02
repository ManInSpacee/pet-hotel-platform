CREATE TABLE roles (
    name VARCHAR(10) PRIMARY KEY
);
INSERT INTO roles(name) VALUES ('VIEWER'), ('MANAGER'), ('ADMIN');
ALTER TABLE user_accounts ADD CONSTRAINT fk_user_accounts_role
    FOREIGN KEY (role) REFERENCES roles(name);
ALTER TABLE user_accounts ADD COLUMN display_name VARCHAR(100);
UPDATE user_accounts SET display_name = username;
ALTER TABLE user_accounts ALTER COLUMN display_name SET NOT NULL;
