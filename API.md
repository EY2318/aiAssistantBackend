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
| 403 | 禁止访问 |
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