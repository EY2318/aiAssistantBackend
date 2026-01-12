# API 文档

本文档描述 AI Assistant Backend 的所有 API 接口。

## 基础信息

- Base URL: `http://localhost:8080`
- Content-Type: `application/json`

## 认证方式

系统支持两种认证方式，优先使用 Cookie，如果 Cookie 不存在则使用 Authorization 请求头：

### 方式 1：Cookie（推荐）

登录后，系统会自动设置以下 Cookie：

- `access_token`: Access Token，有效期 1 小时
- `refresh_token`: Refresh Token，有效期 7 天

浏览器会自动在后续请求中发送这些 Cookie，无需手动处理。

### 方式 2：Authorization 请求头

如果无法使用 Cookie（如跨域请求），可以在请求头中携带 Token：

```http
Authorization: Bearer YOUR_ACCESS_TOKEN
```

**注意：**
- 大部分接口（如 `/api/chat/**`）需要认证，未认证的请求将返回 403 Forbidden
- Refresh Token 相关接口（刷新、登出）优先使用 Cookie
- 文档中的示例同时展示了两种方式的使用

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

- 上传文件到向量数据库（支持 TXT、Markdown、PDF 格式）
- 文件以原样保存在磁盘上，数据库只保存路径引用
- 批量上传多个文件
- 直接上传文本内容（保存为 .txt 文件）
- 文档自动切割和向量化
- 支持检索增强生成（RAG）
- 支持用户独立知识库和全局知识库
- 文档下载功能

### 权限说明

| 接口类型 | 权限要求 | 说明 |
|---------|---------|------|
| 用户私有文档上传 | 所有认证用户 | 普通用户可上传自己的文档 |
| 全局文档上传 | ADMIN | 仅管理员可上传全局文档 |
| 文档下载 | 所有认证用户 | 可下载自己的文档或全局文档 |
| 文档删除 | 所有认证用户 | 只能删除自己的文档 |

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

### 支持的文件格式

| 格式 | 扩展名 | MIME 类型 | 说明 |
|------|--------|-----------|------|
| 纯文本 | .txt | text/plain | 纯文本文件 |
| Markdown | .md | text/markdown | Markdown 格式文档 |
| PDF | .pdf | application/pdf | PDF 文档 |

### 1. 上传单个文件（用户私有文档）

上传单个文件到向量数据库，文件以原样保存在磁盘上，文档仅对上传者可见。

**接口地址：** `POST /api/documents/upload`

**权限要求：** 所有认证用户

**请求方式：** `multipart/form-data`

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| file | File | 是 | 文件（TXT、Markdown 或 PDF 格式） |

**限制：**
- 文件大小：最大 10MB
- 文件类型：仅支持 TXT (.txt)、Markdown (.md)、PDF (.pdf) 格式

**请求示例：**

**上传 TXT 文件：**

```http
POST /api/documents/upload
Content-Type: multipart/form-data; boundary=----WebKitFormBoundary

------WebKitFormBoundary
Content-Disposition: form-data; name="file"; filename="document.txt"
Content-Type: text/plain

这是文档内容...
------WebKitFormBoundary--
```

**上传 Markdown 文件：**

```http
POST /api/documents/upload
Content-Type: multipart/form-data; boundary=----WebKitFormBoundary

------WebKitFormBoundary
Content-Disposition: form-data; name="file"; filename="readme.md"
Content-Type: text/markdown

# 文档标题

这是 Markdown 文档内容...
------WebKitFormBoundary--
```

**上传 PDF 文件：**

```http
POST /api/documents/upload
Content-Type: multipart/form-data; boundary=----WebKitFormBoundary

------WebKitFormBoundary
Content-Disposition: form-data; name="file"; filename="document.pdf"
Content-Type: application/pdf

%PDF-1.4...
------WebKitFormBoundary--
```

**使用 curl:**

```bash
curl -X POST http://localhost:8080/api/documents/upload \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -F "file=@document.txt"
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

```json
{
  "code": 400,
  "message": "不支持的文件类型，仅支持 TXT、Markdown 和 PDF 格式",
  "data": null
}
```

### 2. 批量上传文件（用户私有文档）

批量上传多个文件到向量数据库，文件以原样保存在磁盘上，文档仅对上传者可见。

**接口地址：** `POST /api/documents/upload/batch`

**权限要求：** 所有认证用户

**请求方式：** `multipart/form-data`

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| files | File[] | 是 | 文件列表（TXT、Markdown 或 PDF 格式） |

**限制：**

- 文件大小：每个文件最大 10MB
- 文件数量：最多 10 个文件
- 文件类型：仅支持 TXT (.txt)、Markdown (.md)、PDF (.pdf) 格式

**请求示例：**

```bash
curl -X POST http://localhost:8080/api/documents/upload/batch \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -F "files=@document1.txt" \
  -F "files=@readme.md" \
  -F "files=@manual.pdf"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "批量上传完成：成功 3 个，失败 0 个",
  "data": "总计: 3 个文件"
}
```

### 3. 上传文本内容（用户私有文档）

直接上传文本内容，系统会自动将其保存为 .txt 文件到磁盘。

**接口地址：** `POST /api/documents/upload/text`

**权限要求：** 所有认证用户

**请求方式：** `application/json`

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| content | String | 是 | 文本内容 |
| fileName | String | 是 | 文件名（用于元数据和保存文件） |

**限制：**
- 内容大小：最大 10MB
- 文件格式：自动保存为 .txt 文件

**请求示例：**

```http
POST /api/documents/upload/text
Content-Type: application/json

{
  "content": "这是文档内容",
  "fileName": "document.txt"
}
```

**使用 curl:**

```bash
curl -X POST http://localhost:8080/api/documents/upload/text \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "content": "这是文档内容",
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

### 4. 上传全局文档

上传单个文件到向量数据库，文件以原样保存在磁盘上，文档对所有用户可见。

**接口地址：** `POST /api/documents/upload/global`

**权限要求：** ADMIN

**请求方式：** `multipart/form-data`

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| file | File | 是 | 文件（TXT、Markdown 或 PDF 格式） |

**限制：**
- 文件大小：最大 10MB
- 文件类型：仅支持 TXT (.txt)、Markdown (.md)、PDF (.pdf) 格式

**请求示例：**

```bash
curl -X POST http://localhost:8080/api/documents/upload/global \
  -H "Authorization: Bearer ADMIN_TOKEN" \
  -F "file=@company_policy.pdf"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "全局文档上传成功，共处理 1 个文件",
  "data": "company_policy.pdf"
}
```

### 5. 获取文档列表

获取当前用户的文档列表，包括用户私有文档和全局文档。

**接口地址：** `GET /api/documents/list`

**权限要求：** 所有认证用户

**请求方式：** `GET`

**请求头：**

```
Authorization: Bearer YOUR_ACCESS_TOKEN
```

**响应示例：**

```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 1,
      "userId": 123,
      "fileName": "document.txt",
      "filePath": "./uploads/users/123/550e8400-e29b-41d4-a716-446655440000.txt",
      "fileSize": 1024,
      "fileType": "text/plain",
      "isGlobal": false,
      "status": 1,
      "documentId": "550e8400-e29b-41d4-a716-446655440000",
      "createdAt": "2026-01-10T10:00:00",
      "updatedAt": "2026-01-10T10:00:00"
    },
    {
      "id": 2,
      "userId": 1,
      "fileName": "company_policy.pdf",
      "filePath": "./uploads/global/660e8400-e29b-41d4-a716-446655440000.pdf",
      "fileSize": 2048,
      "fileType": "application/pdf",
      "isGlobal": true,
      "status": 1,
      "documentId": "660e8400-e29b-41d4-a716-446655440000",
      "createdAt": "2026-01-10T11:00:00",
      "updatedAt": "2026-01-10T11:00:00"
    }
  ]
}
```

### 6. 获取全局文档列表

获取所有全局文档列表（仅管理员可访问）。

**接口地址：** `GET /api/documents/list/global`

**权限要求：** ADMIN

**请求方式：** `GET`

**请求头：**

```
Authorization: Bearer ADMIN_TOKEN
```

**响应示例：**

```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 2,
      "userId": 1,
      "fileName": "company_policy.pdf",
      "filePath": "./uploads/global/660e8400-e29b-41d4-a716-446655440000.pdf",
      "fileSize": 2048,
      "fileType": "application/pdf",
      "isGlobal": true,
      "status": 1,
      "documentId": "660e8400-e29b-41d4-a716-446655440000",
      "createdAt": "2026-01-10T11:00:00",
      "updatedAt": "2026-01-10T11:00:00"
    }
  ]
}
```

### 7. 获取文档信息

获取指定文档的基本信息（不包括文件内容）。

**接口地址：** `GET /api/documents/{id}`

**权限要求：** 所有认证用户

**请求方式：** `GET`

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| id | Long | 是 | 文档 ID |

**请求头：**

```
Authorization: Bearer YOUR_ACCESS_TOKEN
```

**响应示例：**

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "userId": 123,
    "fileName": "document.txt",
    "filePath": "./uploads/users/123/550e8400-e29b-41d4-a716-446655440000.txt",
    "fileSize": 1024,
    "fileType": "text/plain",
    "isGlobal": false,
    "status": 1,
    "documentId": "550e8400-e29b-41d4-a716-446655440000",
    "createdAt": "2026-01-10T10:00:00",
    "updatedAt": "2026-01-10T10:00:00"
  }
}
```

**响应字段说明：**

| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | Long | 文档记录 ID |
| userId | Long | 用户 ID |
| fileName | String | 原始文件名（不含 UUID） |
| filePath | String | 文件存储路径（磁盘上的完整路径，包含 UUID） |
| fileSize | Long | 文件大小（字节） |
| fileType | String | 文件类型（MIME 类型） |
| isGlobal | Boolean | 是否为全局文档 |
| status | Integer | 状态（1-正常，0-已删除） |
| documentId | String | 文档唯一标识（UUID），用于向量数据库过滤和删除 |
| createdAt | LocalDateTime | 创建时间 |
| updatedAt | LocalDateTime | 更新时间 |
```

### 8. 下载文档

下载指定文档的文件内容,返回文件流。

**接口地址：** `GET /api/documents/{id}/download`

**权限要求：** 所有认证用户(只能下载自己的文档或全局文档)

**请求方式：** `GET`

**路径参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| id | Long | 是 | 文档 ID |

**请求头：**

```
Authorization: Bearer YOUR_ACCESS_TOKEN
```

**响应：**

- **Content-Type**: 根据文件类型自动设置(text/plain, application/pdf, text/markdown 等)
- **Content-Disposition**: `attachment; filename="{原始文件名}"`
- **Content-Length**: 文件大小(字节)

**响应示例:**

成功下载:
```
Content-Type: text/plain
Content-Disposition: attachment; filename="document.txt"
Content-Length: 1024

这是文档内容...
```

**使用 curl:**

```bash
# 下载文件(自动使用原始文件名)
curl -X GET http://localhost:8080/api/documents/1/download \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -O -J

# 下载文件并指定保存名称
curl -X GET http://localhost:8080/api/documents/1/download \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -o downloaded_file.txt
```

**JavaScript 使用示例:**

```javascript
// 下载文档
async function downloadDocument(documentId) {
  const response = await fetch(`/api/documents/${documentId}/download`, {
    method: 'GET',
    headers: {
      'Authorization': `Bearer ${accessToken}`
    }
  });
  
  if (response.ok) {
    // 从响应头获取文件名
    const contentDisposition = response.headers.get('Content-Disposition');
    const fileName = contentDisposition
      .split('filename=')[1]
      .replace(/"/g, '');
    
    // 获取文件内容
    const blob = await response.blob();
    
    // 创建下载链接
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = fileName;
    document.body.appendChild(a);
    a.click();
    
    // 清理
    setTimeout(() => {
      document.body.removeChild(a);
      window.URL.revokeObjectURL(url);
    }, 0);
  } else {
    alert('下载失败');
  }
}
```

**错误响应:**

文档不存在(404):
```json
{
  "code": 404,
  "message": "文档不存在",
  "data": null
}
```

无权访问(403):
```
HTTP/1.1 403 Forbidden
```

文件不存在(404):
```
HTTP/1.1 404 Not Found
```

**注意事项:**

- ✅ **权限检查**: 只能下载自己的文档或全局文档
- ✅ **文件名**: 使用原始文件名(不含 UUID)
- ✅ **Content-Type**: 根据文件类型自动设置
- ✅ **下载方式**: 使用 `attachment` 方式,触发浏览器下载
- ⚠️ **文件大小**: 大文件下载可能需要较长时间
- ⚠️ **网络错误**: 网络中断可能导致下载失败

### 9. 删除文档

删除指定文档（软删除），同时删除磁盘上的文件和向量数据库中的嵌入数据。

**接口地址：** `DELETE /api/documents/{id}`

**权限要求：** 所有认证用户

**请求方式：** `DELETE`

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| id | Long | 是 | 文档 ID |

**请求头：**

```
Authorization: Bearer YOUR_ACCESS_TOKEN
```

**响应示例：**

```json
{
  "code": 200,
  "message": "文档删除成功，影响行数: 1",
  "data": null
}
```

### 文档类型对比

| 特性 | 用户私有文档 | 全局文档 |
|------|-------------|---------|
| 上传权限 | 所有认证用户 | 仅 ADMIN |
| 可见范围 | 仅上传者 | 所有用户 |
| 检索范围 | 仅上传者检索 | 所有用户检索 |
| 下载权限 | 仅上传者 | 所有用户 |
| 删除权限 | 仅上传者 | 不可删除 |

### 文件存储说明

- **存储位置**：磁盘（`./uploads/` 目录）
- **用户私有文档**：`./uploads/users/{userId}/`
- **全局文档**：`./uploads/global/`
- **文件命名**：使用 document_id 作为文件名（UUID 格式），避免冲突
- **document_id 说明**：每个文档有唯一的 document_id，用于：
  - 向量数据库过滤和删除
  - 磁盘文件命名
  - 确保数据一致性
- **数据库**：只保存文件路径引用，不保存文件内容

### 删除流程

删除文档时会执行以下操作：

1. **删除向量数据库中的嵌入数据**：
   - 使用 document_id 作为过滤器
   - 删除所有匹配的嵌入数据
   - 确保向量数据库与文档记录同步

2. **删除磁盘文件**：
   - 根据 file_path 删除磁盘上的文件
   - 如果文件不存在则跳过

3. **软删除数据库记录**：
   - 将 status 字段设置为 0
   - 记录更新时间

**注意：** 删除操作不可逆，请谨慎操作。

---
- 文件大小：每个文件最大 10MB
- 文件类型：仅支持文本文件（text/*）
- 数量限制：一次最多上传 10 个文件

**请求示例：**

```bash
curl -X POST http://localhost:8080/api/documents/upload/batch \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -F "files=@doc1.txt" \
  -F "files=@doc2.txt"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "批量上传完成：成功 2 个，失败 0 个",
  "data": "总计: 2 个文件"
}
```

### 3. 上传文本内容（用户私有文档）

直接上传文本内容到向量数据库，文档仅对上传者可见。

**接口地址：** `POST /api/documents/upload/text`

**权限要求：** 所有认证用户

**请求方式：** `application/json`

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| content | String | 是 | 文本内容 |
| fileName | String | 是 | 文件名（用于元数据） |

**限制：**
- 内容大小：最大 10MB

**请求示例：**

```json
{
  "content": "这是文档内容",
  "fileName": "document.txt"
}
```

**使用 curl:**

```bash
curl -X POST http://localhost:8080/api/documents/upload/text \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "content": "这是文档内容",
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

### 4. 上传全局文档

上传全局文档到向量数据库，全局文档对所有用户可见，仅管理员可上传。

**接口地址：** `POST /api/documents/upload/global`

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

```bash
curl -X POST http://localhost:8080/api/documents/upload/global \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -F "file=@global_doc.txt"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "全局文档上传成功，共处理 1 个文件",
  "data": "global_doc.txt"
}
```

### 5. 获取用户文档列表

获取当前用户的所有文档列表，包括私有文档和全局文档。

**接口地址：** `GET /api/documents/list`

**权限要求：** 所有认证用户

**请求示例：**

```bash
curl -X GET http://localhost:8080/api/documents/list \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 1,
      "userId": 123,
      "fileName": "document1.txt",
      "fileContent": "这是文档1的内容...",
      "fileSize": 1024,
      "fileType": "text/plain",
      "isGlobal": false,
      "status": 1,
      "createdAt": "2026-01-10T10:00:00",
      "updatedAt": "2026-01-10T10:00:00"
    },
    {
      "id": 2,
      "userId": 456,
      "fileName": "global_doc.txt",
      "fileContent": "这是全局文档的内容...",
      "fileSize": 2048,
      "fileType": "text/plain",
      "isGlobal": true,
      "status": 1,
      "createdAt": "2026-01-10T11:00:00",
      "updatedAt": "2026-01-10T11:00:00"
    }
  ]
}
```

### 6. 获取全局文档列表

获取所有全局文档列表，仅管理员可访问。

**接口地址：** `GET /api/documents/list/global`

**权限要求：** ADMIN

**请求示例：**

```bash
curl -X GET http://localhost:8080/api/documents/list/global \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 2,
      "userId": 456,
      "fileName": "global_doc.txt",
      "fileContent": "这是全局文档的内容...",
      "fileSize": 2048,
      "fileType": "text/plain",
      "isGlobal": true,
      "status": 1,
      "createdAt": "2026-01-10T11:00:00",
      "updatedAt": "2026-01-10T11:00:00"
    }
  ]
}
```

### 7. 获取文档信息

获取指定文档的基本信息（不包括文件内容）。

**接口地址：** `GET /api/documents/{id}`

**权限要求：** 所有认证用户（只能访问自己的文档或全局文档）

**路径参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| id | Long | 是 | 文档 ID |

**请求示例：**

```bash
curl -X GET http://localhost:8080/api/documents/1 \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "userId": 123,
    "fileName": "document1.txt",
    "filePath": "./uploads/users/123/550e8400-e29b-41d4-a716-446655440000.txt",
    "fileSize": 1024,
    "fileType": "text/plain",
    "isGlobal": false,
    "status": 1,
    "documentId": "550e8400-e29b-41d4-a716-446655440000",
    "createdAt": "2026-01-10T10:00:00",
    "updatedAt": "2026-01-10T10:00:00"
  }
}
```

**响应字段说明：**

| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | Long | 文档记录 ID |
| userId | Long | 用户 ID |
| fileName | String | 原始文件名（不含 UUID） |
| filePath | String | 文件存储路径（磁盘上的完整路径，包含 UUID） |
| fileSize | Long | 文件大小（字节） |
| fileType | String | 文件类型（MIME 类型） |
| isGlobal | Boolean | 是否为全局文档 |
| status | Integer | 状态（1-正常，0-已删除） |
| documentId | String | 文档唯一标识（UUID），用于向量数据库过滤和删除 |
| createdAt | LocalDateTime | 创建时间 |
| updatedAt | LocalDateTime | 更新时间 |

**错误响应示例：**

```json
{
  "code": 403,
  "message": "无权访问该文档",
  "data": null
}
```

```json
{
  "code": 404,
  "message": "文档不存在",
  "data": null
}
```

**注意：** 此接口只返回文档的基本信息，不包括文件内容。如需下载文件内容，请使用下载接口。

### 8. 删除文档

删除指定文档（软删除），用户只能删除自己的文档。

**接口地址：** `DELETE /api/documents/{id}`

**权限要求：** 所有认证用户（只能删除自己的文档）

**路径参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| id | Long | 是 | 文档 ID |

**请求示例：**

```bash
curl -X DELETE http://localhost:8080/api/documents/1 \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "文档删除成功，影响行数: 1",
  "data": null
}
```

**错误响应示例：**

```json
{
  "code": 403,
  "message": "无权删除该文档",
  "data": null
}
```

```json
{
  "code": 404,
  "message": "文档不存在",
  "data": null
}
```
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

## 模型管理接口

### 功能特性

- 获取可用模型列表
- 支持多模型配置
- 每个模型支持启用/禁用网络搜索

### 1. 获取可用模型列表

获取系统中所有已配置的模型信息。

**接口地址：** `GET /api/chat/models`

**权限要求：** 已登录用户

**请求示例：**

```http
GET /api/chat/models
Authorization: Bearer YOUR_ACCESS_TOKEN
```

**使用 curl:**

```bash
curl -X GET http://localhost:8080/api/chat/models \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "name": "qwen-max",
      "modelName": "qwen-max",
      "description": "通义千问最强模型",
      "temperature": 0.7,
      "maxTokens": 4096,
      "supportsSearch": true
    },
    {
      "name": "qwen-plus",
      "modelName": "qwen-plus",
      "description": "通义千问增强模型",
      "temperature": 0.7,
      "maxTokens": 4096,
      "supportsSearch": true
    }
  ]
}
```

**响应字段说明：**

| 字段名 | 类型 | 说明 |
|--------|------|------|
| name | String | 模型名称（用于选择模型） |
| modelName | String | 模型实际名称 |
| description | String | 模型描述 |
| temperature | Double | 温度参数，控制输出的随机性 |
| maxTokens | Integer | 最大输出 token 数 |
| supportsSearch | Boolean | 是否支持网络搜索 |

**JavaScript 使用示例：**

```javascript
// 获取可用模型列表
async function getAvailableModels() {
  const response = await fetch('/api/chat/models', {
    method: 'GET',
    headers: {
      'Authorization': `Bearer ${accessToken}`
    }
  });
  
  const result = await response.json();
  
  if (result.code === 200) {
    // 显示模型选择器
    displayModelSelector(result.data);
  }
}

// 显示模型选择器
function displayModelSelector(models) {
  const select = document.getElementById('model-select');
  select.innerHTML = '';
  
  models.forEach(model => {
    const option = document.createElement('option');
    option.value = model.name;
    option.textContent = `${model.name} - ${model.description}`;
    select.appendChild(option);
  });
}

// 发送消息时使用选择的模型
async function sendMessage(message) {
  const selectedModel = document.getElementById('model-select').value;
  const enableSearch = document.getElementById('enable-search').checked;
  
  const url = `/api/chat/stream?model=${selectedModel}&enableSearch=${enableSearch}`;
  // ... 发送消息逻辑
}
```

---

## 聊天对话接口

### 功能特性

- 流式对话：使用 Server-Sent Events (SSE) 实现实时流式响应
- 会话记忆：自动保存和加载用户对话历史
- 多会话支持：支持同一用户创建多个独立会话
- 会话列表：查看历史会话，支持选择继续对话
- 会话管理：后端生成和校验 sessionId，使用 JWT 无状态方式
- 取消输出：支持取消正在进行的流式输出，节省 token 消耗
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
| model | String | 否 | 模型名称，不提供则使用第一个可用模型 |
| enableSearch | Boolean | 否 | 是否启用网络搜索，默认 true |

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
# 基础对话（使用默认模型）
curl -N -X POST http://localhost:8080/api/chat/stream \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"message": "你好，请介绍一下 Java"}'

# 指定模型和禁用搜索
curl -N -X POST "http://localhost:8080/api/chat/stream?model=qwen-plus&enableSearch=false" \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"message": "介绍一下 Spring Boot"}'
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
data: {"tokenUsage":{"inputTokenCount":50,"outputTokenCount":200,"totalTokenCount":250},"finishReason":"STOP"}
```

3. **error** - 错误信息
```
event: error
data: 错误: 发生了一些问题
```

**done 事件字段说明：**

| 字段名 | 类型 | 说明 |
|--------|------|------|
| tokenUsage | Object | Token 使用情况 |
| tokenUsage.inputTokenCount | Integer | 输入 token 数 |
| tokenUsage.outputTokenCount | Integer | 输出 token 数 |
| tokenUsage.totalTokenCount | Integer | 总 token 数 |
| finishReason | String | 完成原因（如：STOP、LENGTH、ERROR 等） |

**JavaScript 使用示例：**

```javascript
let currentStreamId = null;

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
  // 追加到聊天界面
  appendMessage(event.data);
});

eventSource.addEventListener('done', (event) => {
  console.log('对话完成');
  eventSource.close();
  currentStreamId = null;
});

eventSource.addEventListener('error', (event) => {
  console.error('发生错误:', event.data);
  eventSource.close();
  currentStreamId = null;
});

// 注意：实际使用时，streamId 需要从服务端响应中获取
// 这里只是示例，具体获取方式需要根据实际实现调整
// 可以通过响应头或其他方式传递 streamId

// 取消流式输出（可选）
async function cancelCurrentStream() {
  if (currentStreamId) {
    await fetch(`/api/chat/cancel/${currentStreamId}`, {
      method: 'POST',
      headers: {
        'Authorization': `Bearer ${accessToken}`
      }
    });
    eventSource.close();
    currentStreamId = null;
  }
}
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
| model | String | 否 | 模型名称，不提供则使用第一个可用模型 |
| enableSearch | Boolean | 否 | 是否启用网络搜索，默认 true |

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
# 基础对话（使用默认模型）
curl -N -X POST http://localhost:8080/api/chat/stream/session-001 \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"message": "介绍一下 Spring Boot"}'

# 指定模型和启用搜索
curl -N -X POST "http://localhost:8080/api/chat/stream/session-001?model=qwen-max&enableSearch=true" \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"message": "介绍一下 Spring Boot"}'
```

**响应格式：** 与单会话模式相同

**JavaScript 使用示例：**

```javascript
const sessionId = 'session-001';
let currentStreamId = null;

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
  // 追加到聊天界面
  appendMessage(event.data);
});

eventSource.addEventListener('done', (event) => {
  console.log('对话完成');
  eventSource.close();
  currentStreamId = null;
});

eventSource.addEventListener('error', (event) => {
  console.error('发生错误:', event.data);
  eventSource.close();
  currentStreamId = null;
});

// 注意：实际使用时，streamId 需要从服务端响应中获取
// 这里只是示例，具体获取方式需要根据实际实现调整

// 取消流式输出（可选）
async function cancelCurrentStream() {
  if (currentStreamId) {
    await fetch(`/api/chat/cancel/${currentStreamId}`, {
      method: 'POST',
      headers: {
        'Authorization': `Bearer ${accessToken}`
      }
    });
    eventSource.close();
    currentStreamId = null;
  }
}
```

### 3. 生成会话 ID

生成一个新的会话 ID，用于创建新对话。生成的 sessionId 由后端管理，永久有效。

**接口地址：** `POST /api/chat/session-id`

**权限要求：** 已登录用户

**请求示例：**

```http
POST /api/chat/session-id
Authorization: Bearer YOUR_ACCESS_TOKEN
```

**使用 curl:**

```bash
curl -X POST http://localhost:8080/api/chat/session-id \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "success",
  "data": "550e8400-e29b-41d4-a716-446655440000"
}
```

**JavaScript 使用示例：**

```javascript
// 生成新的会话 ID
async function createNewSession() {
  const response = await fetch('/api/chat/session-id', {
    method: 'POST',
    headers: {
      'Authorization': `Bearer ${accessToken}`
    }
  });
  
  const result = await response.json();
  
  if (result.code === 200) {
    const sessionId = result.data;
    console.log('新会话 ID:', sessionId);
    
    // 保存当前会话 ID
    currentSessionId = sessionId;
    
    // 清空聊天界面
    clearChat();
    
    // 启用发送按钮
    document.getElementById('send-button').disabled = false;
    
    return sessionId;
  }
}

// 新建对话按钮点击事件
document.getElementById('new-chat-button').addEventListener('click', async () => {
  await createNewSession();
});

// 发送消息时使用当前会话 ID
async function sendMessage(message) {
  if (!currentSessionId) {
    // 如果没有会话 ID，先创建一个
    currentSessionId = await createNewSession();
  }
  
  const url = `/api/chat/stream/${currentSessionId}`;
  // ... 发送消息逻辑
}
```

**注意事项：**

- ✅ **后端生成**：sessionId 由后端生成，保证唯一性和安全性
- ✅ **无状态设计**：sessionId 使用 JWT 方式，无需存储到数据库或缓存
- ✅ **永久有效**：sessionId 永久有效，不会过期
- ✅ **用户绑定**：每个 sessionId 绑定到特定用户，其他用户无法使用
- ✅ **自动校验**：使用 sessionId 的接口会自动校验其有效性
- ✅ **安全控制**：只有后端生成的 sessionId 才能通过校验
- ⚠️ **格式说明**：sessionId 是 JWT 格式的字符串，包含用户 ID 和签名信息
- ⚠️ **重复使用**：同一个 sessionId 可以多次使用

**使用场景：**

1. **新建对话**：用户点击"新建对话"按钮时生成新的 sessionId
2. **创建会话**：前端在创建新会话前先获取 sessionId
3. **会话隔离**：每个会话使用独立的 sessionId，确保数据隔离
4. **权限控制**：通过 sessionId 校验防止用户访问其他用户的会话

### 4. 获取历史会话列表（支持分页）

获取当前用户的历史会话列表，包括会话 ID、标题、消息数量和时间信息。支持分页查询，避免一次性加载过多数据。

**接口地址：** `GET /api/chat/sessions`

**权限要求：** 已登录用户

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| page | Integer | 否 | 页码（从 1 开始），默认 1 |
| pageSize | Integer | 否 | 每页大小，默认 20，最大 100 |

**请求示例：**

```http
GET /api/chat/sessions?page=1&pageSize=20
Authorization: Bearer YOUR_ACCESS_TOKEN
```

**使用 curl:**

```bash
# 获取第 1 页，每页 20 条
curl -X GET "http://localhost:8080/api/chat/sessions?page=1&pageSize=20" \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"

# 获取第 2 页，每页 10 条
curl -X GET "http://localhost:8080/api/chat/sessions?page=2&pageSize=10" \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "page": 1,
    "pageSize": 20,
    "total": 45,
    "totalPages": 3,
    "data": [
      {
        "sessionId": "session-001",
        "title": "你好，我想了解Java",
        "messageCount": 10,
        "updatedAt": "2026-01-08T10:30:00",
        "createdAt": "2026-01-08T09:00:00"
      },
      {
        "sessionId": "session-002",
        "title": "介绍一下Python...",
        "messageCount": 8,
        "updatedAt": "2026-01-08T11:00:00",
        "createdAt": "2026-01-08T10:00:00"
      },
      {
        "sessionId": null,
        "title": "默认会话",
        "messageCount": 5,
        "updatedAt": "2026-01-08T08:30:00",
        "createdAt": "2026-01-08T08:00:00"
      }
    ]
  }
}
```

**响应字段说明：**

**分页信息：**

| 字段名 | 类型 | 说明 |
|--------|------|------|
| page | Integer | 当前页码（从 1 开始） |
| pageSize | Integer | 每页大小 |
| total | Long | 总记录数 |
| totalPages | Integer | 总页数 |
| data | Array | 会话列表数据 |

**会话信息：**

| 字段名 | 类型 | 说明 |
|--------|------|------|
| sessionId | String | 会话 ID，null 表示默认会话 |
| title | String | 会话标题，从第一条用户消息提取，超过 50 字符自动截断 |
| messageCount | Integer | 当前会话的消息数量（最多 10 条） |
| updatedAt | LocalDateTime | 会话最后更新时间 |
| createdAt | LocalDateTime | 会话创建时间 |

**JavaScript 使用示例：**

```javascript
let currentPage = 1;
let pageSize = 20;

// 获取会话列表（分页）
async function getSessions(page = 1, pageSize = 20) {
  const response = await fetch(`/api/chat/sessions?page=${page}&pageSize=${pageSize}`, {
    method: 'GET',
    headers: {
      'Authorization': `Bearer ${accessToken}`
    }
  });

  const result = await response.json();

  if (result.code === 200) {
    // 显示会话列表
    displaySessions(result.data);
    // 更新分页信息
    updatePagination(result.data);
  }
}

// 显示会话列表
function displaySessions(pageResponse) {
  const container = document.getElementById('sessions-container');
  container.innerHTML = '';

  pageResponse.data.forEach(session => {
    const sessionItem = document.createElement('div');
    sessionItem.className = 'session-item';
    sessionItem.innerHTML = `
      <h3>${session.title}</h3>
      <p>消息数: ${session.messageCount}</p>
      <p>更新时间: ${new Date(session.updatedAt).toLocaleString()}</p>
      <button onclick="continueChat('${session.sessionId}')">继续对话</button>
      <button onclick="deleteSession('${session.sessionId}')">删除会话</button>
    `;
    container.appendChild(sessionItem);
  });
}

// 更新分页控件
function updatePagination(pageResponse) {
  const { page, pageSize, total, totalPages } = pageResponse;

  // 显示分页信息
  document.getElementById('pagination-info').textContent =
    `第 ${page} / ${totalPages} 页，共 ${total} 条记录`;

  // 更新分页按钮状态
  document.getElementById('prev-page').disabled = page <= 1;
  document.getElementById('next-page').disabled = page >= totalPages;

  currentPage = page;
}

// 上一页
function goToPrevPage() {
  if (currentPage > 1) {
    getSessions(currentPage - 1, pageSize);
  }
}

// 下一页
function goToNextPage() {
  getSessions(currentPage + 1, pageSize);
}

// 跳转到指定页
function goToPage(page) {
  getSessions(page, pageSize);
}

// 继续对话
function continueChat(sessionId) {
  if (sessionId) {
    // 使用 sessionId 继续对话（多会话模式）
    startChat(`/api/chat/stream/${sessionId}`);
  } else {
    // 使用默认会话（单会话模式）
    startChat('/api/chat/stream');
  }
}

// 删除会话
async function deleteSession(sessionId) {
  const url = sessionId 
    ? `/api/chat/memory/${sessionId}`
    : '/api/chat/memory';
    
  const response = await fetch(url, {
    method: 'DELETE',
    headers: {
      'Authorization': `Bearer ${accessToken}`
    }
  });
  
  const result = await response.json();
  
  if (result.code === 200) {
    alert(result.message);
    getSessions(); // 重新获取会话列表
  }
}
```

**特性说明：**

- ✅ **分页查询**：支持分页查询，避免一次性加载过多数据
- ✅ **参数校验**：自动校验分页参数，page 必须 ≥ 1，pageSize 范围 1-100
- ✅ **权限控制**：只有登录用户可以查看自己的会话
- ✅ **标题提取**：自动提取第一条用户消息作为标题
- ✅ **标题截断**：标题超过 50 字符自动截断并添加 "..."
- ✅ **默认标题**：如果没有用户消息，使用 sessionId 或 "默认会话"
- ✅ **排序**：按更新时间降序排列（最新会话在前）
- ✅ **消息统计**：显示每个会话的消息数量
- ✅ **时间信息**：包含创建时间和更新时间
- ✅ **分页信息**：返回总记录数、总页数等分页信息

### 5. 获取指定会话的历史聊天记录

获取指定会话的完整历史聊天记录，包括用户消息和 AI 回复。

**接口地址：** `GET /api/chat/sessions/{sessionId}`

**权限要求：** 已登录用户

**路径参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| sessionId | String | 否 | 会话 ID，不提供则获取默认会话 |

**请求示例：**

```http
GET /api/chat/sessions/session-001
Authorization: Bearer YOUR_ACCESS_TOKEN
```

**获取默认会话：**

```http
GET /api/chat/sessions
Authorization: Bearer YOUR_ACCESS_TOKEN
```

**使用 curl:**

```bash
# 获取指定会话
curl -X GET http://localhost:8080/api/chat/sessions/session-001 \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"

# 获取默认会话
curl -X GET http://localhost:8080/api/chat/sessions \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**响应示例：**

```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "type": "USER",
      "content": "你好，我想了解Java",
      "index": 0
    },
    {
      "type": "AI",
      "content": "你好！Java 是一种广泛使用的编程语言，具有跨平台、面向对象、安全性高等特点。Java 由 Sun 公司（现 Oracle）于 1995 年发布，是目前企业级应用开发的主流语言之一。",
      "index": 1
    },
    {
      "type": "USER",
      "content": "Java 有哪些主要特点？",
      "index": 2
    },
    {
      "type": "AI",
      "content": "Java 的主要特点包括：\n1. 跨平台性：一次编写，到处运行\n2. 面向对象：支持封装、继承、多态\n3. 自动内存管理：垃圾回收机制\n4. 多线程支持：内置并发编程能力\n5. 安全性：内置安全机制",
      "index": 3
    }
  ]
}
```

**响应字段说明：**

| 字段名 | 类型 | 说明 |
|--------|------|------|
| type | String | 消息类型，"USER" 表示用户消息，"AI" 表示 AI 回复 |
| content | String | 消息内容 |
| index | Integer | 消息在会话中的索引（从 0 开始） |

**JavaScript 使用示例：**

```javascript
// 获取指定会话的历史记录
async function getSessionHistory(sessionId) {
  const url = sessionId 
    ? `/api/chat/sessions/${sessionId}`
    : '/api/chat/sessions';
    
  const response = await fetch(url, {
    method: 'GET',
    headers: {
      'Authorization': `Bearer ${accessToken}`
    }
  });
  
  const result = await response.json();
  
  if (result.code === 200) {
    // 显示历史消息
    displayHistory(result.data);
  }
}

// 显示历史消息
function displayHistory(messages) {
  const container = document.getElementById('chat-container');
  container.innerHTML = '';
  
  messages.forEach(message => {
    const messageDiv = document.createElement('div');
    messageDiv.className = `message message-${message.type.toLowerCase()}`;
    
    const content = document.createElement('p');
    content.textContent = message.content;
    
    const meta = document.createElement('span');
    meta.className = 'message-meta';
    meta.textContent = message.type === 'USER' ? '用户' : 'AI';
    
    messageDiv.appendChild(content);
    messageDiv.appendChild(meta);
    container.appendChild(messageDiv);
  });
}

// 从会话列表中选择会话并查看历史
async function selectSession(sessionId) {
  // 获取历史记录
  await getSessionHistory(sessionId);
  
  // 设置当前会话 ID
  currentSessionId = sessionId;
  
  // 启用发送按钮
  document.getElementById('send-button').disabled = false;
}

// 用户点击会话列表项
document.querySelectorAll('.session-item').forEach(item => {
  item.addEventListener('click', () => {
    const sessionId = item.dataset.sessionId;
    selectSession(sessionId);
  });
});
```

**注意事项：**

- ✅ **权限控制**：只能查看自己的会话记录
- ✅ **消息顺序**：按照时间顺序返回，index 表示在会话中的位置
- ✅ **消息类型**：区分用户消息（USER）和 AI 回复（AI）
- ✅ **空会话处理**：如果会话不存在或无消息，返回空数组
- ⚠️ **记忆窗口**：返回的消息数量受记忆窗口限制（默认 10 条）
- ⚠️ **默认会话**：不提供 sessionId 时，获取默认会话（单会话模式）的历史记录

**使用场景：**

1. **查看历史对话**：用户从会话列表中选择会话，查看完整的对话历史
2. **继续对话**：查看历史记录后，继续在该会话中进行对话
3. **内容回顾**：回顾之前的对话内容，了解讨论的主题
4. **复制内容**：用户可以复制历史消息中的有用信息

### 6. 清空会话消息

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

### 7. 删除指定会话记忆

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

### 8. 删除默认会话记忆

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

### 9. 取消流式输出

取消正在进行的流式对话输出，节省 token 消耗。

**接口地址：** `POST /api/chat/cancel/{streamId}`

**权限要求：** 已登录用户

**路径参数：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| streamId | String | 是 | 流式输出 ID（由服务端生成，格式为 `userId:sessionId:timestamp` 或 `userId:timestamp`） |

**请求示例：**

```http
POST /api/chat/cancel/12345:session-001:1704700800000
Authorization: Bearer YOUR_ACCESS_TOKEN
```

**使用 curl:**

```bash
curl -X POST http://localhost:8080/api/chat/cancel/12345:session-001:1704700800000 \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

**响应示例：**

成功取消：
```json
{
  "code": 200,
  "message": "取消请求已发送",
  "data": null
}
```

流式输出不存在：
```json
{
  "code": 200,
  "message": "未找到对应的流式输出",
  "data": null
}
```

无权取消：
```json
{
  "code": 200,
  "message": "无权取消该流式输出",
  "data": null
}
```

**JavaScript 使用示例：**

```javascript
let currentStreamId = null;

// 开始流式对话
function startChat(sessionId) {
  const url = sessionId 
    ? `/api/chat/stream/${sessionId}`
    : '/api/chat/stream';
    
  const eventSource = new EventSource(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${accessToken}`
    },
    body: JSON.stringify({ message: userMessage })
  });
  
  // 保存 streamId（需要从响应头或其他方式获取）
  // 这里假设从某个地方获取到了 streamId
  currentStreamId = getCurrentStreamId();
  
  eventSource.addEventListener('message', (event) => {
    console.log('收到消息:', event.data);
    appendToChat(event.data);
  });
  
  eventSource.addEventListener('done', (event) => {
    console.log('对话完成');
    eventSource.close();
    currentStreamId = null;
  });
  
  eventSource.addEventListener('error', (event) => {
    console.error('发生错误:', event.data);
    eventSource.close();
    currentStreamId = null;
  });
}

// 取消流式输出
async function cancelStream() {
  if (!currentStreamId) {
    console.warn('没有正在进行的流式输出');
    return;
  }
  
  const response = await fetch(`/api/chat/cancel/${currentStreamId}`, {
    method: 'POST',
    headers: {
      'Authorization': `Bearer ${accessToken}`
    }
  });
  
  const result = await response.json();
  
  if (result.code === 200) {
    console.log('取消请求已发送');
    // 关闭 EventSource 连接
    eventSource.close();
    currentStreamId = null;
  }
}

// 取消按钮点击事件
document.getElementById('cancel-button').addEventListener('click', cancelStream);
```

**注意事项：**

- ✅ **权限验证**：只能取消属于当前用户的流式输出
- ✅ **即时响应**：取消请求会立即发送，AI 输出会在下一个 token 处停止
- ✅ **消息保存**：取消后，已发送的用户消息会被保存，但 AI 的响应不会保存
- ✅ **资源清理**：取消后会自动清理相关资源（TokenStream、取消标志等）
- ⚠️ **StreamId 获取**：streamId 由服务端生成，需要从流式对话的响应中获取
- ⚠️ **网络延迟**：由于网络延迟，可能需要短暂时间才能完全停止 AI 输出

**使用场景：**

1. **用户主动停止**：用户点击"停止生成"按钮
2. **内容不符合预期**：用户发现 AI 输出不符合预期，及时停止
3. **节省 token**：避免不必要的 token 消耗
4. **快速切换话题**：用户想快速开始新的对话

### SessionId 校验机制

为了确保会话安全，系统实现了 sessionId 校验机制。所有使用 sessionId 的接口都会自动校验其有效性。

#### 校验规则

1. **后端生成**：sessionId 必须由后端通过 `POST /api/chat/session-id` 接口生成
2. **用户绑定**：每个 sessionId 绑定到特定用户，其他用户无法使用
3. **永久有效**：sessionId 永久有效，不会过期
4. **自动校验**：以下接口会自动校验 sessionId：
   - `POST /api/chat/stream/{sessionId}` - 多会话流式对话
   - `GET /api/chat/sessions/{sessionId}` - 获取指定会话历史
   - `DELETE /api/chat/memory/{sessionId}` - 删除指定会话记忆

#### 校验流程

```
前端请求 → 拦截器提取 sessionId → 验证 JWT 签名 → 验证用户 ID 匹配 → 放行/拒绝
```

#### 技术实现

- **格式**：JWT (JSON Web Token)
- **签名算法**：HS256
- **包含信息**：
  - `sub` (subject): 用户 ID
  - `type`: 标识为 session 类型
  - `uuid`: 唯一标识符

#### 错误响应

**无效的 sessionId：**
```json
{
  "code": 403,
  "message": "无效的会话 ID",
  "data": null
}
```

**未登录：**
```json
{
  "code": 401,
  "message": "未登录",
  "data": null
}
```

#### 使用建议

1. **新建对话时**：先调用 `POST /api/chat/session-id` 生成新的 sessionId
2. **存储 sessionId**：前端保存当前会话的 sessionId，避免重复生成
3. **无效处理**：如果收到 403 错误，提示用户重新创建会话
4. **无需删除**：sessionId 永久有效，删除会话时无需清理

#### 安全特性

| 特性 | 说明 |
|------|------|
| ✅ **防伪造**：前端无法伪造有效的 sessionId（需要密钥签名） |
| ✅ **防跨用户**：用户 A 无法使用用户 B 的 sessionId（用户 ID 不匹配） |
| ✅ **无状态**：无需存储到数据库或缓存，降低系统复杂度 |
| ✅ **永久有效**：sessionId 不会过期，可长期使用 |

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