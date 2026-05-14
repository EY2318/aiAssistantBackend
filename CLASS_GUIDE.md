# AI Assistant Backend - 类介绍与作用文档

> 本文档介绍了 `aiAssistantBackend` 项目中所有类的职责与作用。

---

## 📦 项目概览

本项目是一个基于 Spring Boot 的 AI 助手后端服务，集成了 LangChain4j 框架，支持多模型对话、流式响应（SSE）、会话记忆持久化、RAG（检索增强生成）文档知识库、用户认证授权等功能。

---

## 🏠 启动类

### `AiAssistantBackendApplication`

- **包路径**：`asia.lynne.aiassistantbackend`
- **作用**：Spring Boot 应用程序入口类，使用 `@SpringBootApplication` 和 `@ConfigurationPropertiesScan` 注解，负责启动整个应用并启用配置属性扫描。

---

## 🤖 aiService — AI 服务层

### `AiCodeHelperService`

- **包路径**：`asia.lynne.aiassistantbackend.aiService`
- **类型**：接口
- **作用**：AI 助手服务接口，继承 `ChatMemoryAccess`，支持访问和清除历史对话。定义了流式对话方法 `chat()`，接收 `memoryId`（记忆 ID）和用户消息，返回 `TokenStream` 流式响应对象。

### `AiCodeHelperServiceFactory`

- **包路径**：`asia.lynne.aiassistantbackend.aiService`
- **类型**：配置类（`@Configuration`）
- **作用**：AI 助手服务工厂，负责创建和管理所有 AI 服务实例。在应用启动时（`@PostConstruct`）为每个模型创建 `AiCodeHelperService` 实例，配置流式模型、会话记忆提供者和内容检索器。支持按模型名称和搜索状态获取对应的 AI 服务。
- **内部类**：`ChatMemoryProperties` — 会话记忆配置属性，从 `application.yml` 读取 `maxMessages`（保留的最大消息数量）。

### `EmbeddingStoreForPgVector`

- **包路径**：`asia.lynne.aiassistantbackend.aiService`
- **类型**：配置类（`@Configuration`）
- **作用**：PgVector 向量数据库配置类，创建 `PgVectorEmbeddingStore` Bean，用于存储和检索向量嵌入数据。连接 PostgreSQL + PgVector 扩展，配置主机、端口、数据库名、表名等参数。
- **内部类**：`PgVectorProperties` — PgVector 连接配置属性，包含 host、port、database、user、password、table 等字段。

### `PersistentChatMemoryStore`

- **包路径**：`asia.lynne.aiassistantbackend.aiService`
- **类型**：组件（`@Component`）
- **作用**：持久化会话记忆存储，实现 LangChain4j 的 `ChatMemoryStore` 接口，将用户会话消息持久化到 PostgreSQL 数据库。支持两种 MemoryId 格式：简单格式（`user_id`）和扩展格式（`user_id:session_id`）。提供消息的获取、更新、删除操作，以及清空用户所有消息的功能。

### `RagConfig`

- **包路径**：`asia.lynne.aiassistantbackend.aiService`
- **类型**：配置类（`@Configuration`）
- **作用**：RAG（检索增强生成）配置类，配置文档摄取器（`EmbeddingStoreIngestor`）和内容检索器（`ContentRetriever`）。文档摄取器负责将文档按段落切割、转换为向量并存储到 PgVector；内容检索器实现了用户感知的动态过滤，检索当前用户的私有文档和全局文档。
- **内部类**：`RagDocumentProperties` — RAG 文档配置属性，包含 `maxChunkSize`（切割最大字符数）、`chunkOverlap`（重叠字符数）、`maxResults`（检索最多返回数）、`minScore`（最低相似度分数）。

### `DynamicModelFactory`

- **包路径**：`asia.lynne.aiassistantbackend.aiService.factory`
- **类型**：组件（`@Component`）
- **作用**：动态模型工厂，根据 `ModelConfigProperties` 配置自动创建多个通义千问（Qwen）模型实例。每个模型配置会创建 `enableSearch=true` 和 `enableSearch=false` 两个实例，分别存储流式模型（`StreamingChatModel`）和非流式模型（`ChatModel`）。

---

## ⚙️ config — 配置层

### `JwtAuthenticationFilter`

- **包路径**：`asia.lynne.aiassistantbackend.config`
- **类型**：过滤器组件（`@Component`）
- **作用**：JWT 认证过滤器，继承 `OncePerRequestFilter`，从请求头（`Authorization: Bearer <token>`）或 Cookie（`access_token`）中提取 JWT Token，验证后创建认证对象并设置到 `SecurityContext`，实现无状态认证。

### `ModelConfigProperties`

- **包路径**：`asia.lynne.aiassistantbackend.config`
- **类型**：配置属性组件（`@Component`）
- **作用**：模型配置属性类，从 `application.yml` 的 `ai` 前缀读取多模型配置列表。加载后自动过滤无效配置（缺少 API Key、modelName 或已禁用的模型）。
- **内部类**：`Model` — 单个模型配置，包含 name、apiKey、modelName、temperature、maxTokens、stops、topP、topK、enabled、description 等字段。

### `RedisConfig`

- **包路径**：`asia.lynne.aiassistantbackend.config`
- **类型**：配置类（`@Configuration`）
- **作用**：Redis 配置类，创建 `RedisTemplate<String, Object>` Bean，配置 Key 使用 `StringRedisSerializer`，Value 使用 `GenericJackson2JsonRedisSerializer`，用于 Redis 缓存操作。

### `SecurityConfig`

- **包路径**：`asia.lynne.aiassistantbackend.config`
- **类型**：安全配置类（`@Configuration`）
- **作用**：Spring Security 安全配置，定义安全过滤链。禁用 CSRF，配置 CORS 允许所有来源，使用无状态会话策略。配置 URL 权限规则：认证接口放行，SSE 流式接口放行（由 Controller 控制），聊天和文档接口需认证。注册 JWT 认证过滤器，配置 BCrypt 密码编码器。

### `SecurityContextHolderConfig`

- **包路径**：`asia.lynne.aiassistantbackend.config`
- **类型**：组件（`@Component`）
- **作用**：Spring Security 上下文配置，设置 `SecurityContextHolder` 使用 `MODE_INHERITABLETHREADLOCAL` 策略，使 SecurityContext 自动传播到子线程，解决 SSE 流式响应中 SecurityContext 丢失的问题。

### `WebMvcConfig`

- **包路径**：`asia.lynne.aiassistantbackend.config`
- **类型**：配置类（`@Configuration`）
- **作用**：Web MVC 配置，实现 `WebMvcConfigurer`。注册 `SessionIdValidationInterceptor` 拦截器对聊天流式和会话接口进行 SessionId 校验；配置 Jackson ObjectMapper 忽略无法序列化的属性和未知属性，避免序列化异常。

---

## 🎮 controller — 控制器层

### `AuthController`

- **包路径**：`asia.lynne.aiassistantbackend.controller`
- **作用**：认证控制器，映射 `/api/auth`，提供用户认证相关接口：
  - `POST /login` — 用户登录，返回 JWT Token 并设置 Cookie
  - `POST /register` — 用户注册，返回 JWT Token 并设置 Cookie
  - `POST /refresh` — 刷新 Token，从 Cookie 或请求头提取 refreshToken
  - `POST /logout` — 用户登出，清除 Token Cookie

### `ChatController`

- **包路径**：`asia.lynne.aiassistantbackend.controller`
- **作用**：聊天控制器，映射 `/api/chat`，提供 AI 对话核心功能：
  - `POST /session-id` — 生成新的会话 ID
  - `GET /sessions` — 获取用户历史会话列表（支持分页）
  - `GET /sessions/{sessionId}` — 获取指定会话的历史聊天记录
  - `POST /stream` — 流式对话（单会话模式，使用 user_id 作为 memoryId）
  - `POST /stream/{sessionId}` — 流式对话（多会话模式，使用 user_id:session_id 作为 memoryId）
  - `DELETE /clear` — 清空用户所有会话消息
  - `DELETE /memory/{sessionId}` — 删除指定会话的记忆
  - `DELETE /memory` — 删除默认会话的记忆
  - `GET /models` — 获取可用模型列表
  - `POST /cancel/{streamId}` — 取消流式输出
  - 所有接口需要认证（`@PreAuthorize("isAuthenticated()")`），SSE 响应使用 `SseEmitter`

### `DocumentController`

- **包路径**：`asia.lynne.aiassistantbackend.controller`
- **作用**：文档管理控制器，映射 `/api/documents`，提供文档知识库管理功能：
  - `POST /upload` — 上传单个私有文档（支持 TXT/Markdown/PDF，限制 10MB）
  - `POST /upload/batch` — 批量上传私有文档（最多 10 个文件）
  - `POST /upload/text` — 直接上传文本内容
  - `POST /upload/global` — 上传全局文档（仅管理员，对所有用户可见）
  - `GET /list` — 获取当前用户的文档列表
  - `GET /list/global` — 获取全局文档列表（仅管理员）
  - `GET /{id}` — 获取文档信息
  - `GET /{id}/download` — 下载文档文件
  - `DELETE /{id}` — 删除文档（同时删除向量数据、磁盘文件和数据库记录）
- **内部类**：`TextContentRequest` — 文本内容上传请求 DTO

---

## 📋 dto — 数据传输对象层

### `ApiResponse<T>`

- **包路径**：`asia.lynne.aiassistantbackend.dto`
- **作用**：统一 API 响应封装类，包含 code（状态码）、message（消息）、data（数据）三个字段。提供 `success()` 和 `error()` 静态工厂方法。

### `ChatMessageRecord`

- **包路径**：`asia.lynne.aiassistantbackend.dto`
- **作用**：聊天消息记录 DTO，用于返回历史聊天记录。包含 type（消息类型：USER/AI）、content（消息内容）、index（消息索引）三个字段。

### `LoginRequest`

- **包路径**：`asia.lynne.aiassistantbackend.dto`
- **作用**：登录请求 DTO，封装用户登录所需的参数（用户名/邮箱、密码）。

### `RegisterRequest`

- **包路径**：`asia.lynne.aiassistantbackend.dto`
- **作用**：注册请求 DTO，封装用户注册所需的参数（用户名、邮箱、密码等）。

### `ModelInfo`

- **包路径**：`asia.lynne.aiassistantbackend.dto`
- **作用**：模型信息 DTO，用于返回可用模型的详细信息，包含 name、modelName、description、temperature、maxTokens、supportsSearch 等字段。

### `PageResponse<T>`

- **包路径**：`asia.lynne.aiassistantbackend.dto`
- **作用**：分页响应 DTO，封装分页查询结果，包含 page（页码）、pageSize（每页大小）、total（总记录数）、items（数据列表）等字段。

### `SessionInfo`

- **包路径**：`asia.lynne.aiassistantbackend.dto`
- **作用**：会话信息 DTO，用于返回会话列表项，包含 sessionId、title（标题，取自第一条用户消息）、messageCount（消息数量）、updatedAt、createdAt 等字段。

### `TokenResponse`

- **包路径**：`asia.lynne.aiassistantbackend.dto`
- **作用**：Token 响应 DTO，封装认证成功后返回的 JWT Token 信息，包含 accessToken 和 refreshToken。

---

## 🏗️ entity — 实体层

### `ChatMessageForStore`

- **包路径**：`asia.lynne.aiassistantbackend.entity`
- **作用**：聊天消息存储实体，对应 `chat_messages` 数据库表，用于持久化会话消息。包含 userId、sessionId、messagesJson（消息 JSON 序列化）、messageCount、createdAt、updatedAt 等字段。

### `DocumentRecord`

- **包路径**：`asia.lynne.aiassistantbackend.entity`
- **作用**：文档记录实体，对应 `document_records` 数据库表，记录上传文档的元信息。包含文件名、文件路径、文件类型、文件大小、用户 ID、是否全局文档、文档 ID（用于向量数据库关联）、状态、创建/更新时间等字段。

### `User`

- **包路径**：`asia.lynne.aiassistantbackend.entity`
- **作用**：用户实体，对应用户数据库表，存储用户基本信息（用户名、密码、角色等）。

---

## ⚠️ exception — 异常处理层

### `BusinessException`

- **包路径**：`asia.lynne.aiassistantbackend.exception`
- **作用**：自定义业务异常类，封装业务逻辑中的异常情况，携带错误码和错误信息。

### `ErrorCode`

- **包路径**：`asia.lynne.aiassistantbackend.exception`
- **作用**：错误码枚举类，定义系统中所有业务错误码及对应的错误描述，统一管理错误码规范。

### `GlobalExceptionHandler`

- **包路径**：`asia.lynne.aiassistantbackend.exception`
- **作用**：全局异常处理器，使用 `@ControllerAdvice` 捕获并处理各类异常（业务异常、参数校验异常、权限异常等），将异常转换为统一的 `ApiResponse` 格式返回给前端。

---

## 🔒 interceptor — 拦截器层

### `SessionIdValidationInterceptor`

- **包路径**：`asia.lynne.aiassistantbackend.interceptor`
- **作用**：SessionId 校验拦截器，对聊天流式接口和会话接口中的 sessionId 路径参数进行合法性校验，防止非法的 sessionId 导致安全问题。

---

## 🗄️ mapper — 数据访问层

### `ChatMessageMapper`

- **包路径**：`asia.lynne.aiassistantbackend.mapper`
- **作用**：聊天消息数据访问接口（MyBatis Mapper），提供对 `chat_messages` 表的 CRUD 操作，包括按用户 ID 和会话 ID 查询、保存/更新消息、删除消息、分页查询会话列表、统计会话数量等方法。

### `DocumentRecordMapper`

- **包路径**：`asia.lynne.aiassistantbackend.mapper`
- **作用**：文档记录数据访问接口（MyBatis Mapper），提供对 `document_records` 表的 CRUD 操作，包括按用户 ID 和状态查询文档、查询全局文档、按 ID 查询/删除文档记录等方法。

### `UserMapper`

- **包路径**：`asia.lynne.aiassistantbackend.mapper`
- **作用**：用户数据访问接口（MyBatis Mapper），提供对用户表的查询操作，包括按用户名查询、按 ID 查询等方法。

---

## 💼 service — 业务逻辑层

### `AuthService`

- **包路径**：`asia.lynne.aiassistantbackend.service`
- **作用**：认证服务，处理用户登录、注册、Token 刷新、登出等业务逻辑。登录时验证密码并生成 JWT Token；注册时创建用户并加密密码；Token 刷新时验证 refreshToken 有效性并生成新 Token；登出时删除 refreshToken。

### `DocumentIngestionService`

- **包路径**：`asia.lynne.aiassistantbackend.service`
- **作用**：文档摄取服务，负责将用户上传的文档（文件或文本）解析、切割、向量化并存入 PgVector 向量数据库。支持单文件上传、批量上传、文本内容上传，同时将文档元信息保存到 `document_records` 表。支持私有文档和全局文档的区分。

### `RefreshTokenService`

- **包路径**：`asia.lynne.aiassistantbackend.service`
- **作用**：Refresh Token 服务，管理 JWT Refresh Token 的生成、验证和删除。使用 Redis 存储 Refresh Token，支持 Token 过期时间配置，实现 Token 的安全刷新机制。

### `UserService`

- **包路径**：`asia.lynne.aiassistantbackend.service`
- **作用**：用户服务，提供用户相关的业务逻辑，包括按用户名查询用户、按 ID 查询用户、用户注册等功能，实现 `UserDetailsService` 接口以集成 Spring Security 认证。

---

## 🔧 util — 工具类层

### `CookieUtil`

- **包路径**：`asia.lynne.aiassistantbackend.util`
- **作用**：Cookie 工具类，提供 Cookie 的设置和读取功能。支持设置 access_token 和 refresh_token Cookie（配置 HttpOnly、Secure、Path 等属性），从 Cookie 数组中读取指定名称的值，清除所有 Token Cookie 等操作。

### `JwtUtil`

- **包路径**：`asia.lynne.aiassistantbackend.util`
- **作用**：JWT 工具类，提供 JWT Token 的生成、解析和验证功能。支持从 Token 中提取用户 ID 和角色，验证 Token 是否过期，生成 access_token 和 refresh_token 等操作。

### `SessionIdUtil`

- **包路径**：`asia.lynne.aiassistantbackend.util`
- **作用**：Session ID 工具类，提供会话 ID 的生成和验证功能。生成的 Session ID 格式为 `sess_{userId}_{UUID}`，确保每个用户的会话 ID 全局唯一且可溯源。

---

## 📊 架构总览

```
┌─────────────────────────────────────────────────────────┐
│                    Controller 层                         │
│  AuthController / ChatController / DocumentController   │
└──────────────────────┬──────────────────────────────────┘
                       │
┌──────────────────────▼──────────────────────────────────┐
│                    Service 层                            │
│  AuthService / UserService / DocumentIngestionService   │
│  RefreshTokenService                                    │
└──────────────────────┬──────────────────────────────────┘
                       │
┌──────────────────────▼──────────────────────────────────┐
│                 AI Service 层                            │
│  AiCodeHelperServiceFactory / DynamicModelFactory       │
│  PersistentChatMemoryStore / RagConfig                  │
│  EmbeddingStoreForPgVector                              │
└──────────────────────┬──────────────────────────────────┘
                       │
┌──────────────────────▼──────────────────────────────────┐
│                  Data Access 层                          │
│  ChatMessageMapper / DocumentRecordMapper / UserMapper  │
└──────────────────────┬──────────────────────────────────┘
                       │
┌──────────────────────▼──────────────────────────────────┐
│                  Infrastructure                          │
│  PostgreSQL + PgVector / Redis / Spring Security / JWT  │
└─────────────────────────────────────────────────────────┘
```

---

> 文档生成时间：2025年  
> 作者：LingLed
