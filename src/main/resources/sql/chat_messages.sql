-- 会话消息表
CREATE TABLE IF NOT EXISTS ai_assistant.chat_messages (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,                    -- 用户 ID，作为记忆隔离的标识
    session_id VARCHAR(500),                    -- 会话 ID（可选，用于同一用户的多会话支持）
    messages_json JSONB NOT NULL,               -- 消息 JSON 数据（保存最近的 10 条消息，用于记忆窗口）
    message_count INTEGER DEFAULT 0,            -- 当前保存的消息数量（记忆窗口大小）
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_chat_messages_user FOREIGN KEY (user_id) REFERENCES ai_assistant.users(id) ON DELETE CASCADE
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_chat_messages_user_id ON ai_assistant.chat_messages(user_id);
CREATE INDEX IF NOT EXISTS idx_chat_messages_session_id ON ai_assistant.chat_messages(session_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_chat_messages_user_session ON ai_assistant.chat_messages(user_id, session_id) WHERE session_id IS NOT NULL;

-- 为单会话模式创建唯一索引
CREATE UNIQUE INDEX IF NOT EXISTS idx_chat_messages_user_single ON ai_assistant.chat_messages(user_id) WHERE session_id IS NULL;

-- 添加注释
COMMENT ON TABLE ai_assistant.chat_messages IS '用户会话消息存储表';
COMMENT ON COLUMN ai_assistant.chat_messages.user_id IS '用户 ID，作为 memoryId 使用';
COMMENT ON COLUMN ai_assistant.chat_messages.session_id IS '会话 ID，支持同一用户的多会话场景';
COMMENT ON COLUMN ai_assistant.chat_messages.messages_json IS '存储序列化后的聊天消息列表（仅保留最近的 10 条，用于记忆窗口）';
COMMENT ON COLUMN ai_assistant.chat_messages.message_count IS '当前保存的消息数量（记忆窗口大小，通常为 10）';


-- 添加完整的唯一约束（覆盖所有记录，包括 session_id 为 NULL 的情况）
-- 使用 DO 块来避免重复添加约束时报错
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint 
        WHERE conname = 'unique_user_session' 
        AND conrelid = 'ai_assistant.chat_messages'::regclass
    ) THEN
        -- 先删除可能存在的索引
        DROP INDEX IF EXISTS idx_chat_messages_user_session CASCADE;
        DROP INDEX IF EXISTS idx_chat_messages_user_single CASCADE;
        
        -- 添加唯一约束
        ALTER TABLE ai_assistant.chat_messages
        ADD CONSTRAINT unique_user_session
        UNIQUE (user_id, session_id);
    END IF;
END $$;
