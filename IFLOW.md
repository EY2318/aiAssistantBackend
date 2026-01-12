# AI Assistant Backend 项目文档

## 项目概述

这是一个基于 Spring Boot 3.5.9 的 AI 助手后端服务,提供智能对话、用户认证和 RAG(检索增强生成)功能。项目集成了 LangChain4j 框架用于 AI 能力,使用 PostgreSQL + pgvector 作为向量数据库,Redis 用于会话和 Token 管理。

**核心特性:**
- **智能对话**: 基于 LangChain4j 和通义千问模型,支持 SSE 流式响应
- **动态模型支持**: 支持配置多个 AI 模型,用户可选择不同模型进行对话
- **网络搜索**: 支持启用/禁用网络搜索功能
- **RAG 检索**: 支持文档检索增强生成,用户独立知识库和全局知识库
- **会话管理**: 支持多会话管理,包括会话创建、列表查询、历史记录查看
- **用户认证**: JWT 双 Token 机制,支持 Cookie 和 JSON 两种返回方式
- **文档管理**: 动态文档上传和摄取,支持单文件、批量上传和文本内容上传
- **文档存储优化**: 文件保存在磁盘,数据库只保存路径引用,提高性能
- **向量数据删除**: 删除文档时同步删除向量数据库中的嵌入数据
- **权限控制**: 基于角色的访问控制(RBAC),ADMIN 角色可访问文档管理接口
- **会话记忆**: 支持多用户会话记忆隔离,已实现持久化存储
- **流式控制**: 支持取消正在进行的流式对话
- **SecurityContext 传播**: 配置 `MODE_INHERITABLETHREADLOCAL`,确保 SSE 流式响应中安全上下文正确传播

## 技术栈

- **Java**: 21
- **Spring Boot**: 3.5.9
- **Spring Security**: 用于安全认证和授权,配置 `MODE_INHERITABLETHREADLOCAL` 支持异步上下文
- **MyBatis**: 3.0.5,持久层框架
- **数据库**: PostgreSQL 14 with pgvector 插件
- **缓存**: Redis 7
- **JWT**: jjwt 0.12.3,用于 Token 认证
- **AI 框架**: LangChain4j 1.9.1-beta17
  - langchain4j-community-dashscope-spring-boot-starter: 通义千问集成
  - langchain4j-pgvector: 向量数据库集成
  - langchain4j-spring-boot-starter: Spring Boot 集成
- **构建工具**: Maven
- **其他**: Lombok(代码简化)

## 项目结构

```
src/main/java/asia/lynne/aiassistantbackend/
├── AiAssistantBackendApplication.java      # 应用程序主入口
├── aiService/                              # AI 服务相关
│   ├── AiCodeHelperService.java            # AI 助手服务接口
│   ├── AiCodeHelperServiceFactory.java     # AI 服务工厂(包含会话记忆配置)
│   ├── EmbeddingStoreForPgVector.java      # PgVector 向量数据库配置
│   ├── PersistentChatMemoryStore.java      # 持久化会话记忆存储实现
│   ├── RagConfig.java                      # RAG 配置(内容检索器和文档摄取器)
│   └── factory/
│       └── DynamicModelFactory.java        # 动态模型工厂(支持多模型配置)
├── config/                                 # 配置类
│   ├── JwtAuthenticationFilter.java         # JWT 认证过滤器
│   ├── ModelConfigProperties.java          # 模型配置属性(从配置文件读取)
│   ├── RedisConfig.java                    # Redis 配置
│   ├── SecurityConfig.java                 # Spring Security 配置
│   ├── SecurityContextHolderConfig.java    # SecurityContext 传播配置
│   └── WebMvcConfig.java                   # Web MVC 配置
├── controller/                             # 控制器层
│   ├── AuthController.java                 # 认证控制器
│   ├── ChatController.java                 # 聊天对话控制器
│   └── DocumentController.java             # 文档管理控制器
├── dto/                                    # 数据传输对象
│   ├── ApiResponse.java                    # 统一响应格式
│   ├── ChatMessageRecord.java              # 聊天消息记录
│   ├── LoginRequest.java                   # 登录请求
│   ├── ModelInfo.java                      # 模型信息
│   ├── PageResponse.java                    # 分页响应
│   ├── RegisterRequest.java                # 注册请求
│   ├── SessionInfo.java                    # 会话信息
│   └── TokenResponse.java                  # Token 响应
├── entity/                                 # 实体类
│   ├── ChatMessageForStore.java            # 会话消息存储实体(记忆窗口)
│   ├── DocumentRecord.java                 # 文档记录实体
│   └── User.java                           # 用户实体
├── exception/                              # 异常处理
│   ├── BusinessException.java              # 业务异常
│   ├── ErrorCode.java                      # 错误码枚举
│   └── GlobalExceptionHandler.java         # 全局异常处理器
├── interceptor/                            # 拦截器
│   └── SessionIdValidationInterceptor.java # 会话 ID 验证拦截器
├── mapper/                                 # MyBatis Mapper
│   ├── ChatMessageMapper.java              # 会话消息 Mapper
│   ├── DocumentRecordMapper.java           # 文档记录 Mapper
│   └── UserMapper.java                     # 用户 Mapper
├── service/                                # 服务层
│   ├── AuthService.java                    # 认证服务
│   ├── DocumentIngestionService.java       # 文档摄取服务
│   ├── RefreshTokenService.java            # Refresh Token 服务
│   └── UserService.java                    # 用户服务
└── util/                                   # 工具类
    ├── CookieUtil.java                     # Cookie 工具
    ├── JwtUtil.java                        # JWT 工具
    └── SessionIdUtil.java                  # 会话 ID 工具

src/main/resources/
├── application.yml                         # 主配置文件
├── mapper/
│   ├── ChatMessageMapper.xml               # 会话消息 XML 映射
│   ├── DocumentRecordMapper.xml            # 文档记录 XML 映射
│   └── UserMapper.xml                      # 用户 XML 映射
└── sql/
    ├── chat_messages.sql                   # 会话消息表初始化脚本
    ├── document_records.sql                # 文档记录表初始化脚本
    └── user_tables.sql                     # 用户表初始化脚本
```

## 构建和运行

### 前置条件

1. **Java 21+**
2. **Maven 3.6+**
3. **PostgreSQL 14 with pgvector 插件**
4. **Redis 7**

### 数据库部署

#### PostgreSQL(带 pgvector 插件)

```bash
# 创建持久化存储卷
docker volume create pgvector_data

# 拉取镜像
docker pull pgvector/pgvector:pg14

# 运行容器
docker run -d \
  --name pgvector \
  -e POSTGRES_USER=ey2318 \
  -e POSTGRES_PASSWORD=gaku2318 \
  -e POSTGRES_DB=ey2318 \
  -p 35432:5432 \
  -v pgvector_data:/var/lib/postgresql/data \
  --restart unless-stopped \
  pgvector/pgvector:pg14
```

#### Redis

```bash
# 创建持久化存储卷
docker volume create redis-data

# 拉取镜像
docker pull redis:7

# 启动容器
docker run -d \
  --name my-redis \
  -p 36379:6379 \
  -v redis-data:/data \
  redis:7 \
  redis-server --appendonly yes
```

### 配置说明

#### 主配置文件: application.yml

主配置文件包含应用的基本配置,包括数据源、Redis、JWT、RAG、会话记忆、PgVector、文件存储和 AI 模型等配置。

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
      password:                                # Redis 密码(可选)
      database: 0                              # Redis 数据库索引

mybatis:
  mapper-locations: classpath:mapper/*.xml     # Mapper XML 文件位置
  type-aliases-package: asia.lynne.aiassistantbackend.entity  # 实体类包路径
  configuration:
    map-underscore-to-camel-case: true         # 开启驼峰命名转换
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl  # 打印 SQL 语句

jwt:
  secret: <your-secret-key>                    # JWT 密钥(必须至少 256 位)
  access-token-expiration: 3600000             # Access Token 有效期(1小时,毫秒)
  refresh-token-expiration: 604800000          # Refresh Token 有效期(7天,毫秒)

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
      stops: []               # 停止词列表（可选）
      enabled: true           # 是否启用该模型（可选，默认 true）
      description: "通义千问最强模型"  # 模型描述（可选）

    # 可以添加更多模型配置
    # - name: qwen-plus
    #   api-key: <API-KEY>
    #   modelName: qwen-plus
    #   temperature: 0.7
    #   maxTokens: 4096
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

#### 环境配置文件: application-local.yml

创建 `application-local.yml` 文件用于本地开发环境配置,覆盖主配置文件中的占位符:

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

### 初始化数据库

#### 首次部署

执行主初始化脚本创建数据库和表:

```bash
# 创建用户表
psql -h localhost -p 35432 -U ey2318 -d ey2318 -f src/main/resources/sql/user_tables.sql

# 创建会话消息表(记忆窗口)
psql -h localhost -p 35432 -U ey2318 -d ey2318 -f src/main/resources/sql/chat_messages.sql

# 创建文档记录表
psql -h localhost -p 35432 -U ey2318 -d ey2318 -f src/main/resources/sql/document_records.sql
```

#### 创建管理员账户

在数据库中直接创建管理员账户:

```sql
INSERT INTO ai_assistant.users (username, password, email, role, status, created_at, updated_at)
VALUES ('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'admin@example.com', 'ADMIN', 1, NOW(), NOW());
```

**注意:** 密码 `admin123` 的 BCrypt 加密值为 `$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi`

#### 修改用户角色

将现有用户升级为管理员:

```sql
UPDATE ai_assistant.users SET role = 'ADMIN' WHERE username = 'your_username';
```

### 构建项目

```bash
# 使用 Maven Wrapper(推荐)
./mvnw clean install

# 或使用系统 Maven
mvn clean install
```

### 运行应用

```bash
# 使用 Maven Wrapper
./mvnw spring-boot:run

# 或使用系统 Maven
mvn spring-boot:run

# 指定配置文件
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

### 运行测试

```bash
# 运行所有测试
./mvnw test

# 运行特定测试类
./mvnw test -Dtest=AiAssistantBackendApplicationTests
```

## 开发规范

### 代码风格

- 使用 Lombok 简化代码(`@Data`, `@RequiredArgsConstructor`, `@Builder` 等)
- 遵循 Java 21 最佳实践
- 使用 Spring Boot 注解驱动开发

### 分层架构

项目采用经典的分层架构:

1. **Controller 层**: 处理 HTTP 请求,参数验证
2. **Service 层**: 业务逻辑处理
3. **Mapper 层**: 数据库访问(MyBatis)
4. **Entity 层**: 数据库实体映射
5. **DTO 层**: 数据传输对象

### 异常处理

- 使用 `BusinessException` 抛出业务异常
- 使用 `ErrorCode` 定义错误码
- `GlobalExceptionHandler` 统一处理异常,返回 `ApiResponse` 格式

### 认证机制

- **双 Token 机制**:
  - Access Token: 有效期 1 小时,用于 API 认证
  - Refresh Token: 有效期 7 天,存储在 Redis 中,用于刷新 Access Token
- **Token 获取方式**:
  - 方式 1: Cookie(推荐,自动管理,更安全)
  - 方式 2: JSON 响应(手动管理,更灵活)
- **密码加密**: 使用 BCrypt 加密存储
- **用户 ID 获取**: 从 `SecurityContext` 中获取 `Long` 类型的用户 ID

### 权限控制

- **基于角色的访问控制(RBAC)**:
  - `USER` 角色: 普通用户,可使用认证和 AI 对话功能,可上传和管理自己的文档
  - `ADMIN` 角色: 管理员,可访问文档管理接口,可上传全局文档
- **权限注解**: 使用 `@PreAuthorize("hasRole('ADMIN')")` 进行方法级权限控制
- **权限检查**: 在 `SecurityConfig` 中配置全局权限规则
- **SSE 接口**: 流式接口在全局配置中放行,由 Controller 中的 `@PreAuthorize` 控制

### SecurityContext 传播

- **配置**: 使用 `MODE_INHERITABLETHREADLOCAL` 策略
- **目的**: 确保 `SecurityContext` 在异步线程中正确传播
- **应用场景**: SSE 流式响应、异步回调
- **实现类**: `SecurityContextHolderConfig`

### RAG 配置

- **文档加载**: 通过 `DocumentController` 接口动态上传,不再在启动时自动加载
- **文档切割**: 按段落切割,最大 1000 字符,重叠 200 字符
- **向量存储**: PostgreSQL + pgvector
- **检索配置**: 最多返回 5 个结果,最低相似度 0.75
- **摄取器**: 配置为 Bean,可在 `DocumentIngestionService` 中复用
- **用户隔离**: 通过元数据过滤实现用户独立知识库和全局知识库
- **文档存储**: 文件保存在磁盘,数据库只保存路径引用

### 动态模型配置

系统支持配置多个 AI 模型,通过 `ai.models` 配置节定义:

- **配置方式**: 在 `application.yml` 中配置多个模型
- **实例创建**: 每个模型配置会自动创建 `enableSearch=true` 和 `enableSearch=false` 两个实例
- **模型工厂**: `DynamicModelFactory` 负责创建和管理所有模型实例
- **模型选择**: 用户可以在对话时选择不同的模型和是否启用搜索
- **配置验证**: 系统会自动验证配置的有效性,过滤无效配置

**配置参数说明:**
- `name`: 模型名称(用于选择模型)
- `apiKey`: 通义千问 API Key(必填)
- `modelName`: 模型名称(必填),如: qwen-max、qwen-plus、qwen-turbo
- `temperature`: 温度参数,控制输出的随机性(可选,默认 0.7)
- `maxTokens`: 最大输出 token 数(可选,默认 4096)
- `topP`: Top P 采样参数(可选)
- `topK`: Top K 采样参数(可选)
- `stops`: 停止词列表(可选)
- `enabled`: 是否启用该模型(可选,默认 true)
- `description`: 模型描述(可选)

### 会话管理

系统提供完整的会话管理功能:

- **会话创建**: 通过 `POST /api/chat/session-id` 生成新的会话 ID
- **会话列表**: 通过 `GET /api/chat/sessions` 获取用户的所有历史会话
- **会话历史**: 通过 `GET /api/chat/sessions/{sessionId}` 获取指定会话的聊天记录
- **会话删除**: 通过 `DELETE /api/chat/memory/{sessionId}` 删除指定会话的记忆
- **会话隔离**: 通过 `memoryId` 实现多用户多会话隔离

**MemoryId 格式:**
- 基础模式: 直接使用 `user_id` (如: 123)
- 扩展模式: 使用 `user_id:session_id` (如: 123:session-001)

### 文档摄取器配置

文档摄取器包含以下转换器:

1. **documentTransformer**:
   - 为每个文档生成唯一的 document_id (UUID)
   - 将 document_id 添加到文档元数据中

2. **textSegmentTransformer**:
   - 将 document_id 传递给所有文本段
   - 在文本段前添加文件名,提高检索质量

3. **documentSplitter**:
   - 按段落切割文档
   - 最大字符数: 1000
   - 重叠字符数: 200

### 向量数据库删除

删除文档时,系统会自动删除向量数据库中对应的嵌入数据:

- **删除方式**: 使用 document_id 作为过滤器
- **删除范围**: 删除所有匹配的嵌入数据(一个文档可能被切割成多个文本段)
- **数据一致性**: 确保向量数据库、磁盘文件、数据库记录同步删除

### 会话记忆

- **记忆配置**: 使用 `MessageWindowChatMemory`,保留最近 10 条消息
- **记忆隔离**: 通过 `memoryId` 实现多用户会话隔离
  - 基础模式: 直接使用 user_id (如: 123)
  - 扩展模式: 使用 user_id:session_id (如: 123:session-001)
- **持久化存储**: 已实现完整的持久化功能
  - `chat_messages` 表: 存储记忆窗口(最近的 N 条消息)
- **序列化工具**: 使用 `ChatMessageSerializer` 和 `ChatMessageDeserializer` 进行 JSON 序列化
- **实现类**: `PersistentChatMemoryStore` 实现了 `ChatMemoryStore` 接口

### API 规范

- 统一响应格式: `ApiResponse<T>`
- RESTful 风格 API
- 使用 `@Valid` 进行参数校验
- 支持 CORS 跨域请求
- 支持 SSE (Server-Sent Events) 流式响应

## 核心功能

### 1. 用户认证

- 用户注册: `POST /api/auth/register`
- 用户登录: `POST /api/auth/login`
- Token 刷新: `POST /api/auth/refresh`
- 用户登出: `POST /api/auth/logout`

### 2. AI 对话

- **流式对话**: 基于 LangChain4j 和通义千问,使用 SSE 实现实时流式响应
  - 单会话模式: `POST /api/chat/stream` (使用 user_id 作为会话标识)
  - 多会话模式: `POST /api/chat/stream/{sessionId}` (支持同一用户多个独立会话)
  - 模型选择: 通过 `model` 参数选择不同的 AI 模型
  - 搜索控制: 通过 `enableSearch` 参数启用/禁用网络搜索
- **RAG 检索**: 支持文档检索增强生成
  - 用户独立知识库: 每个用户只能检索自己的私有文档
  - 全局知识库: 所有用户共享的全局文档
  - 检索时自动合并用户文档和全局文档
- **会话记忆**: 自动保存和加载用户对话历史,支持多用户会话隔离
- **持久化存储**: 会话消息自动保存到 PostgreSQL 数据库
- **记忆管理**: 支持清空会话和删除指定会话记忆
- **流式控制**: 支持取消正在进行的流式对话

### 3. 会话管理

- **生成会话 ID**: `POST /api/chat/session-id`
- **获取会话列表**: `GET /api/chat/sessions`
- **获取会话历史**: `GET /api/chat/sessions/{sessionId}`
- **取消流式输出**: `POST /api/chat/cancel/{streamId}`

### 4. 模型管理

- **获取可用模型**: `GET /api/chat/models`
- 返回所有已配置的模型信息,包括:
  - 模型名称
  - 模型显示名称
  - 模型描述
  - 温度参数
  - 最大 token 数
  - 是否支持网络搜索

### 5. 文档管理

#### 用户私有文档(所有认证用户)

- 上传单个文本文件: `POST /api/documents/upload`
- 批量上传文本文件: `POST /api/documents/upload/batch`
- 上传文本内容: `POST /api/documents/upload/text`
- 获取文档列表: `GET /api/documents/list`
- 获取文档原文: `GET /api/documents/{id}`
- 下载文档: `GET /api/documents/{id}/download`
- 删除文档: `DELETE /api/documents/{id}`

#### 全局文档(仅 ADMIN)

- 上传全局文档: `POST /api/documents/upload/global`
- 获取全局文档列表: `GET /api/documents/list/global`

#### 文档处理

- 文档自动切割和向量化
- 文件保存在磁盘,数据库只保存路径引用
- 支持检索增强生成(RAG)
- 用户文档和全局文档自动隔离
- 删除文档时同步删除向量数据库中的嵌入数据

### 6. 安全特性

- JWT Token 认证
- BCrypt 密码加密
- Spring Security 权限控制
- CORS 跨域支持
- Cookie 安全配置(HttpOnly, Secure, SameSite)
- 基于角色的访问控制(RBAC)
- 用户文档权限隔离
- SecurityContext 传播支持异步操作

## 数据库表说明

### users 表 - 用户表

存储用户账户信息,包括用户名、密码、邮箱、角色等。

```sql
CREATE TABLE ai_assistant.users (
    id BIGSERIAL PRIMARY KEY,                  -- 用户 ID(自增主键)
    username VARCHAR(50) NOT NULL UNIQUE,      -- 用户名(唯一)
    password VARCHAR(255) NOT NULL,            -- 密码(BCrypt 加密)
    email VARCHAR(100) NOT NULL UNIQUE,        -- 邮箱(唯一)
    phone VARCHAR(20),                         -- 手机号码(可选)
    role VARCHAR(20) DEFAULT 'USER',           -- 用户角色(USER/ADMIN)
    status SMALLINT DEFAULT 1,                 -- 账户状态(1-正常,0-禁用)
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,  -- 创建时间
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP   -- 更新时间
);
```

**字段说明:**
- `id`: 用户唯一标识,自增主键
- `username`: 用户登录名,必须唯一
- `password`: 用户密码,使用 BCrypt 加密存储
- `email`: 用户邮箱,必须唯一,用于找回密码等
- `phone`: 用户手机号码,可选
- `role`: 用户角色,默认为 'USER','ADMIN' 角色可以访问文档管理接口
- `status`: 账户状态,1 表示正常,0 表示禁用
- `created_at`: 账户创建时间
- `updated_at`: 账户最后更新时间

**索引:**
- `idx_users_username`: 用户名索引,加快登录查询
- `idx_users_email`: 邮箱索引,加快邮箱查询
- `idx_users_role`: 角色索引,加快权限查询

### chat_messages 表 - 会话消息表(记忆窗口)

存储用户的会话消息记忆窗口,仅保留最近的 N 条消息用于 AI 上下文。

```sql
CREATE TABLE IF NOT EXISTS ai_assistant.chat_messages (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,                    -- 用户 ID,作为记忆隔离的标识
    session_id VARCHAR(100),                    -- 会话 ID(可选,用于同一用户的多会话支持)
    messages_json JSONB NOT NULL,               -- 消息 JSON 数据(保存最近的 10 条消息,用于记忆窗口)
    message_count INTEGER DEFAULT 0,            -- 当前保存的消息数量(记忆窗口大小)
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_chat_messages_user FOREIGN KEY (user_id) REFERENCES ai_assistant.users(id) ON DELETE CASCADE
);
```

**字段说明:**
- `id`: 主键 ID
- `user_id`: 用户 ID,作为 memoryId 使用
- `session_id`: 会话 ID,支持同一用户的多会话场景
- `messages_json`: 存储序列化后的聊天消息列表(仅保留最近的 10 条,用于记忆窗口)
- `message_count`: 当前保存的消息数量(记忆窗口大小,通常为 10)
- `created_at`: 创建时间
- `updated_at`: 更新时间

**索引:**
- `idx_chat_messages_user_id`: 用户 ID 索引
- `idx_chat_messages_session_id`: 会话 ID 索引
- `idx_chat_messages_user_session`: 用户和会话唯一索引(session_id 不为 NULL 时)
- `idx_chat_messages_user_single`: 用户唯一索引(session_id 为 NULL 时)

### document_records 表 - 文档记录表

存储用户上传的文档信息,文件保存在磁盘上,数据库只保存路径引用。

```sql
CREATE TABLE IF NOT EXISTS ai_assistant.document_records (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,                    -- 用户 ID
    file_name VARCHAR(255) NOT NULL,           -- 文件名(原始文件名,不含 UUID)
    file_path VARCHAR(500) NOT NULL,           -- 文件存储路径(磁盘上的完整路径,包含 UUID)
    file_size BIGINT,                           -- 文件大小(字节)
    file_type VARCHAR(50),                      -- 文件类型(application/pdf, text/plain, text/markdown 等)
    is_global BOOLEAN DEFAULT FALSE,            -- 是否为全局文档
    document_id VARCHAR(36) UNIQUE,             -- 文档唯一标识(UUID),用于向量数据库过滤和删除
    status SMALLINT DEFAULT 1,                  -- 状态:1-正常,0-已删除(软删除)
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_document_records_user FOREIGN KEY (user_id) 
        REFERENCES ai_assistant.users(id) ON DELETE CASCADE
);
```

**字段说明:**
- `id`: 文档记录 ID,自增主键
- `user_id`: 用户 ID,标识文档所有者
- `file_name`: 原始文件名(不含 UUID,用于元数据和下载)
- `file_path`: 文件存储路径(磁盘上的完整路径,包含 UUID)
- `file_size`: 文件大小(字节)
- `file_type`: 文件类型(MIME 类型)
- `is_global`: 是否为全局文档(true-全局文档,false-用户私有文档)
- `status`: 状态(1-正常,0-已删除)
- `document_id`: 文档唯一标识(UUID),用于:
  - 向量数据库过滤和删除
  - 磁盘文件命名
  - 确保数据一致性
- `created_at`: 记录创建时间
- `updated_at`: 记录更新时间

**索引:**
- `idx_document_records_user_id`: 用户 ID 索引
- `idx_document_records_is_global`: 全局文档标记索引
- `idx_document_records_status`: 状态索引
- `idx_document_records_user_status`: 用户和状态联合索引
- `idx_document_records_document_id`: document_id 唯一索引

**文件存储结构:**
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

**存储策略:**
- 文件以原样保存在磁盘上
- 数据库只保存文件路径引用,不保存文件内容
- 文件名使用 `document_id`(UUID),避免冲突
- 向量数据库中的元数据保存原始文件名(不含 UUID)

**删除流程:**
1. 使用 `document_id` 过滤删除向量数据库中的嵌入数据
2. 根据 `file_path` 删除磁盘上的文件
3. 将 `status` 设置为 0(软删除数据库记录)

## 常见问题

### 1. 如何添加新的 AI 模型?

在 `application.yml` 的 `ai.models` 配置节中添加新的模型配置:

```yaml
ai:
  models:
    - name: qwen-plus
      api-key: your-dashscope-api-key
      modelName: qwen-plus
      temperature: 0.7
      maxTokens: 4096
      enabled: true
      description: "通义千问增强模型"
```

系统会自动创建该模型的实例,包括 `enableSearch=true` 和 `enableSearch=false` 两个版本。

### 2. 如何修改 RAG 配置?

编辑 `RagConfig.java` 文件或 `application.yml` 中的 `rag.document` 配置,调整以下参数:
- 文档切割大小和重叠
- 检索结果数量
- 相似度阈值

### 3. 如何添加新的 API 端点?

1. 在 `dto` 包中创建请求/响应对象
2. 在 `controller` 包中创建控制器类
3. 在 `service` 包中实现业务逻辑
4. 在 `mapper` 包中定义数据库操作(如需要)

### 4. 如何处理自定义异常?

1. 在 `ErrorCode` 枚举中添加错误码
2. 在业务代码中抛出 `BusinessException`
3. `GlobalExceptionHandler` 会自动处理并返回统一格式

### 5. 如何获取 ADMIN 权限?

1. **方式 1: 在数据库中直接创建管理员账户**
   ```sql
   INSERT INTO ai_assistant.users (username, password, email, role, status, created_at, updated_at)
   VALUES ('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'admin@example.com', 'ADMIN', 1, NOW(), NOW());
   ```

2. **方式 2: 修改现有用户的角色**
   ```sql
   UPDATE ai_assistant.users SET role = 'ADMIN' WHERE username = 'your_username';
   ```

### 6. 如何使用流式对话功能?

系统提供两种流式对话模式:

**单会话模式** (每个用户只有一个会话):
```bash
curl -N -X POST http://localhost:8080/api/chat/stream \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"message": "你好"}'
```

**多会话模式** (支持同一用户多个独立会话):
```bash
curl -N -X POST http://localhost:8080/api/chat/stream/session-001 \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"message": "介绍一下 Spring Boot"}'
```

**选择模型和启用搜索**:
```bash
curl -N -X POST "http://localhost:8080/api/chat/stream?model=qwen-plus&enableSearch=true" \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"message": "介绍一下 Spring Boot"}'
```

响应使用 SSE (Server-Sent Events) 格式,包含三种事件类型:
- `message`: 流式内容
- `done`: 完成信号
- `error`: 错误信息

### 7. 如何管理会话记忆?

系统提供以下接口管理会话记忆:

**清空当前用户的所有会话消息**:
```bash
curl -X DELETE http://localhost:8080/api/chat/clear \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**删除指定会话的记忆**:
```bash
curl -X DELETE http://localhost:8080/api/chat/memory/session-001 \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**删除默认会话的记忆**:
```bash
curl -X DELETE http://localhost:8080/api/chat/memory \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

### 8. 如何创建和管理会话?

**生成新的会话 ID**:
```bash
curl -X POST http://localhost:8080/api/chat/session-id \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**获取会话列表**:
```bash
curl -X GET http://localhost:8080/api/chat/sessions \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**获取指定会话的历史记录**:
```bash
curl -X GET http://localhost:8080/api/chat/sessions/session-001 \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

### 9. 如何获取可用的模型列表?

```bash
curl -X GET http://localhost:8080/api/chat/models \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

### 10. 如何调整会话记忆窗口大小?

在 `application.yml` 中修改 `chat.memory.max-messages` 配置:

```yaml
chat:
  memory:
    max-messages: 10  # 保留的最大消息数量
```

**注意事项:**
- 消息数量包括用户消息和 AI 回复
- 较大的值会保留更多上下文,但会增加 token 消耗
- 较小的值会节省 token,但可能丢失早期对话上下文
- 建议根据实际需求调整,通常 10-20 条消息较为合适

### 11. 如何上传和管理文档?

**上传用户私有文档**:
```bash
curl -X POST http://localhost:8080/api/documents/upload \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -F "file=@my_notes.txt"
```

**上传全局文档(仅管理员)**:
```bash
curl -X POST http://localhost:8080/api/documents/upload/global \
  -H "Authorization: Bearer ADMIN_TOKEN" \
  -F "file=@company_policy.txt"
```

**查看文档列表**:
```bash
curl -X GET http://localhost:8080/api/documents/list \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**下载文档**:
```bash
curl -X GET http://localhost:8080/api/documents/1/download \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -O -J
```

**删除文档**:
```bash
curl -X DELETE http://localhost:8080/api/documents/1 \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

### 12. 用户文档和全局文档有什么区别?

| 特性 | 用户私有文档 | 全局文档 |
|------|-------------|---------|
| 上传权限 | 所有认证用户 | 仅 ADMIN |
| 可见范围 | 仅上传者 | 所有用户 |
| 检索范围 | 仅上传者检索 | 所有用户检索 |
| 删除权限 | 仅上传者 | 不可删除 |

### 13. 删除文档时如何确保向量数据库同步删除?

系统使用 `document_id` 作为唯一标识来确保向量数据库的同步删除:

1. **摄取时**: 为每个文档生成唯一的 `document_id`(UUID),并将其添加到文档元数据中
2. **删除时**: 使用 `document_id` 作为过滤器删除向量数据库中的所有匹配嵌入数据
3. **数据一致性**: 确保向量数据库、磁盘文件、数据库记录同步删除

**技术实现:**
```java
Filter filter = new IsEqualTo("document_id", document.getDocumentId());
embeddingStore.removeAll(filter);
```

### 14. 如何取消正在进行的流式对话?

系统支持取消正在进行的流式对话:

```bash
curl -X POST http://localhost:8080/api/chat/cancel/{streamId} \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**注意事项:**
- `streamId` 由系统在流式对话开始时生成
- 用户只能取消属于自己会话的流式输出
- 取消后,流式输出会立即停止

### 15. 为什么 SSE 流式响应完成后会报错?

这是因为在 SSE 流式响应完成后,异步上下文中的 `SecurityContext` 丢失,导致 `AuthorizationFilter` 拒绝访问。

**解决方案:**
- 配置 `SecurityContextHolderConfig` 使用 `MODE_INHERITABLETHREADLOCAL`
- 在 `SecurityConfig` 中将 SSE 流式接口放行,由 Controller 中的 `@PreAuthorize` 控制

**相关配置:**
```java
@Component
public class SecurityContextHolderConfig {
    @PostConstruct
    public void configureSecurityContextHolder() {
        SecurityContextHolder.setStrategyName(SecurityContextHolder.MODE_INHERITABLETHREADLOCAL);
    }
}
```

## 相关文档

- [API 文档](API.md) - 详细的 API 接口说明
- [README.md](README.md) - 项目简介和快速开始

## 注意事项

1. **生产环境安全**:
   - 务必修改默认的 JWT 密钥
   - 使用 HTTPS 协议
   - 配置防火墙规则
   - 定期更新依赖版本
   - 不要在代码中硬编码敏感信息

2. **数据库性能**:
   - 为常用查询字段添加索引
   - 定期清理过期的 Refresh Token
   - 监控数据库连接池状态
   - 考虑为向量表添加适当的索引
   - 会话消息表使用 JSONB 类型,确保查询性能
   - 文档记录表使用软删除,定期清理已删除数据

3. **Redis 使用**:
   - Refresh Token 存储在 Redis 中
   - 支持主动失效(登出时)
   - 配置合理的过期时间
   - 监控 Redis 内存使用情况

4. **LangChain4j 使用**:
   - 文档通过 `DocumentController` 接口动态上传
   - 文档摄取器配置为 Bean,可在多个服务中复用
   - 支持 RAG 模式和普通对话模式
   - 会话记忆支持多用户隔离,已实现完整的持久化功能
   - 使用 SSE 实现流式响应,提升用户体验
   - 用户独立知识库通过元数据过滤实现
   - 全局知识库对所有用户可见
   - 删除文档时自动删除向量数据库中的嵌入数据
   - 支持多模型配置和选择
   - 支持启用/禁用网络搜索

5. **权限管理**:
   - 文档管理接口需要 ADMIN 角色
   - 使用 `@PreAuthorize` 注解进行方法级权限控制
   - 在 `SecurityConfig` 中配置全局权限规则
   - 定期审计用户角色和权限
   - 用户文档权限隔离,防止越权访问

6. **错误处理**:
   - 所有异常统一返回 `ApiResponse` 格式
   - 使用 `ErrorCode` 枚举定义错误码
   - 记录详细的错误日志
   - 前端根据错误码进行相应处理

7. **会话记忆管理**:
   - `chat_messages` 表存储记忆窗口(最近的 N 条消息)
   - 支持单会话和多会话两种模式
   - 会话消息自动持久化到数据库
   - 提供清空和删除会话记忆的接口
   - 超出记忆窗口的消息会被自动删除

8. **文档管理**:
   - 文件保存在磁盘,数据库只保存路径引用
   - 支持用户私有文档和全局文档两种类型
   - 文档删除使用软删除,数据可恢复
   - 文档摄取失败不会保存记录,确保数据一致性
   - 用户只能查看和删除自己的文档
   - 全局文档对所有用户可见,但不可删除
   - 删除文档时同步删除向量数据库中的嵌入数据

9. **文件存储**:
   - 文件存储根目录: `./uploads`
   - 用户私有文档: `./uploads/users/{userId}/`
   - 全局文档: `./uploads/global/`
   - 文件名使用 `document_id`(UUID),避免冲突
   - 向量数据库中的元数据保存原始文件名(不含 UUID)

10. **编码规范**:
    - 避免使用 Windows 记事本编辑 Java 文件
    - 使用 UTF-8 without BOM 编码保存文件
    - 配置 IDE 默认使用 UTF-8 without BOM
    - 如遇到 "非法字符: '\ufeff'" 错误,使用 IDE 重新保存文件为 UTF-8 without BOM

11. **模型配置**:
    - 模型配置通过 `ai.models` 配置节管理
    - 每个模型会自动创建 `enableSearch=true` 和 `enableSearch=false` 两个实例
    - 系统会自动验证配置的有效性,过滤无效配置
    - 支持动态添加和启用/禁用模型
    - 模型选择通过请求参数实现,无需修改代码

12. **会话管理**:
    - 支持同一用户创建多个独立会话
    - 每个会话有独立的记忆窗口
    - 会话列表显示会话标题、消息数量、更新时间等信息
    - 会话标题从第一条用户消息中提取
    - 支持删除单个会话或清空所有会话

13. **SecurityContext 传播**:
    - 使用 `MODE_INHERITABLETHREADLOCAL` 策略
    - 确保 SSE 流式响应中安全上下文正确传播
    - 避免异步回调中的权限检查失败
    - SSE 接口在全局配置中放行,由 Controller 控制

14. **异步操作**:
    - SSE 流式响应使用异步处理
    - `SessionIdValidationInterceptor` 已处理异步请求和已提交响应
    - 确保异步上下文中的安全检查正常工作