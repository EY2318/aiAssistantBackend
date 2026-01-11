-- 文档记录表
-- 用于存储用户上传的文档信息，文件保存在磁盘上，数据库只保存路径引用

CREATE TABLE IF NOT EXISTS ai_assistant.document_records (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,                    -- 用户 ID
    file_name VARCHAR(255) NOT NULL,           -- 文件名（原始文件名，不含 UUID）
    file_path VARCHAR(500) NOT NULL,           -- 文件存储路径（磁盘上的完整路径，包含 UUID）
    file_size BIGINT,                           -- 文件大小（字节）
    file_type VARCHAR(50),                      -- 文件类型（application/pdf, text/plain, text/markdown 等）
    is_global BOOLEAN DEFAULT FALSE,            -- 是否为全局文档
    document_id VARCHAR(36) UNIQUE,             -- 文档唯一标识（UUID），用于向量数据库中的元数据过滤和文件名
    status SMALLINT DEFAULT 1,                  -- 状态：1-正常，0-已删除
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_document_records_user FOREIGN KEY (user_id) 
        REFERENCES ai_assistant.users(id) ON DELETE CASCADE
);

-- 创建索引
CREATE INDEX idx_document_records_user_id ON ai_assistant.document_records(user_id);
CREATE INDEX idx_document_records_is_global ON ai_assistant.document_records(is_global);
CREATE INDEX idx_document_records_status ON ai_assistant.document_records(status);
CREATE INDEX idx_document_records_user_status ON ai_assistant.document_records(user_id, status);
CREATE INDEX idx_document_records_document_id ON ai_assistant.document_records(document_id);

-- 添加注释
COMMENT ON TABLE ai_assistant.document_records IS '文档记录表，存储用户上传的文档信息，文件保存在磁盘上';
COMMENT ON COLUMN ai_assistant.document_records.user_id IS '用户 ID';
COMMENT ON COLUMN ai_assistant.document_records.file_name IS '文件名（原始文件名，不含 UUID）';
COMMENT ON COLUMN ai_assistant.document_records.file_path IS '文件存储路径（磁盘上的完整路径，包含 UUID）';
COMMENT ON COLUMN ai_assistant.document_records.file_size IS '文件大小（字节）';
COMMENT ON COLUMN ai_assistant.document_records.file_type IS '文件类型（MIME 类型）';
COMMENT ON COLUMN ai_assistant.document_records.is_global IS '是否为全局文档';
COMMENT ON COLUMN ai_assistant.document_records.document_id IS '文档唯一标识（UUID），用于向量数据库中的元数据过滤和文件名';
COMMENT ON COLUMN ai_assistant.document_records.status IS '状态：1-正常，0-已删除';
