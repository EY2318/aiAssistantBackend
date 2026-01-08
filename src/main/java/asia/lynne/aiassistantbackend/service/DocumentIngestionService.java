package asia.lynne.aiassistantbackend.service;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 文档摄取服务
 * 负责将上传的文本文件加载、切割并存储到向量数据库中
 *
 * @author LingLed
 * @version 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentIngestionService {

    private final EmbeddingStoreIngestor embeddingStoreIngestor;

    /**
     * 处理上传的文本文件
     *
     * @param file 上传的文本文件（UTF-8 编码）
     * @return 处理的文档数量
     */
    public int ingestDocument(MultipartFile file) {
        try {
            // 1. 读取文件内容（UTF-8 编码）
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);

            log.info("开始处理文档: {}, 大小: {} 字节", file.getOriginalFilename(), file.getSize());

            // 2. 创建 Document 对象
            Document document = Document.from(content);
            // 添加文件名作为元数据
            document.metadata().put("file_name", file.getOriginalFilename());

            // 3. 摄取文档到向量数据库
            embeddingStoreIngestor.ingest(document);

            log.info("文档处理完成: {}", file.getOriginalFilename());
            return 1;

        } catch (IOException e) {
            log.error("读取文件失败: {}", file.getOriginalFilename(), e);
            throw new RuntimeException("读取文件失败: " + e.getMessage(), e);
        }
    }

    /**
     * 批量处理上传的文本文件
     *
     * @param files 上传的文本文件列表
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
     *
     * @param content 文本内容
     * @param fileName 文件名（用于元数据）
     */
    public void ingestTextContent(String content, String fileName) {
        log.info("开始处理文本内容: {}, 大小: {} 字符", fileName, content.length());

        // 创建 Document 对象
        Document document = Document.from(content);
        document.metadata().put("file_name", fileName);

        // 摄取文档
        embeddingStoreIngestor.ingest(document);

        log.info("文本内容处理完成: {}", fileName);
    }
}