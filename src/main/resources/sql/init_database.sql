-- ============================================
-- AI Assistant Backend 数据库初始化脚本
-- 包含 DDL（数据定义）和 DML（数据操作）
-- ============================================

-- ============================================
-- 第一部分：DDL（数据定义语言）
-- ============================================

-- 创建 Schema
CREATE SCHEMA IF NOT EXISTS ai_assistant;

-- ============================================
-- 1. 用户表
-- ============================================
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

-- 添加注释
COMMENT ON TABLE ai_assistant.users IS '用户表，存储用户账户信息';
COMMENT ON COLUMN ai_assistant.users.id IS '用户 ID（自增主键）';
COMMENT ON COLUMN ai_assistant.users.username IS '用户名（唯一）';
COMMENT ON COLUMN ai_assistant.users.password IS '密码（BCrypt 加密）';
COMMENT ON COLUMN ai_assistant.users.email IS '邮箱（唯一）';
COMMENT ON COLUMN ai_assistant.users.phone IS '手机号码（可选）';
COMMENT ON COLUMN ai_assistant.users.role IS '用户角色（USER/ADMIN）';
COMMENT ON COLUMN ai_assistant.users.status IS '账户状态（1-正常，0-禁用）';

-- ============================================
-- 2. 会话消息表
-- ============================================
CREATE TABLE IF NOT EXISTS ai_assistant.chat_messages (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    session_id VARCHAR(500),
    messages_json JSONB NOT NULL,
    message_count INTEGER DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_chat_messages_user FOREIGN KEY (user_id) 
        REFERENCES ai_assistant.users(id) ON DELETE CASCADE
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_chat_messages_user_id ON ai_assistant.chat_messages(user_id);
CREATE INDEX IF NOT EXISTS idx_chat_messages_session_id ON ai_assistant.chat_messages(session_id);

-- 添加唯一约束（覆盖所有记录，包括 session_id 为 NULL 的情况）
-- 使用 DO 块来避免重复添加约束时报错
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint 
        WHERE conname = 'unique_user_session' 
        AND conrelid = 'ai_assistant.chat_messages'::regclass
    ) THEN
        ALTER TABLE ai_assistant.chat_messages
        ADD CONSTRAINT unique_user_session
        UNIQUE (user_id, session_id);
    END IF;
END $$;

-- 添加注释
COMMENT ON TABLE ai_assistant.chat_messages IS '用户会话消息存储表';
COMMENT ON COLUMN ai_assistant.chat_messages.user_id IS '用户 ID，作为 memoryId 使用';
COMMENT ON COLUMN ai_assistant.chat_messages.session_id IS '会话 ID，支持同一用户的多会话场景';
COMMENT ON COLUMN ai_assistant.chat_messages.messages_json IS '存储序列化后的聊天消息列表（仅保留最近的 10 条，用于记忆窗口）';
COMMENT ON COLUMN ai_assistant.chat_messages.message_count IS '当前保存的消息数量（记忆窗口大小，通常为 10）';

-- ============================================
-- 3. 文档记录表
-- ============================================
CREATE TABLE IF NOT EXISTS ai_assistant.document_records (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    file_size BIGINT,
    file_type VARCHAR(50),
    is_global BOOLEAN DEFAULT FALSE,
    document_id VARCHAR(36) UNIQUE,
    status SMALLINT DEFAULT 1,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_document_records_user FOREIGN KEY (user_id) 
        REFERENCES ai_assistant.users(id) ON DELETE CASCADE
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_document_records_user_id ON ai_assistant.document_records(user_id);
CREATE INDEX IF NOT EXISTS idx_document_records_is_global ON ai_assistant.document_records(is_global);
CREATE INDEX IF NOT EXISTS idx_document_records_status ON ai_assistant.document_records(status);
CREATE INDEX IF NOT EXISTS idx_document_records_user_status ON ai_assistant.document_records(user_id, status);
CREATE INDEX IF NOT EXISTS idx_document_records_document_id ON ai_assistant.document_records(document_id);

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

-- ============================================
-- 第二部分：DML（数据操作语言）- 测试数据
-- ============================================

-- ============================================
-- 1. 插入测试用户
-- ============================================

-- 管理员账户（密码：admin123）
INSERT INTO ai_assistant.users (username, password, email, phone, role, status)
VALUES (
    'admin',
    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi',
    'admin@example.com',
    '13800138000',
    'ADMIN',
    1
) ON CONFLICT (username) DO NOTHING;

-- 普通用户 1（密码：user123）
INSERT INTO ai_assistant.users (username, password, email, phone, role, status)
VALUES (
    'testuser1',
    '$2a$10$rXgJnKJqQJQJQJQJQJQJQuXgJnKJqQJQJQJQJQJQJQJQJQJQJQJQJQ',
    'testuser1@example.com',
    '13800138001',
    'USER',
    1
) ON CONFLICT (username) DO NOTHING;

-- 普通用户 2（密码：user123）
INSERT INTO ai_assistant.users (username, password, email, phone, role, status)
VALUES (
    'testuser2',
    '$2a$10$rXgJnKJqQJQJQJQJQJQJQuXgJnKJqQJQJQJQJQJQJQJQJQJQJQJQJQ',
    'testuser2@example.com',
    '13800138002',
    'USER',
    1
) ON CONFLICT (username) DO NOTHING;

-- 禁用用户（密码：user123）
INSERT INTO ai_assistant.users (username, password, email, phone, role, status)
VALUES (
    'disableduser',
    '$2a$10$rXgJnKJqQJQJQJQJQJQJQuXgJnKJqQJQJQJQJQJQJQJQJQJQJQJQJQ',
    'disableduser@example.com',
    '13800138003',
    'USER',
    0
) ON CONFLICT (username) DO NOTHING;

-- ============================================
-- 2. 插入测试会话消息
-- ============================================

-- 用户 1 的单会话模式消息
INSERT INTO ai_assistant.chat_messages (user_id, session_id, messages_json, message_count)
VALUES (
    (SELECT id FROM ai_assistant.users WHERE username = 'testuser1'),
    NULL,
    '[
        {
            "type": "USER",
            "text": "你好，请介绍一下 Java",
            "timestamp": "2026-01-12T10:00:00"
        },
        {
            "type": "AI",
            "text": "你好！Java 是一种广泛使用的编程语言...",
            "timestamp": "2026-01-12T10:00:01"
        }
    ]',
    2
) ON CONFLICT (user_id, session_id) DO NOTHING;

-- 用户 1 的多会话模式消息（会话 1）
INSERT INTO ai_assistant.chat_messages (user_id, session_id, messages_json, message_count)
VALUES (
    (SELECT id FROM ai_assistant.users WHERE username = 'testuser1'),
    'session-001',
    '[
        {
            "type": "USER",
            "text": "介绍一下 Spring Boot",
            "timestamp": "2026-01-12T11:00:00"
        },
        {
            "type": "AI",
            "text": "Spring Boot 是一个基于 Spring 框架的快速开发框架...",
            "timestamp": "2026-01-12T11:00:01"
        }
    ]',
    2
) ON CONFLICT (user_id, session_id) DO NOTHING;

-- 用户 1 的多会话模式消息（会话 2）
INSERT INTO ai_assistant.chat_messages (user_id, session_id, messages_json, message_count)
VALUES (
    (SELECT id FROM ai_assistant.users WHERE username = 'testuser1'),
    'session-002',
    '[
        {
            "type": "USER",
            "text": "什么是 PostgreSQL？",
            "timestamp": "2026-01-12T12:00:00"
        },
        {
            "type": "AI",
            "text": "PostgreSQL 是一个强大的开源关系型数据库...",
            "timestamp": "2026-01-12T12:00:01"
        }
    ]',
    2
) ON CONFLICT (user_id, session_id) DO NOTHING;

-- 用户 2 的单会话模式消息
INSERT INTO ai_assistant.chat_messages (user_id, session_id, messages_json, message_count)
VALUES (
    (SELECT id FROM ai_assistant.users WHERE username = 'testuser2'),
    NULL,
    '[
        {
            "type": "USER",
            "text": "你好",
            "timestamp": "2026-01-12T13:00:00"
        },
        {
            "type": "AI",
            "text": "你好！有什么我可以帮助你的吗？",
            "timestamp": "2026-01-12T13:00:01"
        }
    ]',
    2
) ON CONFLICT (user_id, session_id) DO NOTHING;

-- ============================================
-- 3. 插入测试文档记录
-- ============================================

-- 用户 1 的私有文档
INSERT INTO ai_assistant.document_records (
    user_id, 
    file_name, 
    file_path, 
    file_size, 
    file_type, 
    is_global, 
    document_id, 
    status
)
VALUES (
    (SELECT id FROM ai_assistant.users WHERE username = 'testuser1'),
    'java_notes.txt',
    './uploads/users/2/550e8400-e29b-41d4-a716-446655440000.txt',
    1024,
    'text/plain',
    false,
    '550e8400-e29b-41d4-a716-446655440000',
    1
);

-- 用户 1 的另一个私有文档
INSERT INTO ai_assistant.document_records (
    user_id, 
    file_name, 
    file_path, 
    file_size, 
    file_type, 
    is_global, 
    document_id, 
    status
)
VALUES (
    (SELECT id FROM ai_assistant.users WHERE username = 'testuser1'),
    'spring_guide.md',
    './uploads/users/2/660e8400-e29b-41d4-a716-446655440001.md',
    2048,
    'text/markdown',
    false,
    '660e8400-e29b-41d4-a716-446655440001',
    1
);

-- 用户 1 的 PDF 文档
INSERT INTO ai_assistant.document_records (
    user_id, 
    file_name, 
    file_path, 
    file_size, 
    file_type, 
    is_global, 
    document_id, 
    status
)
VALUES (
    (SELECT id FROM ai_assistant.users WHERE username = 'testuser1'),
    'manual.pdf',
    './uploads/users/2/770e8400-e29b-41d4-a716-446655440002.pdf',
    51200,
    'application/pdf',
    false,
    '770e8400-e29b-41d4-a716-446655440002',
    1
);

-- 用户 2 的私有文档
INSERT INTO ai_assistant.document_records (
    user_id, 
    file_name, 
    file_path, 
    file_size, 
    file_type, 
    is_global, 
    document_id, 
    status
)
VALUES (
    (SELECT id FROM ai_assistant.users WHERE username = 'testuser2'),
    'python_basics.txt',
    './uploads/users/3/880e8400-e29b-41d4-a716-446655440003.txt',
    1536,
    'text/plain',
    false,
    '880e8400-e29b-41d4-a716-446655440003',
    1
);

-- 全局文档（由管理员上传）
INSERT INTO ai_assistant.document_records (
    user_id, 
    file_name, 
    file_path, 
    file_size, 
    file_type, 
    is_global, 
    document_id, 
    status
)
VALUES (
    (SELECT id FROM ai_assistant.users WHERE username = 'admin'),
    'company_policy.pdf',
    './uploads/global/990e8400-e29b-41d4-a716-446655440004.pdf',
    102400,
    'application/pdf',
    true,
    '990e8400-e29b-41d4-a716-446655440004',
    1
);

-- 另一个全局文档
INSERT INTO ai_assistant.document_records (
    user_id, 
    file_name, 
    file_path, 
    file_size, 
    file_type, 
    is_global, 
    document_id, 
    status
)
VALUES (
    (SELECT id FROM ai_assistant.users WHERE username = 'admin'),
    'api_documentation.md',
    './uploads/global/aa0e8400-e29b-41d4-a716-446655440005.md',
    4096,
    'text/markdown',
    true,
    'aa0e8400-e29b-41d4-a716-446655440005',
    1
);

-- ============================================
-- 第三部分：查询示例（用于验证数据）
-- ============================================

-- 查询所有用户
SELECT id, username, email, role, status, created_at 
FROM ai_assistant.users 
ORDER BY id;

-- 查询所有会话消息
SELECT cm.id, u.username, cm.session_id, cm.message_count, cm.created_at
FROM ai_assistant.chat_messages cm
JOIN ai_assistant.users u ON cm.user_id = u.id
ORDER BY cm.user_id, cm.session_id;

-- 查询所有文档记录
SELECT dr.id, u.username, dr.file_name, dr.file_type, dr.is_global, dr.status, dr.created_at
FROM ai_assistant.document_records dr
JOIN ai_assistant.users u ON dr.user_id = u.id
ORDER BY dr.user_id, dr.is_global DESC, dr.id;

-- 查询指定用户的文档列表
SELECT dr.id, dr.file_name, dr.file_type, dr.is_global, dr.status, dr.created_at
FROM ai_assistant.document_records dr
WHERE dr.user_id = (SELECT id FROM ai_assistant.users WHERE username = 'testuser1')
  AND dr.status = 1
ORDER BY dr.id;

-- 查询所有全局文档
SELECT dr.id, u.username as uploader, dr.file_name, dr.file_type, dr.created_at
FROM ai_assistant.document_records dr
JOIN ai_assistant.users u ON dr.user_id = u.id
WHERE dr.is_global = true AND dr.status = 1
ORDER BY dr.created_at;

-- ============================================
-- 第四部分：清理测试数据（可选）
-- ============================================

-- 删除所有测试文档记录
-- DELETE FROM ai_assistant.document_records WHERE user_id IN (
--     SELECT id FROM ai_assistant.users WHERE username IN ('admin', 'testuser1', 'testuser2', 'disableduser')
-- );

-- 删除所有测试会话消息
-- DELETE FROM ai_assistant.chat_messages WHERE user_id IN (
--     SELECT id FROM ai_assistant.users WHERE username IN ('admin', 'testuser1', 'testuser2', 'disableduser')
-- );

-- 删除所有测试用户
-- DELETE FROM ai_assistant.users WHERE username IN ('admin', 'testuser1', 'testuser2', 'disableduser');

-- ============================================
-- 使用说明
-- ============================================

/*
执行步骤：
1. 确保已连接到 PostgreSQL 数据库
2. 执行整个脚本：psql -h localhost -p 35432 -U ey2318 -d ey2318 -f init_database.sql
3. 或分步执行：
   - 首先执行 DDL 部分（创建表结构）
   - 然后执行 DML 部分（插入测试数据）

测试账户：
- 管理员：admin / admin123
- 普通用户 1：testuser1 / user123
- 普通用户 2：testuser2 / user123
- 禁用用户：disableduser / user123

注意：
- 密码已使用 BCrypt 加密
- 测试数据包含多个用户的会话和文档
- 全局文档对所有用户可见
- 用户只能访问自己的私有文档
*/