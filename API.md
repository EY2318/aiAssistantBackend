# API 文档

本文档描述 AI Assistant Backend 的所有 API 接口。

## 基础信息

- Base URL: `http://localhost:8080`
- Content-Type: `application/json`

## 通用响应格式

所有接口返回统一的 JSON 格式：

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

- `code`: 状态码，200 表示成功，其他表示失败
- `message`: 响应消息
- `data`: 响应数据

## 用户认证接口

### 功能特性

- 用户注册
- 用户登录
- JWT Token 认证（双 Token 机制）
  - Access Token：有效期 1 小时
  - Refresh Token：有效期 7 天，存储在 Redis 中
- Token 刷新
- 用户登出
- 支持 Cookie 和 JSON 两种返回方式

### 1. 用户注册

注册新用户账户。

**接口地址：** `POST /api/auth/register`

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| username | String | 是 | 用户名，3-50 个字符 |
| password | String | 是 | 密码，6-100 个字符 |
| email | String | 是 | 邮箱地址 |
| phone | String | 否 | 手机号码 |

**请求示例：**

```http
POST /api/auth/register
Content-Type: application/json

{
  "username": "testuser",
  "password": "password123",
  "email": "test@example.com",
  "phone": "13800138000"
}
```

**响应示例：**

**响应头：**
```
Set-Cookie: access_token=eyJhbGc...; HttpOnly; Path=/; Max-Age=3600
Set-Cookie: refresh_token=eyJhbGc...; HttpOnly; Path=/; Max-Age=604800
Content-Type: application/json
```

**响应体：**
```json
{
  "code": 200,
  "message": "注册成功",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 3600
  }
}
```

**错误响应：**

```json
{
  "code": 500,
  "message": "用户名已存在",
  "data": null
}
```

---

### 2. 用户登录

使用用户名和密码登录。

**接口地址：** `POST /api/auth/login`

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| username | String | 是 | 用户名 |
| password | String | 是 | 密码 |

**请求示例：**

```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "testuser",
  "password": "password123"
}
```

**响应示例：**

**响应头：**
```
Set-Cookie: access_token=eyJhbGc...; HttpOnly; Path=/; Max-Age=3600
Set-Cookie: refresh_token=eyJhbGc...; HttpOnly; Path=/; Max-Age=604800
Content-Type: application/json
```

**响应体：**
```json
{
  "code": 200,
  "message": "登录成功",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 3600
  }
}
```

**错误响应：**

```json
{
  "code": 500,
  "message": "用户不存在",
  "data": null
}
```

```json
{
  "code": 500,
  "message": "密码错误",
  "data": null
}
```

---

### 3. 刷新 Token

使用 Refresh Token 获取新的 Access Token 和 Refresh Token。

**接口地址：** `POST /api/auth/refresh`

**请求方式：**

系统支持两种方式传递 Refresh Token，优先使用 Cookie：

**方式 1：通过 Cookie（推荐）**

无需手动传递，浏览器会自动发送 Cookie。

```http
POST /api/auth/refresh
```

**方式 2：通过 Authorization 请求头**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| Authorization | String | 否 | Bearer Token，值为 Refresh Token（仅当 Cookie 不存在时使用） |

```http
POST /api/auth/refresh
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

**响应示例：**

**响应头：**
```
Set-Cookie: access_token=eyJhbGc...; HttpOnly; Path=/; Max-Age=3600
Set-Cookie: refresh_token=eyJhbGc...; HttpOnly; Path=/; Max-Age=604800
Content-Type: application/json
```

**响应体：**
```json
{
  "code": 200,
  "message": "刷新成功",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 3600
  }
}
```

**错误响应：**

```json
{
  "code": 500,
  "message": "Refresh Token 无效或已过期",
  "data": null
}
```

---

### 4. 用户登出

退出登录，使 Refresh Token 失效。

**接口地址：** `POST /api/auth/logout`

**请求方式：**

系统支持两种方式传递 Refresh Token，优先使用 Cookie：

**方式 1：通过 Cookie（推荐）**

无需手动传递，浏览器会自动发送 Cookie。

```http
POST /api/auth/logout
```

**方式 2：通过 Authorization 请求头**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| Authorization | String | 否 | Bearer Token，值为 Refresh Token（仅当 Cookie 不存在时使用） |

```http
POST /api/auth/logout
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

**响应示例：**

**响应头：**
```
Set-Cookie: access_token=; HttpOnly; Path=/; Max-Age=0
Set-Cookie: refresh_token=; HttpOnly; Path=/; Max-Age=0
Content-Type: application/json
```

**响应体：**
```json
{
  "code": 200,
  "message": "登出成功",
  "data": null
}
```

---

## RAG 文档管理接口

### 功能特性

- 上传 UTF-8 编码的文本文件到向量数据库
- 批量上传多个文本文件
- 直接上传文本内容
- 文档自动切割和向量化
- 支持检索增强生成（RAG）
- **权限控制**：所有接口需要 **ADMIN** 角色才能访问

### 权限说明

所有 RAG 文档管理接口都需要用户具有 `ADMIN` 角色。普通用户（`USER` 角色）无法访问这些接口。

**如何获取 ADMIN 角色：**

1. **方式 1：在数据库中直接创建管理员账户**
   ```sql
   INSERT INTO ai_assistant.users (username, password, email, role, status, created_at, updated_at)
   VALUES ('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'admin@example.com', 'ADMIN', 1, NOW(), NOW());
   ```

2. **方式 2：修改现有用户的角色**
   ```sql
   UPDATE ai_assistant.users SET role = 'ADMIN' WHERE username = 'your_username';
   ```

### 1. 上传单个文本文件

上传单个 UTF-8 编码的文本文件到向量数据库。

**接口地址：** `POST /api/documents/upload`

**权限要求：** ADMIN

**请求方式：** `multipart/form-data`

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| file | File | 是 | 文本文件（UTF-8 编码） |

**限制：**
- 文件大小：最大 10MB
- 文件类型：仅支持文本文件（text/*）

**请求示例：**

```http
POST /api/documents/upload
Content-Type: multipart/form-data; boundary=----WebKitFormBoundary

------WebKitFormBoundary
Content-Disposition: form-data; name="file"; filename="document.txt"
Content-Type: text/plain

这是文档内容...
------WebKitFormBoundary--
```

**使用 curl:**

```bash
curl -X POST http://localhost:8080/api/documents/upload \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -F "file=@/path/to/document.txt"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "文档上传成功，共处理 1 个文件",
  "data": "document.txt"
}
```

**错误响应：**

权限不足：
```json
{
  "code": 403,
  "message": "Forbidden",
  "data": null
}
```

文件类型错误：
```json
{
  "code": 400,
  "message": "只支持文本文件",
  "data": null
}
```

文件过大：
```json
{
  "code": 400,
  "message": "文件大小不能超过 10MB",
  "data": null
}
```

---

### 2. 批量上传文本文件

批量上传多个 UTF-8 编码的文本文件到向量数据库。

**接口地址：** `POST /api/documents/upload/batch`

**权限要求：** ADMIN

**请求方式：** `multipart/form-data`

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| files | File[] | 是 | 文本文件数组（UTF-8 编码） |

**限制：**
- 文件大小：单个文件最大 10MB
- 文件数量：一次最多上传 10 个文件
- 文件类型：仅支持文本文件（text/*）

**请求示例：**

```http
POST /api/documents/upload/batch
Content-Type: multipart/form-data; boundary=----WebKitFormBoundary

------WebKitFormBoundary
Content-Disposition: form-data; name="files"; filename="doc1.txt"
Content-Type: text/plain

文档1内容...
------WebKitFormBoundary
Content-Disposition: form-data; name="files"; filename="doc2.txt"
Content-Type: text/plain

文档2内容...
------WebKitFormBoundary--
```

**使用 curl:**

```bash
curl -X POST http://localhost:8080/api/documents/upload/batch \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -F "files=@/path/to/doc1.txt" \
  -F "files=@/path/to/doc2.txt"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "批量上传完成：成功 2 个，失败 0 个",
  "data": "总计: 2 个文件"
}
```

**错误响应：**

文件数量超限：
```json
{
  "code": 400,
  "message": "一次最多上传 10 个文件",
  "data": null
}
```

部分失败：
```json
{
  "code": 200,
  "message": "批量上传完成：成功 1 个，失败 1 个",
  "data": "总计: 2 个文件"
}
```

---

### 3. 上传文本内容

直接上传文本内容到向量数据库，无需文件。

**接口地址：** `POST /api/documents/upload/text`

**权限要求：** ADMIN

**请求方式：** `application/json`

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| content | String | 是 | 文本内容 |
| fileName | String | 是 | 文件名（用于元数据标识） |

**限制：**
- 文本大小：最大 10MB

**请求示例：**

```http
POST /api/documents/upload/text
Content-Type: application/json

{
  "content": "这是要上传的文本内容...",
  "fileName": "document.txt"
}
```

**使用 curl:**

```bash
curl -X POST http://localhost:8080/api/documents/upload/text \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "content": "这是要上传的文本内容...",
    "fileName": "document.txt"
  }'
```

**响应示例：**

```json
{
  "code": 200,
  "message": "文本内容上传成功",
  "data": "document.txt"
}
```

**错误响应：**

文本过大：
```json
{
  "code": 400,
  "message": "文本内容不能超过 10MB",
  "data": null
}
```

参数验证失败：
```json
{
  "code": 400,
  "message": "文本内容不能为空",
  "data": null
}
```

---

## 聊天对话接口

### 功能特性

- 流式对话：使用 Server-Sent Events (SSE) 实现实时流式响应
- 会话记忆：自动保存和加载用户对话历史
- 多会话支持：支持同一用户创建多个独立会话
- 持久化存储：会话消息自动保存到 PostgreSQL 数据库
- 记忆窗口：可配置保留的历史消息数量

### 1. 流式对话（单会话模式）

使用用户 ID 作为会话标识，每个用户只有一个会话。

**接口地址：** `POST /api/chat/stream`

**权限要求：** 已登录用户

**请求方式：** `application/json`

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| message | String | 是 | 用户消息内容 |

**请求示例：**

```http
POST /api/chat/stream
Content-Type: application/json

{
  "message": "你好，请介绍一下 Java"
}
```

**使用 curl:**

```bash
curl -N -X POST http://localhost:8080/api/chat/stream \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"message": "你好，请介绍一下 Java"}'
```

**响应格式：** Server-Sent Events (SSE) 流式响应

**事件类型：**

1. **message** - 流式内容
```
event: message
data: 你好！Java 是一种...

event: message
data: 编程语言...
```

2. **done** - 完成信号
```
event: done
data: [DONE]
```

3. **error** - 错误信息
```
event: error
data: 错误: 发生了一些问题
```

**JavaScript 使用示例：**

```javascript
const eventSource = new EventSource('/api/chat/stream', {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    'Authorization': `Bearer ${accessToken}`
  },
  body: JSON.stringify({ message: '你好' })
});

eventSource.addEventListener('message', (event) => {
  console.log('收到消息:', event.data);
});

eventSource.addEventListener('done', (event) => {
  console.log('对话完成');
  eventSource.close();
});

eventSource.addEventListener('error', (event) => {
  console.error('发生错误:', event.data);
  eventSource.close();
});
```

### 2. 流式对话（多会话模式）

使用用户 ID 和会话 ID 作为会话标识，支持同一用户创建多个独立会话。

**接口地址：** `POST /api/chat/stream/{sessionId}`

**权限要求：** 已登录用户

**请求方式：** `application/json`

**路径参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| sessionId | String | 是 | 会话 ID |

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| message | String | 是 | 用户消息内容 |

**请求示例：**

```http
POST /api/chat/stream/session-001
Content-Type: application/json

{
  "message": "介绍一下 Spring Boot"
}
```

**使用 curl:**

```bash
curl -N -X POST http://localhost:8080/api/chat/stream/session-001 \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"message": "介绍一下 Spring Boot"}'
```

**响应格式：** 与单会话模式相同

**JavaScript 使用示例：**

```javascript
const sessionId = 'session-001';
const eventSource = new EventSource(`/api/chat/stream/${sessionId}`, {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    'Authorization': `Bearer ${accessToken}`
  },
  body: JSON.stringify({ message: '介绍一下 Spring Boot' })
});

eventSource.addEventListener('message', (event) => {
  console.log('收到消息:', event.data);
});

eventSource.addEventListener('done', (event) => {
  console.log('对话完成');
  eventSource.close();
});

eventSource.addEventListener('error', (event) => {
  console.error('发生错误:', event.data);
  eventSource.close();
});
```

### 3. 清空会话消息

清空当前用户的所有会话消息。

**接口地址：** `DELETE /api/chat/clear`

**权限要求：** 已登录用户

**请求示例：**

```http
DELETE /api/chat/clear
Authorization: Bearer YOUR_ACCESS_TOKEN
```

**使用 curl:**

```bash
curl -X DELETE http://localhost:8080/api/chat/clear \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "成功清空 2 条会话消息",
  "data": null
}
```

### 4. 删除指定会话记忆

删除指定会话 ID 的记忆。

**接口地址：** `DELETE /api/chat/memory/{sessionId}`

**权限要求：** 已登录用户

**路径参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| sessionId | String | 是 | 会话 ID |

**请求示例：**

```http
DELETE /api/chat/memory/session-001
Authorization: Bearer YOUR_ACCESS_TOKEN
```

**使用 curl:**

```bash
curl -X DELETE http://localhost:8080/api/chat/memory/session-001 \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "成功删除会话 session-001 的记忆，影响行数: 1",
  "data": null
}
```

**错误响应：**

会话不存在：
```json
{
  "code": 200,
  "message": "成功删除会话 session-001 的记忆，影响行数: 0",
  "data": null
}
```

### 5. 删除默认会话记忆

删除默认会话（单会话模式）的记忆。

**接口地址：** `DELETE /api/chat/memory`

**权限要求：** 已登录用户

**请求示例：**

```http
DELETE /api/chat/memory
Authorization: Bearer YOUR_ACCESS_TOKEN
```

**使用 curl:**

```bash
curl -X DELETE http://localhost:8080/api/chat/memory \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "成功删除默认会话的记忆，影响行数: 1",
  "data": null
}
```

**错误响应：**

默认会话不存在：
```json
{
  "code": 200,
  "message": "成功删除默认会话的记忆，影响行数: 0",
  "data": null
}
```

### 会话记忆配置

在 `application.yml` 中配置会话记忆参数：

```yaml
# 会话记忆配置
chat:
  memory:
    max-messages: 10  # 保留的最大消息数量
```

**配置参数说明：**

| 参数 | 说明 | 默认值 |
|------|------|--------|
| max-messages | 保留的最大消息数量 | 10 |

**注意事项：**
- 消息数量包括用户消息和 AI 回复
- 较大的值会保留更多上下文，但会增加 token 消耗
- 较小的值会节省 token，但可能丢失早期对话上下文
- 建议根据实际需求调整，通常 10-20 条消息较为合适

---

## RAG 配置说明

在 `application.yml` 中配置 RAG 相关参数：

```yaml
# RAG 文档切割配置
rag:
  document:
    # 文档切割最大字符数
    max-chunk-size: 1000
    # 文档切割重叠字符数
    chunk-overlap: 200
    # 检索时最多返回的结果数
    max-results: 5
    # 检索最低相似度分数
    min-score: 0.75

# PgVector 向量数据库配置
pgvector:
  host: localhost
  port: 5432
  database: postgres
  user: postgres
  password: your_password
  table: my_embeddings
```

### 配置参数说明

| 参数 | 说明 | 默认值 |
|------|------|--------|
| max-chunk-size | 文档切割的最大字符数 | 1000 |
| chunk-overlap | 文档切割的重叠字符数 | 200 |
| max-results | 检索时最多返回的结果数 | 5 |
| min-score | 检索的最低相似度分数（0-1） | 0.75 |

## Token 获取方式

本系统支持两种 Token 获取方式，前端可以根据需求选择使用。

### 方式 1：从 Cookie 获取（推荐）

浏览器自动管理 Cookie，无需手动处理。

**优点：**
- 自动管理，无需手动存储
- 更安全，可设置 HttpOnly 防止 XSS 攻击
- 自动随请求发送，无需手动添加请求头

**缺点：**
- 跨域配置较复杂
- 移动端需要额外处理

**使用示例：**

```javascript
// 登录后，浏览器自动保存 Cookie
// 后续请求会自动带上 Cookie
fetch('/api/protected-endpoint')
  .then(response => response.json())
  .then(data => console.log(data));

// 刷新 Token - 自动使用 Cookie
fetch('/api/auth/refresh')
  .then(response => response.json())
  .then(data => console.log(data));

// 登出 - 自动使用 Cookie
fetch('/api/auth/logout')
  .then(response => response.json())
  .then(data => console.log(data));
```

**注意：** 刷新 Token 和登出接口优先使用 Cookie，无需手动传递 RefreshToken。如果 Cookie 不存在，才会从 Authorization 请求头获取。

### 方式 2：从 JSON 响应获取

从响应 JSON 中读取 Token，手动存储和发送。

**优点：**
- 灵活性高，支持各种客户端
- 跨域配置简单
- 适用于 SPA、移动应用

**缺点：**
- 需要手动管理 Token 存储
- 需要在请求头中手动添加 Token

**使用示例：**

```javascript
// 登录
const response = await fetch('/api/auth/login', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ username, password })
});
const data = await response.json();

// 保存 Token
localStorage.setItem('accessToken', data.data.accessToken);
localStorage.setItem('refreshToken', data.data.refreshToken);

// 后续请求
const protectedResponse = await fetch('/api/protected-endpoint', {
  headers: {
    'Authorization': `Bearer ${localStorage.getItem('accessToken')}`
  }
});

// 刷新 Token
const refreshResponse = await fetch('/api/auth/refresh', {
  headers: {
    'Authorization': `Bearer ${localStorage.getItem('refreshToken')}`
  }
});
const refreshData = await refreshResponse.json();

// 更新 Token
localStorage.setItem('accessToken', refreshData.data.accessToken);
localStorage.setItem('refreshToken', refreshData.data.refreshToken);

// 登出
await fetch('/api/auth/logout', {
  headers: {
    'Authorization': `Bearer ${localStorage.getItem('refreshToken')}`
  }
});

// 清除 Token
localStorage.removeItem('accessToken');
localStorage.removeItem('refreshToken');
```

### Cookie 配置说明

系统返回的 Cookie 具有以下安全配置：

- **HttpOnly**: JavaScript 无法读取，防止 XSS 攻击
- **Secure**: 生产环境设置为 true，只在 HTTPS 下传输
- **Path**: 对整个应用有效
- **SameSite**: 防止 CSRF 攻击
- **Max-Age**: Access Token 1 小时，Refresh Token 7 天

---

## 配置说明

在 `application.yml` 中配置 JWT 相关参数：

```yaml
jwt:
  secret: your-secret-key-must-be-at-least-256-bits-long-for-hs256-algorithm-please-change-this-in-production
  access-token-expiration: 3600000    # 1小时（毫秒）
  refresh-token-expiration: 604800000  # 7天（毫秒）
```

**注意：** 生产环境务必修改 `jwt.secret` 为一个强密钥。

## 安全说明

1. 所有密码都使用 BCrypt 加密存储
2. Access Token 有效期较短（1 小时），需要定期使用 Refresh Token 刷新
3. Refresh Token 存储在 Redis 中，支持主动失效
4. 登出时会立即使 Refresh Token 失效
5. 生产环境必须修改默认的 JWT 密钥
6. Cookie 安全配置：
   - HttpOnly：防止 JavaScript 读取，避免 XSS 攻击
   - SameSite：防止 CSRF 攻击
   - Secure：生产环境启用，确保只在 HTTPS 下传输
7. 全局异常处理：所有异常统一返回 ApiResponse 格式
8. 参数校验：使用 @Valid 注解进行请求参数验证

## 错误码说明

| 错误码 | 说明 |
|--------|------|
| 200 | 操作成功 |
| 400 | 请求参数错误 |
| 401 | 未授权 |
| 403 | 禁止访问（权限不足） |
| 404 | 资源不存在 |
| 500 | 系统内部错误 |
| 2001 | 用户不存在 |
| 2002 | 用户名已存在 |
| 2003 | 邮箱已被注册 |
| 2004 | 密码错误 |
| 2005 | 账户已被禁用 |
| 2006 | 用户未登录 |
| 3001 | Token 无效 |
| 3002 | Token 已过期 |
| 3003 | Refresh Token 无效或已过期 |
| 3004 | Refresh Token 不存在 |
| 4001 | 权限不足，需要 ADMIN 角色 |
| 4002 | 文件类型不支持 |
| 4003 | 文件大小超过限制 |
| 4004 | 文本内容超过限制 |