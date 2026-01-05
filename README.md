# AI Assistant Backend

基于 Spring Boot 的 AI 助手后端服务，提供智能对话和数据处理功能。

## 部署指南

### PostgreSQL 数据库部署（带 pgvector 插件）

#### 1. 创建持久化存储卷
```bash
docker volume create pgvector_data
```

#### 2. 拉取镜像
```bash
docker pull pgvector/pgvector:pg14
```

#### 3. 运行容器
```bash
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

### Redis 部署

#### 1. 创建持久化存储卷
```bash
docker volume create redis-data
```

#### 2. 拉取镜像
```bash
docker pull redis:7
```

#### 3. 启动容器
```bash
docker run -d \
  --name my-redis \
  -p 36379:6379 \
  -v redis-data:/data \
  redis:7 \
  redis-server --appendonly yes
```

## 快速开始

1. 确保 PostgreSQL 和 Redis 服务已启动
2. 执行数据库初始化脚本：`src/main/resources/sql/user_tables.sql`
3. 配置 `application-local.yml` 中的数据库和 Redis 连接参数
4. 运行应用程序：`./mvnw spring-boot:run`

详细 API 文档请参考 [API.md](API.md)

## 技术栈

- Java 21
- Spring Boot 3.5.9
- Spring Security
- MyBatis 3.0.5
- PostgreSQL 14 with pgvector
- Redis 7
- JWT (jjwt 0.12.3)
- Maven