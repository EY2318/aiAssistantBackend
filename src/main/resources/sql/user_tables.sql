CREATE SCHEMA IF NOT EXISTS ai_assistant;
-- 用户表
CREATE TABLE IF NOT EXISTS ai_assistant.users (
          id BIGSERIAL PRIMARY KEY,
          username VARCHAR(50) NOT NULL UNIQUE,
          password VARCHAR(255) NOT NULL,
          email VARCHAR(100) NOT NULL UNIQUE,
          phone VARCHAR(20),
          role VARCHAR(20) DEFAULT 'USER',
          status SMALLINT DEFAULT 1,
          created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
          updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_users_username ON ai_assistant.users(username);
CREATE INDEX IF NOT EXISTS idx_users_email ON ai_assistant.users(email);
CREATE INDEX IF NOT EXISTS idx_users_role ON ai_assistant.users(role);