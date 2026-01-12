# AI Assistant Backend

基于 Spring Boot 的 AI 助手后端服务，提供智能对话和数据处理功能。

## 部署指南

### PostgreSQL 数据库部署（带 pgvector 插件）

```bash
# 创建持久化存储卷，确保数据持久化
docker volume create pgvector_data

# 拉取 pgvector 镜像（PostgreSQL 14 with pgvector 插件）
docker pull pgvector/pgvector:pg14

# 运行 PostgreSQL 容器
docker run -d \
  --name pgvector \
  -e POSTGRES_USER=ey2318 \                    # 数据库用户名
  -e POSTGRES_PASSWORD=gaku2318 \               # 数据库密码
  -e POSTGRES_DB=ey2318 \                       # 数据库名称
  -p 35432:5432 \                               # 端口映射：宿主机35432 -> 容器5432
  -v pgvector_data:/var/lib/postgresql/data \   # 挂载数据卷，数据持久化
  --restart unless-stopped \                    # 自动重启策略
  pgvector/pgvector:pg14                        # 镜像名称
```

### Redis 部署

```bash
# 创建持久化存储卷，确保数据持久化
docker volume create redis-data

# 拉取 Redis 7 镜像
docker pull redis:7

# 运行 Redis 容器
docker run -d \
  --name my-redis \
  -p 36379:6379 \                               # 端口映射：宿主机36379 -> 容器6379
  -v redis-data:/data \                         # 挂载数据卷，数据持久化
  redis:7 \                                     # 镜像名称
  redis-server --appendonly yes                 # 启用 AOF 持久化
```

## 快速开始

1. 确保 PostgreSQL 和 Redis 服务已启动
2. 执行数据库初始化脚本：
   ```bash
   psql -h localhost -p 35432 -U ey2318 -d ey2318 -f src/main/resources/sql/user_tables.sql
   psql -h localhost -p 35432 -U ey2318 -d ey2318 -f src/main/resources/sql/chat_messages.sql
   ```
3. 配置 `application-local.yml` 中的数据库和 Redis 连接参数
4. 运行应用程序：`./mvnw spring-boot:run`

详细 API 文档请参考 [API.md](API.md)

## 配置文件说明

### 主配置文件：application.yml

主配置文件包含应用的基本配置，包括数据源、Redis、JWT、RAG、PgVector 和 AI 模型等配置。

```yaml
spring:
  application:
    name: aiAssistantBackend
  profiles:
    active: local                              # 激活的配置文件
  datasource:
    driver-class-name: org.postgresql.Driver
    url: <your_database_url>                   # 数据库连接 URL
    username: <your_username>                  # 数据库用户名
    password: <your_password>                  # 数据库密码
  data:
    redis:
      host: <localhost | your_redis_host>      # Redis 主机地址
      port: <6379 | your_redis_port>           # Redis 端口
      password:                                # Redis 密码（可选）
      database: 0                              # Redis 数据库索引

mybatis:
  mapper-locations: classpath:mapper/*.xml     # Mapper XML 文件位置
  type-aliases-package: asia.lynne.aiassistantbackend.entity  # 实体类包路径
  configuration:
    map-underscore-to-camel-case: true         # 开启驼峰命名转换
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl  # 打印 SQL 语句

jwt:
  secret: <your-secret-key>                    # JWT 密钥（必须至少 256 位）
  access-token-expiration: 3600000             # Access Token 有效期（1小时，毫秒）
  refresh-token-expiration: 604800000          # Refresh Token 有效期（7天，毫秒）

# LangChain4j 配置
langchain4j:
  community:
    dashscope:
      embedding-model:
        api-key: <API-KEY>                     # 通义千问 API Key
        model-name: text-embedding-v4          # 嵌入模型名称

# AI 模型配置
ai:
  models:
    # 模型配置列表，每个模型会自动创建 enableSearch=true 和 enableSearch=false 两个实例
    - name: qwen-max          # 模型名称（用于选择模型）
      api-key: <API-KEY>      # 通义千问 API Key（必填）
      modelName: qwen-max    # 模型名称（必填），如：qwen-max、qwen-plus、qwen-turbo
      temperature: 0.7        # 温度参数，控制输出的随机性（可选，默认 0.7）
      maxTokens: 4096         # 最大输出 token 数（可选，默认 4096）
      topP: null              # Top P 采样参数（可选）
      topK: null              # Top K 采样参数（可选）
      stops: []               # 停止词列表（可选），AI 遇到这些词时会停止生成
      enabled: true           # 是否启用该模型（可选，默认 true）
      description: "通义千问最强模型"  # 模型描述（可选）

    # 可以添加更多模型配置
    # - name: qwen-plus
    #   api-key: <API-KEY>
    #   modelName: qwen-plus
    #   temperature: 0.7
    #   maxTokens: 4096
    #   stops: ["\n", "###"]  # 示例：遇到换行符或 ### 时停止生成
    #   enabled: true
    #   description: "通义千问增强模型"

    # - name: qwen-turbo
    #   api-key: <API-KEY>
    #   modelName: qwen-turbo
    #   temperature: 0.7
    #   maxTokens: 4096
    #   enabled: true
    #   description: "通义千问快速模型"

# RAG 文档切割配置
rag:
  document:
    max-chunk-size: 1000                       # 文档切割最大字符数
    chunk-overlap: 200                         # 文档切割重叠字符数
    max-results: 5                             # 检索时最多返回的结果数
    min-score: 0.75                            # 检索最低相似度分数

# 会话记忆配置
chat:
  memory:
    max-messages: 10                           # 保留的最大消息数量

# PgVector 向量数据库配置
pgvector:
  host: ey2318-VMware-Virtual-Platform         # 数据库主机地址
  port: 35432                                  # 数据库端口
  database: ey2318                             # 数据库名称
  user: ey2318                                 # 数据库用户名
  password: gaku2318                           # 数据库密码
  table: my_embeddings                         # 向量表名称

# 文件存储配置
file:
  storage:
    root-path: ./uploads                       # 文件存储根目录
    user-dir: users                            # 用户私有文档存储目录
    global-dir: global                         # 全局文档存储目录
```

### 环境配置文件：application-local.yml

创建 `application-local.yml` 文件用于本地开发环境配置，覆盖主配置文件中的占位符：

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:35432/ey2318
    username: ey2318
    password: gaku2318
  data:
    redis:
      host: localhost
      port: 36379
      password:                                # 如果没有密码则留空

jwt:
  secret: your-secret-key-must-be-at-least-256-bits-long-for-hs256-algorithm-please-change-this-in-production

langchain4j:
  community:
    dashscope:
      embedding-model:
        api-key: your-dashscope-api-key

ai:
  models:
    - name: qwen-max
      api-key: your-dashscope-api-key
      modelName: qwen-max
      enabled: true
      description: "通义千问最强模型"
```

## AI 模型配置说明

### 模型配置参数

系统支持配置多个 AI 模型，每个模型可以独立配置以下参数：

| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| name | String | 是 | - | 模型名称（用于选择模型） |
| api-key | String | 是 | - | 通义千问 API Key |
| modelName | String | 是 | - | 模型名称（如：qwen-max、qwen-plus、qwen-turbo） |
| temperature | Double | 否 | 0.7 | 温度参数，控制输出的随机性（0-1，越高越随机） |
| maxTokens | Integer | 否 | 4096 | 最大输出 token 数 |
| topP | Double | 否 | null | Top P 采样参数（0-1，控制输出的多样性） |
| topK | Integer | 否 | null | Top K 采样参数（控制输出的多样性） |
| stops | List<String> | 否 | [] | 停止词列表，AI 遇到这些词时会停止生成 |
| enabled | Boolean | 否 | true | 是否启用该模型 |
| description | String | 否 | null | 模型描述 |

### 停止词（stops）配置说明

停止词是一个字符串列表，当 AI 生成的输出中包含这些词时，会立即停止生成。这在以下场景中非常有用：

1. **控制输出格式**：防止 AI 继续生成不需要的内容
2. **多轮对话**：在生成特定标记后停止
3. **代码生成**：在生成完特定代码块后停止

**示例 1：遇到换行符时停止**
```yaml
ai:
  models:
    - name: qwen-max
      api-key: your-api-key
      modelName: qwen-max
      stops: ["\n"]  # 遇到换行符时停止
```

**示例 2：遇到特定标记时停止**
```yaml
ai:
  models:
    - name: qwen-max
      api-key: your-api-key
      modelName: qwen-max
      stops: ["###", "---", "END"]  # 遇到这些标记时停止
```

**示例 3：多语言停止词**
```yaml
ai:
  models:
    - name: qwen-max
      api-key: your-api-key
      modelName: qwen-max
      stops: ["\n", "。", "！", "？", "###"]  # 支持中英文标点
```

**注意事项：**
- 停止词列表为空时，AI 会正常生成直到达到 maxTokens 限制
- 停止词匹配是精确匹配，区分大小写
- 建议根据具体使用场景选择合适的停止词

### 模型实例创建

每个模型配置会自动创建两个实例：
- **enableSearch=true**：启用网络搜索的实例
- **enableSearch=false**：不启用网络搜索的实例

在调用流式对话接口时，可以通过 `enableSearch` 参数选择使用哪个实例。

## 数据库表说明

### SQL 脚本位置

所有数据库初始化脚本位于 `src/main/resources/sql/` 目录下。

### 表结构

#### users 表 - 用户表

存储用户账户信息，包括用户名、密码、邮箱、角色等。

```sql
CREATE TABLE ai_assistant.users (
    id BIGSERIAL PRIMARY KEY,                  -- 用户 ID（自增主键）
    username VARCHAR(50) NOT NULL UNIQUE,      -- 用户名（唯一）
    password VARCHAR(255) NOT NULL,            -- 密码（BCrypt 加密）
    email VARCHAR(100) NOT NULL UNIQUE,        -- 邮箱（唯一）
    phone VARCHAR(20),                         -- 手机号码（可选）
    role VARCHAR(20) DEFAULT 'USER',           -- 用户角色（USER/ADMIN）
    status SMALLINT DEFAULT 1,                 -- 账户状态（1-正常，0-禁用）
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,  -- 创建时间
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP   -- 更新时间
);
```

**字段说明：**
- `id`: 用户唯一标识，自增主键
- `username`: 用户登录名，必须唯一
- `password`: 用户密码，使用 BCrypt 加密存储
- `email`: 用户邮箱，必须唯一，用于找回密码等
- `phone`: 用户手机号码，可选
- `role`: 用户角色，默认为 'USER'，'ADMIN' 角色可以访问 RAG 接口
- `status`: 账户状态，1 表示正常，0 表示禁用
- `created_at`: 账户创建时间
- `updated_at`: 账户最后更新时间

**索引：**
- `idx_users_username`: 用户名索引，加快登录查询
- `idx_users_email`: 邮箱索引，加快邮箱查询
- `idx_users_role`: 角色索引，加快权限查询

#### chat_messages 表 - 会话消息表

存储用户的会话消息记忆窗口，仅保留最近的消息用于上下文。

```sql
CREATE TABLE ai_assistant.chat_messages (
    id BIGSERIAL PRIMARY KEY,                  -- 消息 ID（自增主键）
    user_id BIGINT NOT NULL,                   -- 用户 ID，作为记忆隔离的标识
    session_id VARCHAR(500),                   -- 会话 ID（可选，支持同一用户的多会话场景，最大 500 字符）
    messages_json JSONB NOT NULL,              -- 消息 JSON 数据（仅保留最近的 10 条，用于记忆窗口）
    message_count INTEGER DEFAULT 0,           -- 当前保存的消息数量（记忆窗口大小，通常为 10）
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,  -- 创建时间
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,  -- 更新时间
    CONSTRAINT fk_chat_messages_user FOREIGN KEY (user_id) REFERENCES ai_assistant.users(id) ON DELETE CASCADE
);
```

**字段说明：**
- `id`: 消息唯一标识，自增主键
- `user_id`: 用户 ID，作为记忆隔离的标识
- `session_id`: 会话 ID，可选，支持同一用户的多会话场景（最大 500 字符）
- `messages_json`: 存储序列化后的聊天消息列表（仅保留最近的 10 条，用于记忆窗口）
- `message_count`: 当前保存的消息数量（记忆窗口大小，通常为 10）
- `created_at`: 记录创建时间
- `updated_at`: 记录更新时间

**索引：**
- `idx_chat_messages_user_id`: 用户 ID 索引
- `idx_chat_messages_session_id`: 会话 ID 索引
- `idx_chat_messages_user_session`: 用户和会话联合唯一索引
- `idx_chat_messages_user_single`: 单会话模式唯一索引

**MemoryId 格式：**
- 简单模式：直接使用 `user_id`（如：123）
- 扩展模式：使用 `user_id:session_id`（如：123:session-001）

**存储策略：**
- `chat_messages` 表：只保存最近的 `maxMessages` 条消息（记忆窗口，默认为 10）
- 消息会随着对话进行滚动，超出窗口的消息会被自动删除

#### document_records 表 - 文档记录表

存储用户上传的文档信息，文件保存在磁盘上，数据库只保存路径引用。

```sql
CREATE TABLE ai_assistant.document_records (
    id BIGSERIAL PRIMARY KEY,                  -- 文档记录 ID（自增主键）
    user_id BIGINT NOT NULL,                   -- 用户 ID
    file_name VARCHAR(255) NOT NULL,           -- 文件名（原始文件名，不含 UUID）
    file_path VARCHAR(500) NOT NULL,           -- 文件存储路径（磁盘上的完整路径，包含 UUID）
    file_size BIGINT,                           -- 文件大小（字节）
    file_type VARCHAR(50),                      -- 文件类型（MIME 类型）
    is_global BOOLEAN DEFAULT FALSE,            -- 是否为全局文档
    status SMALLINT DEFAULT 1,                  -- 状态：1-正常，0-已删除（软删除）
    document_id VARCHAR(36) UNIQUE,             -- 文档唯一标识（UUID），用于向量数据库过滤和删除
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,  -- 创建时间
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,  -- 更新时间
    CONSTRAINT fk_document_records_user FOREIGN KEY (user_id) REFERENCES ai_assistant.users(id) ON DELETE CASCADE
);
```

**字段说明：**
- `id`: 文档记录唯一标识，自增主键
- `user_id`: 用户 ID，标识文档所有者
- `file_name`: 原始文件名（不含 UUID，用于元数据和下载）
- `file_path`: 文件存储路径（磁盘上的完整路径，包含 UUID）
- `file_size`: 文件大小（字节）
- `file_type`: 文件类型（MIME 类型，如 application/pdf, text/plain）
- `is_global`: 是否为全局文档（true-全局文档，false-用户私有文档）
- `status`: 状态（1-正常，0-已删除）
- `document_id`: 文档唯一标识（UUID），用于：
  - 向量数据库过滤和删除
  - 磁盘文件命名
  - 确保数据一致性
- `created_at`: 记录创建时间
- `updated_at`: 记录更新时间

**索引：**
- `idx_document_records_user_id`: 用户 ID 索引
- `idx_document_records_is_global`: 全局文档标记索引
- `idx_document_records_status`: 状态索引
- `idx_document_records_user_status`: 用户和状态联合索引
- `idx_document_records_document_id`: document_id 唯一索引

**文件存储结构：**
```
./uploads/
├── users/
│   ├── 123/
│   │   ├── 550e8400-e29b-41d4-a716-446655440000.txt
│   │   └── 660e8400-e29b-41d4-a716-446655440000.pdf
│   └── 456/
│       └── 770e8400-e29b-41d4-a716-446655440000.md
└── global/
    ├── 880e8400-e29b-41d4-a716-446655440000.pdf
    └── 990e8400-e29b-41d4-a716-446655440000.txt
```

**存储策略：**
- 文件以原样保存在磁盘上
- 数据库只保存文件路径引用，不保存文件内容
- 文件名使用 `document_id`（UUID），避免冲突
- 向量数据库中的元数据保存原始文件名（不含 UUID）

**删除流程：**
1. 使用 `document_id` 过滤删除向量数据库中的嵌入数据
2. 根据 `file_path` 删除磁盘上的文件
3. 将 `status` 设置为 0（软删除数据库记录）

### 数据库初始化

#### 首次部署

执行主初始化脚本创建数据库和表：

```bash
# 创建用户表
psql -h localhost -p 35432 -U ey2318 -d ey2318 -f src/main/resources/sql/user_tables.sql

# 创建会话消息表
psql -h localhost -p 35432 -U ey2318 -d ey2318 -f src/main/resources/sql/chat_messages.sql

# 创建文档记录表
psql -h localhost -p 35432 -U ey2318 -d ey2318 -f src/main/resources/sql/document_records.sql
```

#### 创建管理员账户

在数据库中直接创建管理员账户：

```sql
INSERT INTO ai_assistant.users (username, password, email, role, status, created_at, updated_at)
VALUES ('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'admin@example.com', 'ADMIN', 1, NOW(), NOW());
```

**注意：** 密码 `admin123` 的 BCrypt 加密值为 `$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi`

#### 修改用户角色

将现有用户升级为管理员：

```sql
UPDATE ai_assistant.users SET role = 'ADMIN' WHERE username = 'your_username';
```

## 技术栈

- Java 21
- Spring Boot 3.5.9
- Spring Security
- MyBatis 3.0.5
- PostgreSQL 14 with pgvector
- Redis 7
- JWT (jjwt 0.12.3)
- Maven

## 未来计划
- 请求查阅RAG时会自动构建新的UserMessage 会被直接记录到历史记录数据库中 前端获取时要剔除
- 
- 深度思考
- 解析文件聊天
- 会话消息列表也分页显示
- 重命名RAG文档/历史会话标题
- 实现上下文整理 而非简单10条记忆
- 实现完整历史记录
- 维护一个简单ai用于制取标题
- 提示词/用户提示词
- 可以像其他ai应用一样发放token和baseUrl用于在其他ai应用使用本ai
- 扩展用户管理
- 添加MCP工具使用
- 添加识图模型以实现识图功能