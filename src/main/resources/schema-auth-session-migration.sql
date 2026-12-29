-- Existing baseline project upgrade. Run once against team_knowledge before starting this version.
-- Existing documents and memories stay attached to the non-login "default" legacy owner.

CREATE TABLE IF NOT EXISTS app_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(120) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  created_at DATETIME NOT NULL,
  UNIQUE KEY uk_app_user_username (username)
);

INSERT INTO app_user(username, password_hash, created_at)
VALUES ('default', 'legacy-data-owner-not-a-valid-password-hash', NOW())
ON DUPLICATE KEY UPDATE username = VALUES(username);

ALTER TABLE kb_document
  ADD COLUMN user_id VARCHAR(120) NOT NULL DEFAULT 'default' AFTER id,
  ADD INDEX idx_kb_document_user_created (user_id, created_at),
  ADD CONSTRAINT fk_kb_document_user FOREIGN KEY (user_id) REFERENCES app_user(username) ON DELETE CASCADE;

CREATE TABLE IF NOT EXISTS chat_message (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id VARCHAR(120) NOT NULL,
  session_id VARCHAR(120) NOT NULL,
  role VARCHAR(20) NOT NULL,
  content TEXT NOT NULL,
  created_at DATETIME NOT NULL,
  INDEX idx_chat_message_session (user_id, session_id, created_at, id),
  CONSTRAINT fk_chat_message_user FOREIGN KEY (user_id) REFERENCES app_user(username) ON DELETE CASCADE
);
