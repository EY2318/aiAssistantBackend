# RAG（检索增强生成）完整流程详解

> 本文档从接口到底层逻辑，详细讲解项目中 RAG 的完整工作流程。

---

## 📖 什么是 RAG？

RAG（Retrieval-Augmented Generation，检索增强生成）是一种将**信息检索**与**大语言模型生成**相结合的技术。核心思想是：

1. 用户提问时，先从知识库中**检索**与问题相关的文档片段
2. 将检索到的文档片段作为**上下文**，与用户问题一起发送给大模型
3. 大模型基于上下文**生成**更准确、更有依据的回答

```
用户问题 ──→ 向量化 ──→ 向量检索 ──→ 获取相关文档 ──→ 拼接上下文 ──→ LLM 生成回答
```

---

## 🏗️ 整体架构

本项目 RAG 系统由以下核心模块组成：

```
┌─────────────────────────────────────────────────────────────────────┐
│                          RAG 系统架构                                │
├─────────────────────────────────────────────────────────────────────┤
│                                                                     │
│  ┌─────────────┐    ┌──────────────────┐    ┌──────────────────┐   │
│  │ 文档写入链路  │    │   向量存储层      │    │  文档检索链路     │   │
│  │             │    │                  │    │                  │   │
│  │ Controller  │    │  PgVector        │    │  用户提问         │   │
│  │     ↓       │    │  EmbeddingStore  │    │     ↓            │   │
│  │ Service     │    │       ↑          │    │  ContentRetriever│   │
│  │     ↓       │    │       │          │    │     ↓            │   │
│  │ Ingestor    │───→│  EmbeddingModel  │←──│  EmbeddingModel  │   │
│  │ (切割+向量化)│    │  (text-embedding)│    │  (问题向量化)     │   │
│  └─────────────┘    └──────────────────┘    └──────────────────┘   │
│                                                   ↓                │
│                                          ┌──────────────────┐      │
│                                          │  AI Service      │      │
│                                          │  (上下文+问题→LLM)│      │
│                                          └──────────────────┘      │
└─────────────────────────────────────────────────────────────────────┘
```

---

## 📂 涉及的核心类

| 层级 | 类名 | 职责 |
|------|------|------|
| 配置层 | `EmbeddingStoreForPgVector` | 配置 PgVector 向量数据库连接 |
| 配置层 | `RagConfig` | 配置文档摄取器和内容检索器 |
| 配置层 | `RagConfig.RagDocumentProperties` | RAG 参数配置（切割大小、重叠、检索数量等） |
| 服务层 | `DocumentIngestionService` | 文档摄取服务（文件保存+向量化） |
| 服务层 | `DocumentIngestionService.FileStorageConfig` | 文件存储路径配置 |
| 控制器 | `DocumentController` | 文档上传/查询/下载/删除接口 |
| 控制器 | `ChatController` | 聊天对话接口（触发 RAG 检索） |
| AI服务层 | `AiCodeHelperServiceFactory` | 组装 AI 服务（模型+记忆+检索器） |
| AI服务层 | `AiCodeHelperService` | AI 对话接口（内含 RAG 检索） |

---

## 🔵 Part 1：文档写入链路（Ingestion）

### 1.1 流程总览

```
用户上传文件
     │
     ▼
DocumentController.uploadDocument()
     │
     ▼
DocumentIngestionService.ingestDocument()
     │
     ├── ① 获取当前用户 ID（SecurityContext）
     ├── ② 生成唯一 documentId（UUID）
     ├── ③ 保存文件到磁盘（./uploads/users/{userId}/ 或 ./uploads/global/）
     ├── ④ 读取文件内容，创建 Document 对象
     ├── ⑤ 注入元数据（document_id, file_name, user_id, is_global）
     ├── ⑥ EmbeddingStoreIngestor.ingest() — 切割 + 向量化 + 存储
     │       ├── DocumentTransformer（确保元数据传递）
     │       ├── DocumentSplitter（按段落切割）
     │       ├── TextSegmentTransformer（添加文件名前缀 + 传递元数据）
     │       ├── EmbeddingModel（文本→向量，text-embedding-v4）
     │       └── EmbeddingStore（写入 PgVector）
     └── ⑦ 保存文档记录到 document_records 表
```

### 1.2 接口入口 — DocumentController

用户通过以下接口上传文档：

| 接口 | 方法 | 说明 | 权限 |
|------|------|------|------|
| `POST /api/documents/upload` | 上传单个私有文档 | 支持 TXT/MD/PDF，限制 10MB | 认证用户 |
| `POST /api/documents/upload/batch` | 批量上传私有文档 | 最多 10 个文件 | 认证用户 |
| `POST /api/documents/upload/text` | 上传文本内容 | 直接提交文本 | 认证用户 |
| `POST /api/documents/upload/global` | 上传全局文档 | 所有用户可见 | 仅管理员 |

以单文件上传为例，`DocumentController.uploadDocument()` 的处理逻辑：

```java
@PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public ApiResponse<String> uploadDocument(@RequestParam("file") MultipartFile file) {
    // 1. 验证文件非空
    // 2. 验证文件大小 ≤ 10MB
    // 3. 验证文件类型（TXT / Markdown / PDF）
    // 4. 调用 DocumentIngestionService 处理
    int count = documentIngestionService.ingestDocument(file, false);
    return ApiResponse.success("文档上传成功，共处理 " + count + " 个文件", ...);
}
```

### 1.3 文档摄取服务 — DocumentIngestionService

`ingestDocument(MultipartFile file, boolean isGlobal)` 的详细步骤：

#### 步骤 ① 获取当前用户 ID

```java
Long userId = getCurrentUserId();
// 从 SecurityContextHolder 获取认证信息中的 principal（即 userId）
```

#### 步骤 ② 生成唯一文档 ID

```java
String documentId = UUID.randomUUID().toString();
// 例如：ada42350-04b4-4874-903b-4379f0866812
// 用途：向量数据库中的元数据标识，后续删除时用于定位向量数据
String uniqueFileName = generateUniqueFileName(originalFileName, documentId);
// 例如：ada42350-04b4-4874-903b-4379f0866812.pdf
```

#### 步骤 ③ 保存文件到磁盘

```java
Path targetDir;
if (isGlobal) {
    targetDir = fileStorageConfig.getGlobalDirPath();   // ./uploads/global/
} else {
    targetDir = fileStorageConfig.getUserDirPath(userId); // ./uploads/users/{userId}/
}
ensureDirectoryExists(targetDir);
Path targetPath = targetDir.resolve(uniqueFileName);
Files.write(targetPath, file.getBytes());
```

文件存储路径结构：
```
uploads/
├── users/
│   ├── 3/                          ← 用户 ID=3 的私有文档
│   │   └── ada42350-...-6812.pdf   ← UUID 命名避免冲突
│   └── 5/
│       └── bcf56789-...-1234.txt
└── global/                          ← 全局文档（所有用户可见）
    └── def90123-...-5678.md
```

#### 步骤 ④ 创建 Document 对象并注入元数据

```java
String content = new String(file.getBytes(), StandardCharsets.UTF_8);
Document document = Document.from(content);

// 注入元数据 — 这是 RAG 用户隔离的关键！
document.metadata().put("document_id", documentId);          // 文档唯一标识
document.metadata().put("file_name", originalFileName);       // 原始文件名
document.metadata().put("user_id", String.valueOf(userId));   // 所属用户 ID
document.metadata().put("is_global", String.valueOf(isGlobal)); // 是否全局文档
```

**元数据的作用**：

| 元数据字段 | 写入时机 | 作用 |
|-----------|---------|------|
| `document_id` | 文档上传时生成 | 删除文档时定位向量数据 |
| `file_name` | 文档上传时记录 | 检索时附加在文本前，提高检索质量 |
| `user_id` | 从 SecurityContext 获取 | 检索时过滤：只检索当前用户的文档 |
| `is_global` | 由上传接口决定 | 检索时过滤：全局文档对所有用户可见 |

#### 步骤 ⑤⑥ EmbeddingStoreIngestor 处理流水线

```java
embeddingStoreIngestor.ingest(document);
```

这一行代码触发了 LangChain4j 的完整摄取流水线，由 `RagConfig` 配置：

```
Document
   │
   ▼
┌─────────────────────┐
│ DocumentTransformer │  确保元数据（document_id）传递
└─────────┬───────────┘
          │
          ▼
┌─────────────────────┐
│ DocumentSplitter    │  按段落切割文档
│ (ByParagraph)       │  maxChunkSize=1000, overlap=200
└─────────┬───────────┘
          │
          ▼  生成多个 TextSegment
┌─────────────────────┐
│ TextSegmentTransformer │  1. 传递 document_id 到每个段
│                       │  2. 在文本前添加 file_name 提高检索质量
└─────────┬───────────┘
          │
          ▼
┌─────────────────────┐
│ EmbeddingModel      │  文本 → 向量
│ (text-embedding-v4) │  每个段独立向量化
└─────────┬───────────┘
          │
          ▼
┌─────────────────────┐
│ EmbeddingStore      │  向量 + 元数据 → PgVector
│ (PgVectorStore)     │  写入 my_embeddings 表
└─────────────────────┘
```

**DocumentSplitter（文档切割器）**：

```java
DocumentSplitter splitter = new DocumentByParagraphSplitter(
    ragDocumentProperties.getMaxChunkSize(),  // 1000 字符
    ragDocumentProperties.getChunkOverlap()   // 200 字符重叠
);
```

- 按段落切割文档，每个片段最大 1000 字符
- 相邻片段有 200 字符重叠，避免语义断裂
- 例如一篇 3000 字的文档，可能被切成 4-5 个 TextSegment

**TextSegmentTransformer（文本段转换器）**：

```java
.textSegmentTransformer(textSegment -> {
    // 1. 传递 document_id 到每个文本段的元数据
    var metadata = textSegment.metadata().copy();
    metadata.put("document_id", documentId);

    // 2. 在文本前添加文件名，提高检索质量
    //    例如："项目需求文档.md
这是文档的实际内容..."
    String text = fileName + "\n" + textSegment.text();
    return TextSegment.from(text, metadata);
})
```

**EmbeddingModel（向量化模型）**：

配置使用阿里通义千问的 `text-embedding-v4` 模型：

```yaml
langchain4j:
  community:
    dashscope:
      embedding-model:
        api-key: <API-KEY>
        model-name: text-embedding-v4
```

每个 TextSegment 的文本内容被发送到 Embedding API，返回一个高维向量（如 1024 维），表示文本的语义信息。

**EmbeddingStore（向量存储）**：

```java
PgVectorEmbeddingStore.builder()
    .host("ey2318-VMware-Virtual-Platform")
    .port(35432)
    .database("ey2318")
    .table("my_embeddings")
    .dimension(embeddingModel.dimension())  // 向量维度，由模型决定
    .build();
```

写入 PgVector 的 `my_embeddings` 表，每条记录包含：
- `embedding`：向量数据（float[]）
- `text`：原始文本
- `metadata`：JSON 格式的元数据（user_id, document_id, file_name, is_global）

#### 步骤 ⑦ 保存文档记录

```java
DocumentRecord record = DocumentRecord.builder()
    .userId(userId)
    .fileName(originalFileName)
    .filePath(targetPath.toString())
    .fileSize(file.getSize())
    .fileType(file.getContentType())
    .isGlobal(isGlobal)
    .documentId(documentId)       // 关联向量数据库中的数据
    .status(1)                    // 1: 正常
    .build();
documentRecordMapper.insert(record);
```

`document_records` 表保存文档的元信息，`documentId` 字段是关联向量数据库中数据的桥梁。

---

## 🟢 Part 2：文档检索链路（Retrieval）

### 2.1 流程总览

```
用户发送聊天消息
     │
     ▼
ChatController.streamChat()
     │
     ▼
AiCodeHelperService.chat(memoryId, message)
     │
     ▼
LangChain4j AiServices 内部 RAG 流程
     │
     ├── ① 用户消息 → EmbeddingModel → 查询向量
     ├── ② ContentRetriever 检索相关文档
     │       ├── dynamicFilter 获取当前用户 ID
     │       ├── 构建 OR 过滤器（user_id=当前用户 OR is_global=true）
     │       ├── PgVector 向量相似度搜索（余弦相似度）
     │       ├── 过滤低于 minScore（0.75）的结果
     │       └── 返回最多 maxResults（5）条相关文档
     ├── ③ 拼接上下文：相关文档 + 用户问题
     ├── ④ 会话记忆：加载历史消息
     └── ⑤ 发送给 LLM（Qwen）生成回答
```

### 2.2 接口入口 — ChatController

```java
@PostMapping(value = "/stream", consumes = MediaType.APPLICATION_JSON_VALUE)
public SseEmitter streamChat(
    @RequestBody String message,
    @RequestParam(required = false) String model,
    @RequestParam(required = false, defaultValue = "true") Boolean enableSearch) {

    Long userId = getCurrentUserId();
    AiCodeHelperService aiCodeHelperService = getAiService(model, enableSearch);
    String memoryId = String.valueOf(userId);

    // 调用 AI 服务，RAG 检索在内部自动触发
    TokenStream tokenStream = aiCodeHelperService.chat(memoryId, message);
    // ... SSE 流式响应处理
}
```

### 2.3 AI 服务组装 — AiCodeHelperServiceFactory

RAG 检索器在 AI 服务创建时被注入：

```java
AiCodeHelperService aiService = AiServices.builder(AiCodeHelperService.class)
    .streamingChatModel(streamingModel)       // ① 大语言模型
    .chatMemoryProvider(memoryId -> ...)       // ② 会话记忆
    .contentRetriever(contentRetriever)        // ③ RAG 内容检索器 ← 关键！
    .build();
```

当调用 `aiCodeHelperService.chat(memoryId, message)` 时，LangChain4j 的 AiServices 框架会自动执行 RAG 流程：

1. 使用 `contentRetriever` 检索相关文档
2. 将检索结果作为上下文注入到发送给 LLM 的消息中
3. 结合会话记忆中的历史消息
4. 发送给大模型生成回答

### 2.4 内容检索器 — ContentRetriever

由 `RagConfig.contentRetriever()` 创建，是 RAG 检索的核心：

```java
@Bean
public ContentRetriever contentRetriever() {
    return EmbeddingStoreContentRetriever.builder()
        .embeddingModel(embeddingModel)           // 向量化模型
        .embeddingStore(embeddingStoreForPgVector) // PgVector 向量库
        .maxResults(5)                            // 最多返回 5 条
        .minScore(0.75)                           // 最低相似度 0.75
        .dynamicFilter(query -> {                 // 动态用户过滤 ← 用户隔离关键！
            String userId = getCurrentUserId();
            return new Or(
                new IsEqualTo("user_id", userId),      // 当前用户的私有文档
                new IsEqualTo("is_global", true)        // 或全局文档
            );
        })
        .build();
}
```

#### 检索详细流程

```
用户消息："项目的部署流程是什么？"
     │
     ▼
① EmbeddingModel.embed("项目的部署流程是什么？")
     │  → 查询向量 [0.023, -0.015, 0.078, ...]
     │
     ▼
② dynamicFilter 执行
     │  → 从 SecurityContextHolder 获取当前用户 ID（如 "3"）
     │  → 构建过滤器：user_id = "3" OR is_global = true
     │
     ▼
③ PgVector 相似度搜索
     │  SQL 等效：
     │  SELECT text, metadata, 1 - (embedding <=> query_vector) AS score
     │  FROM my_embeddings
     │  WHERE (metadata->>'user_id' = '3' OR metadata->>'is_global' = 'true')
     │  ORDER BY embedding <=> query_vector
     │  LIMIT 5;
     │
     ▼
④ 过滤低分结果
     │  → 丢弃 score < 0.75 的结果
     │
     ▼
⑤ 返回最多 5 条相关文档片段
     │  Content{ text="部署文档.md
1. 安装 Docker...", score=0.89 }
     │  Content{ text="运维手册.md
部署步骤如下...", score=0.82 }
     │  ...
```

#### 用户隔离机制

```
用户 A（userId=3）提问：
  检索范围 = user_id="3" 的文档 + is_global=true 的全局文档
  ✅ 能看到：自己上传的私有文档 + 管理员上传的全局文档
  ❌ 看不到：用户 B 的私有文档

用户 B（userId=5）提问：
  检索范围 = user_id="5" 的文档 + is_global=true 的全局文档
  ✅ 能看到：自己上传的私有文档 + 管理员上传的全局文档
  ❌ 看不到：用户 A 的私有文档

管理员上传全局文档：
  is_global = true → 所有用户都能检索到
```

### 2.5 上下文拼接与 LLM 生成

LangChain4j 框架自动将检索到的文档片段拼接到发送给 LLM 的提示词中，等效于：

```
系统提示词（如有）

以下是从知识库中检索到的相关信息：
---
[文档1] 部署文档.md
1. 安装 Docker...
---
[文档2] 运维手册.md
部署步骤如下...
---

用户问题：项目的部署流程是什么？

历史对话：
User: 你好
AI: 你好！有什么可以帮助你的？
```

LLM 基于这些上下文生成回答，确保回答有据可依。

---

## 🔴 Part 3：文档删除链路

### 3.1 流程总览

```
用户删除文档
     │
     ▼
DocumentController.deleteDocument(id)
     │
     ├── ① 权限检查：只能删除自己的文档
     ├── ② 从向量数据库删除嵌入数据（按 document_id 过滤）
     ├── ③ 从磁盘删除文件
     └── ④ 软删除文档记录（status: 1 → 0）
```

### 3.2 向量数据删除

```java
// 使用 document_id 元数据过滤，精确删除该文档的所有向量数据
IsEqualTo filter = new IsEqualTo("document_id", document.getDocumentId());
embeddingStore.removeAll(filter);
```

SQL 等效：
```sql
DELETE FROM my_embeddings
WHERE metadata->>'document_id' = 'ada42350-04b4-4874-903b-4379f0866812';
```

一条文档可能被切成多个 TextSegment，每个段对应一条向量记录，但它们共享同一个 `document_id`，因此可以一次性全部删除。

---

## 🟡 Part 4：配置参数详解

### 4.1 RAG 文档配置（application.yml）

```yaml
rag:
  document:
    max-chunk-size: 1000    # 文档切割最大字符数
    chunk-overlap: 200      # 相邻片段重叠字符数
    max-results: 5          # 检索最多返回的结果数
    min-score: 0.75         # 检索最低相似度分数（0-1）
```

| 参数 | 默认值 | 说明 | 调优建议 |
|------|--------|------|---------|
| `max-chunk-size` | 1000 | 每个文本片段的最大字符数 | 太小→语义不完整；太大→检索不精确 |
| `chunk-overlap` | 200 | 相邻片段的重叠字符数 | 避免关键信息被切割在片段边界 |
| `max-results` | 5 | 每次检索返回的最大文档数 | 越多上下文越丰富，但 Token 消耗越大 |
| `min-score` | 0.75 | 最低相似度阈值 | 太低→引入噪声；太高→可能遗漏相关文档 |

### 4.2 向量数据库配置

```yaml
pgvector:
  host: ey2318-VMware-Virtual-Platform
  port: 35432
  database: ey2318
  user: ey2318
  password: ******
  table: my_embeddings
```

### 4.3 嵌入模型配置

```yaml
langchain4j:
  community:
    dashscope:
      embedding-model:
        api-key: <API-KEY>
        model-name: text-embedding-v4
```

使用阿里通义千问的 `text-embedding-v4` 模型，将文本转换为高维向量表示。

### 4.4 文件存储配置

```yaml
file:
  storage:
    root-path: ./uploads
    user-dir: users
    global-dir: global
```

---

## 🔄 Part 5：完整数据流图

### 写入流程（文档上传）

```
┌──────────┐    ┌──────────────┐    ┌──────────────────┐    ┌──────────┐
│  用户     │    │  Controller  │    │  Service         │    │  磁盘    │
│  上传文件 │───→│  验证+转发   │───→│  保存文件        │───→│  文件存储 │
│          │    │              │    │                  │    │          │
└──────────┘    └──────────────┘    │  创建 Document   │    └──────────┘
                                    │  注入元数据       │
                                    │       │          │
                                    │       ▼          │
                                    │  Ingestor        │    ┌──────────┐
                                    │  切割+向量化     │───→│  PgVector│
                                    │                  │    │  向量存储 │
                                    │       │          │    └──────────┘
                                    │       ▼          │
                                    │  保存文档记录    │    ┌──────────┐
                                    │                  │───→│ PostgreSQL│
                                    └──────────────────┘    │  关系表   │
                                                            └──────────┘
```

### 检索流程（聊天对话）

```
┌──────────┐    ┌──────────────┐    ┌──────────────────┐
│  用户     │    │  Controller  │    │  AI Service      │
│  发送消息 │───→│  获取用户ID   │───→│  chat() 调用     │
│          │    │  获取AI服务   │    │       │          │
└──────────┘    └──────────────┘    │       ▼          │
                                    │  RAG 自动触发     │
                                    │       │          │
                                    │  ┌────▼─────┐    │
                                    │  │ 问题向量化│    │    ┌──────────┐
                                    │  └────┬─────┘    │    │ Embedding│
                                    │       │          │    │  Model   │
                                    │  ┌────▼─────┐    │←──→│ (向量化) │
                                    │  │ 向量检索  │    │    └──────────┘
                                    │  └────┬─────┘    │
                                    │       │          │    ┌──────────┐
                                    │       │          │    │  PgVector│
                                    │       └──────────┼───→│  向量库  │
                                    │       ┌──────────┼───→│ (检索)   │
                                    │       │          │    └──────────┘
                                    │  ┌────▼─────┐    │
                                    │  │ 过滤+排序 │    │
                                    │  │ 用户隔离  │    │
                                    │  │ 分数过滤  │    │
                                    │  └────┬─────┘    │
                                    │       │          │
                                    │  ┌────▼─────┐    │    ┌──────────┐
                                    │  │ 上下文拼接│    │    │   Qwen   │
                                    │  │ 文档+问题 │───┼───→│  LLM     │
                                    │  │ +历史消息 │    │    │ (生成)   │
                                    │  └──────────┘    │    └──────────┘
                                    └──────────────────┘
```

---

## 🔑 Part 6：核心设计要点

### 6.1 用户隔离

通过元数据 `user_id` 和 `is_global` 实现多租户知识库隔离：

- **写入时**：每个文档的元数据中记录 `user_id` 和 `is_global`
- **检索时**：`dynamicFilter` 动态获取当前用户 ID，构建 `OR` 过滤器
- **效果**：用户只能检索到自己的私有文档和全局文档，无法看到其他用户的私有文档

### 6.2 document_id 的作用

`document_id`（UUID）是关联文档记录和向量数据的桥梁：

- **写入时**：同一个文档的所有 TextSegment 共享同一个 `document_id`
- **检索时**：可通过 `document_id` 识别内容来源
- **删除时**：通过 `document_id` 精确定位并删除该文档的所有向量数据

### 6.3 文件名前缀增强检索质量

```java
// TextSegmentTransformer 中
String text = fileName + "\n" + textSegment.text();
```

在文本段前添加文件名，使检索时能匹配到文档标题相关的查询，提高检索的准确率。

### 6.4 SecurityContext 传播

RAG 检索时需要从 `SecurityContextHolder` 获取当前用户 ID，但 SSE 流式响应在子线程中执行。通过 `SecurityContextHolderConfig` 配置 `MODE_INHERITABLETHREADLOCAL`，确保 SecurityContext 自动传播到子线程。

### 6.5 向量相似度搜索原理

PgVector 使用余弦相似度（cosine similarity）计算向量之间的相似程度：

```
similarity = 1 - (embedding <=> query_vector)
```

- 值域 [0, 1]，1 表示完全相同，0 表示完全无关
- `minScore=0.75` 表示只返回相似度 ≥ 0.75 的结果
- 向量维度由 EmbeddingModel 决定（text-embedding-v4 输出 1024 维向量）

---

## 📋 Part 7：API 接口汇总

### 文档管理接口

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| POST | `/api/documents/upload` | 上传私有文档 | 认证用户 |
| POST | `/api/documents/upload/batch` | 批量上传私有文档 | 认证用户 |
| POST | `/api/documents/upload/text` | 上传文本内容 | 认证用户 |
| POST | `/api/documents/upload/global` | 上传全局文档 | 管理员 |
| GET | `/api/documents/list` | 获取文档列表 | 认证用户 |
| GET | `/api/documents/list/global` | 获取全局文档列表 | 管理员 |
| GET | `/api/documents/{id}` | 获取文档信息 | 认证用户 |
| GET | `/api/documents/{id}/download` | 下载文档 | 认证用户 |
| DELETE | `/api/documents/{id}` | 删除文档 | 认证用户（仅自己的） |

### 聊天接口（触发 RAG 检索）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/chat/stream` | 流式对话（单会话） |
| POST | `/api/chat/stream/{sessionId}` | 流式对话（多会话） |

---

> 文档生成时间：2025年
