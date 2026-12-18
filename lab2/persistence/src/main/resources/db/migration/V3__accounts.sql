ALTER TABLE users ADD COLUMN email VARCHAR(254);
-- Users from V2 have no password, so they stay disabled and cannot sign in.
ALTER TABLE users ADD COLUMN enabled BOOLEAN DEFAULT FALSE NOT NULL;
-- SHA-256 of the code from the confirmation letter; empty once the account is confirmed.
ALTER TABLE users ADD COLUMN confirmation_hash VARCHAR(64);
ALTER TABLE users ADD COLUMN confirmation_expires_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE users ADD CONSTRAINT users_confirmation_uq UNIQUE (confirmation_hash);
