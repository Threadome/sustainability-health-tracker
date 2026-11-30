-- THREAD-27: each saved scan belongs to the user who saved it.
-- Scans saved before accounts existed have no owner (user_id is NULL), so nobody sees them.
-- Deleting a user deletes their scans too.
ALTER TABLE scans ADD COLUMN user_id BIGINT;

ALTER TABLE scans ADD CONSTRAINT fk_scans_user
    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE;

-- History is always "this user's scans, newest first", so index exactly that
CREATE INDEX idx_scans_user_created ON scans (user_id, created_at);