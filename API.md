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

**请求头：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| Authorization | String | 是 | Bearer Token，值为 Refresh Token |

**请求示例：**

```http
POST /api/auth/refresh
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

**响应示例：**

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

**请求头：**

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| Authorization | String | 是 | Bearer Token，值为 Refresh Token |

**请求示例：**

```http
POST /api/auth/logout
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

**响应示例：**

```json
{
  "code": 200,
  "message": "登出成功",
  "data": null
}
```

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