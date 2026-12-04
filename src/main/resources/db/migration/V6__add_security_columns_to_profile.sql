
ALTER TABLE profile
    ADD COLUMN password_hash VARCHAR(100) NOT NULL,
    ADD COLUMN role VARCHAR(20) NOT NULL,
    ADD COLUMN token_version INTEGER NOT NULL DEFAULT 0;

ALTER TABLE profile
    ADD CONSTRAINT ck_profile_role
        CHECK (role IN ('ADMIN', 'ADVERTISER', 'PUBLISHER'));

ALTER TABLE profile
    ADD CONSTRAINT ck_profile_token_version
        CHECK (token_version >= 0);

CREATE UNIQUE INDEX ux_profile_email_lower ON profile (lower(email));

CREATE TABLE admin (
    id BIGINT PRIMARY KEY,

    CONSTRAINT fk_admin_profile
        FOREIGN KEY (id)
        REFERENCES profile(id)
        ON DELETE CASCADE
);
