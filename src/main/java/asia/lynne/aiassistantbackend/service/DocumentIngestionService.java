package asia.lynne.aiassistantbackend.service;

import asia.lynne.aiassistantbackend.entity.DocumentRecord;
import asia.lynne.aiassistantbackend.mapper.DocumentRecordMapper;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 文档摄取服务
 * 负责将上传的文件保存到磁盘，并摄取到向量数据库中
 * 支持用户独立的知识库，通过元数据区分不同用户的文档
 * 文件以原样保存在磁盘上，数据库只保存路径引用
 *
 * @author LingLed
 * @version 2.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentIngestionService {

    private final EmbeddingStoreIngestor embeddingStoreIngestor;
    private final DocumentRecordMapper documentRecordMapper;
    private final FileStorageConfig fileStorageConfig;

    /**
     * 获取当前登录用户的 ID
     *
     * @return 用户 ID
     */
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("用户未认证");
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof Long) {
            return (Long) principal;
        } else if (principal instanceof Integer) {
            return ((Integer) principal).longValue();
        } else {
            throw new IllegalStateException("无法识别的用户类型: " + principal.getClass());
        }
    }

    /**
     * 生成唯一的文件名（避免文件名冲突）
     *
     * @param originalFileName 原始文件名
     * @param documentId 文档 ID（UUID）
     * @return 唯一的文件名
     */
    private String generateUniqueFileName(String originalFileName, String documentId) {
        String extension = "";
        int dotIndex = originalFileName.lastIndexOf('.');
        if (dotIndex > 0) {
            extension = originalFileName.substring(dotIndex);
        }
        return documentId + extension;
    }

    /**
     * 确保目录存在，如果不存在则创建
     *
     * @param directory 目录路径
     * @throws IOException 如果创建目录失败
     */
    private void ensureDirectoryExists(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            Files.createDirectories(directory);
            log.info("创建目录: {}", directory);
        }
    }

    /**
     * 处理上传的文件
     *
     * @param file 上传的文件
     * @return 处理的文档数量
     */
    public int ingestDocument(MultipartFile file) {
        return ingestDocument(file, false);
    }

    /**
     * 处理上传的文件
     *
     * @param file     上传的文件
     * @param isGlobal 是否为全局文档（所有用户共享）
     * @return 处理的文档数量
     */
    public int ingestDocument(MultipartFile file, boolean isGlobal) {
        try {
            Long userId = getCurrentUserId();
            String originalFileName = file.getOriginalFilename();

            // 生成唯一的文档 ID（用于向量数据库中的元数据过滤和文件名）
            String documentId = UUID.randomUUID().toString();
            String uniqueFileName = generateUniqueFileName(originalFileName, documentId);

            log.info("开始处理文件: {}, 大小: {} 字节, 用户 ID: {}, 全局文档: {}, 文档 ID: {}",
                    originalFileName, file.getSize(), userId, isGlobal, documentId);

            // 确定文件保存路径
            Path targetDir;
            if (isGlobal) {
                targetDir = fileStorageConfig.getGlobalDirPath();
            } else {
                targetDir = fileStorageConfig.getUserDirPath(userId);
            }

            // 确保目录存在
            ensureDirectoryExists(targetDir);

            // 保存文件到磁盘
            Path targetPath = targetDir.resolve(uniqueFileName);
            Files.write(targetPath, file.getBytes());
            log.info("文件已保存到磁盘: {}", targetPath);

            // 读取文件内容（用于向量化）
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);

            // 创建 Document 对象
            Document document = Document.from(content);
            document.metadata().put("document_id", documentId);
            document.metadata().put("file_name", originalFileName);  // 使用原始文件名（不含 UUID）
            document.metadata().put("user_id", String.valueOf(userId));
            document.metadata().put("is_global", String.valueOf(isGlobal));

            // 摄取文档到向量数据库
            embeddingStoreIngestor.ingest(document);
            log.info("文档摄取成功: {}", originalFileName);

            // 保存文档记录到数据库（只保存路径引用）
            DocumentRecord record = DocumentRecord.builder()
                    .userId(userId)
                    .fileName(originalFileName)
                    .filePath(targetPath.toString())
                    .fileSize(file.getSize())
                    .fileType(file.getContentType())
                    .isGlobal(isGlobal)
                    .documentId(documentId)
                    .status(1)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
            documentRecordMapper.insert(record);

            log.info("文档处理完成: {}, 用户 ID: {}, 全局文档: {}, 记录 ID: {}, 文件路径: {}, 文档 ID: {}",
                    originalFileName, userId, isGlobal, record.getId(), targetPath, documentId);
            return 1;

        } catch (IOException e) {
            log.error("保存文件失败: {}", file.getOriginalFilename(), e);
            throw new RuntimeException("保存文件失败: " + e.getMessage(), e);
        }
    }

    /**
     * 批量处理上传的文件
     *
     * @param files 上传的文件列表
     * @return 处理的文档数量
     */
    public int ingestDocuments(List<MultipartFile> files) {
        int count = 0;
        for (MultipartFile file : files) {
            try {
                ingestDocument(file);
                count++;
            } catch (Exception e) {
                log.error("处理文档失败: {}, 跳过该文件", file.getOriginalFilename(), e);
            }
        }
        return count;
    }

    /**
     * 直接从文本内容创建文档并摄取
     * 文本内容会保存为 .txt 文件到磁盘
     *
     * @param content  文本内容
     * @param fileName 文件名（用于元数据和保存文件）
     * @param isGlobal 是否为全局文档
     */
    public void ingestTextContent(String content, String fileName, boolean isGlobal) {
        try {
            Long userId = getCurrentUserId();

            // 生成唯一的文档 ID（用于向量数据库中的元数据过滤和文件名）
            String documentId = UUID.randomUUID().toString();
            String uniqueFileName = generateUniqueFileName(fileName, documentId);

            log.info("开始处理文本内容: {}, 大小: {} 字符, 用户 ID: {}, 全局文档: {}, 文档 ID: {}",
                    fileName, content.length(), userId, isGlobal, documentId);

            // 确定文件保存路径
            Path targetDir;
            if (isGlobal) {
                targetDir = fileStorageConfig.getGlobalDirPath();
            } else {
                targetDir = fileStorageConfig.getUserDirPath(userId);
            }

            // 确保目录存在
            ensureDirectoryExists(targetDir);

            // 保存文本内容到磁盘（保存为 .txt 文件）
            Path targetPath = targetDir.resolve(uniqueFileName);
            Files.writeString(targetPath, content);
            log.info("文本内容已保存到磁盘: {}", targetPath);

            // 创建 Document 对象
            Document document = Document.from(content);
            document.metadata().put("document_id", documentId);
            document.metadata().put("file_name", fileName);  // 使用原始文件名（不含 UUID）
            document.metadata().put("user_id", String.valueOf(userId));
            document.metadata().put("is_global", String.valueOf(isGlobal));

            // 摄取文档到向量数据库
            embeddingStoreIngestor.ingest(document);
            log.info("文本内容摄取成功: {}", fileName);

            // 保存文档记录到数据库（只保存路径引用）
            DocumentRecord record = DocumentRecord.builder()
                    .userId(userId)
                    .fileName(fileName)
                    .filePath(targetPath.toString())
                    .fileSize((long) content.length())
                    .fileType("text/plain")
                    .isGlobal(isGlobal)
                    .documentId(documentId)
                    .status(1)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
            documentRecordMapper.insert(record);

            log.info("文本内容处理完成: {}, 用户 ID: {}, 全局文档: {}, 记录 ID: {}, 文件路径: {}, 文档 ID: {}",
                    fileName, userId, isGlobal, record.getId(), targetPath, documentId);

        } catch (IOException e) {
            log.error("保存文本内容失败: {}", fileName, e);
            throw new RuntimeException("保存文本内容失败: " + e.getMessage(), e);
        }
    }

    /**
     * 文件存储配置
     */
    @ConfigurationProperties(prefix = "file.storage")
    public static class FileStorageConfig {
        /**
         * 文件存储根目录
         */
        private String rootPath = "./uploads";

        /**
         * 用户私有文档存储目录
         */
        private String userDir = "users";

        /**
         * 全局文档存储目录
         */
        private String globalDir = "global";

        public String getRootPath() {
            return rootPath;
        }

        public void setRootPath(String rootPath) {
            this.rootPath = rootPath;
        }

        public String getUserDir() {
            return userDir;
        }

        public void setUserDir(String userDir) {
            this.userDir = userDir;
        }

        public String getGlobalDir() {
            return globalDir;
        }

        public void setGlobalDir(String globalDir) {
            this.globalDir = globalDir;
        }

        /**
         * 获取用户文档存储目录
         * @param userId 用户 ID
         * @return 用户文档存储目录路径
         */
        public Path getUserDirPath(Long userId) {
            return Paths.get(rootPath, userDir, String.valueOf(userId));
        }

        /**
         * 获取全局文档存储目录
         * @return 全局文档存储目录路径
         */
        public Path getGlobalDirPath() {
            return Paths.get(rootPath, globalDir);
        }

        /**
         * 获取用户文档的完整路径
         * @param userId 用户 ID
         * @param fileName 文件名
         * @return 文件完整路径
         */
        public Path getUserFilePath(Long userId, String fileName) {
            return getUserDirPath(userId).resolve(fileName);
        }

        /**
         * 获取全局文档的完整路径
         * @param fileName 文件名
         * @return 文件完整路径
         */
        public Path getGlobalFilePath(String fileName) {
            return getGlobalDirPath().resolve(fileName);
        }
    }
}