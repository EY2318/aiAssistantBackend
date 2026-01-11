package asia.lynne.aiassistantbackend.aiService;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.splitter.DocumentByParagraphSplitter;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.rag.query.Query;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import jakarta.annotation.Resource;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import dev.langchain4j.store.embedding.filter.comparison.IsEqualTo;
import dev.langchain4j.store.embedding.filter.logical.And;
import dev.langchain4j.store.embedding.filter.logical.Or;


/**
 * RAG 配置类
 * 配置内容检索器和文档摄取器，用于从向量数据库中检索相关文档
 *
 * 注意：文档加载已改为通过 DocumentController 接口动态处理，
 * 不再在应用启动时自动加载文件系统中的文档
 *
 * @author LingLed
 * @version 1.0
 */
@Configuration
@EnableConfigurationProperties(RagConfig.RagDocumentProperties.class)
public class RagConfig {

    @Resource
    private EmbeddingModel embeddingModel;

    // 自定义持久化存储模型
    @Resource(name = "pgVectorStore")
    private EmbeddingStore<TextSegment> embeddingStoreForPgVector;

    @Resource
    private RagDocumentProperties ragDocumentProperties;

    /**
     * 文档摄取器 Bean
     * 负责将文档切割、转换为向量并存储到向量数据库中
     * 配置为 Bean 以便在 DocumentIngestionService 中复用
     *
     * @return 文档摄取器
     */
    @Bean
    public EmbeddingStoreIngestor embeddingStoreIngestor() {
        // 文档切割：按段落切割，使用配置文件中的参数
        DocumentSplitter splitter = new DocumentByParagraphSplitter(
                ragDocumentProperties.getMaxChunkSize(),
                ragDocumentProperties.getChunkOverlap()
        );

        return EmbeddingStoreIngestor.builder()
                .documentSplitter(splitter)
                // 文档转换器：确保 document_id 存在于文档元数据中
                .documentTransformer(document -> {
                    // 确保 document_id 存在于文档元数据中
                    String documentId = document.metadata().getString("document_id");
                    if (documentId != null && !documentId.isEmpty()) {
                        document.metadata().put("document_id", documentId);
                    }
                    return document;
                })
                // 文本段转换器：确保 document_id 传递到所有文本段
                .textSegmentTransformer(textSegment -> {
                    String documentId = textSegment.metadata().getString("document_id");
                    String fileName = textSegment.metadata().getString("file_name");
                    
                    // 创建新的元数据，包含 document_id 和其他元数据
                    var metadata = textSegment.metadata().copy();
                    if (documentId != null && !documentId.isEmpty()) {
                        metadata.put("document_id", documentId);
                    }
                    
                    // 在文本前添加文件名，提高检索质量
                    String text = fileName != null && !fileName.isEmpty()
                            ? fileName + "\n" + textSegment.text()
                            : textSegment.text();
                    
                    return TextSegment.from(text, metadata);
                })
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStoreForPgVector)
                .build();
    }

    /**
     * 用户感知的内容检索器
     * 使用 dynamicFilter 实现动态用户过滤
     * 检索当前用户的私有文档和全局文档
     *
     * @return 内容检索器
     */
    @Bean
    public ContentRetriever contentRetriever() {
        return EmbeddingStoreContentRetriever.builder()
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStoreForPgVector)
                .maxResults(ragDocumentProperties.getMaxResults())
                .minScore(ragDocumentProperties.getMinScore())
                // 动态过滤器：检索当前用户的文档或全局文档
                .dynamicFilter(query -> {
                    String userId = getCurrentUserId();
                    // 使用 OR 过滤器：匹配用户 ID 或全局文档标记
                    return new Or(
                        new IsEqualTo("user_id", userId),
                        new IsEqualTo("is_global", true)
                    );
                })
                .build();
    }

    /**
     * 从 Spring Security 上下文获取当前用户 ID
     *
     * @return 用户 ID（字符串形式）
     */
    private String getCurrentUserId() {
        try {
            SecurityContext context =
                SecurityContextHolder.getContext();
            if (context != null && context.getAuthentication() != null) {
                Object principal = context.getAuthentication().getPrincipal();
                if (principal instanceof UserDetails) {
                    return ((UserDetails) principal).getUsername();
                }
                return String.valueOf(principal);
            }
            return "unknown";
        } catch (Exception e) {
            return "unknown";
        }
    }

    /**
     * RAG 文档配置属性
     * 从 application.yml 中读取配置
     */
    @Data
    @ConfigurationProperties(prefix = "rag.document")
    public static class RagDocumentProperties {
        /**
         * 文档切割最大字符数
         */
        private int maxChunkSize = 1000;

        /**
         * 文档切割重叠字符数
         */
        private int chunkOverlap = 200;

        /**
         * 检索时最多返回的结果数
         */
        private int maxResults = 5;

        /**
         * 检索最低相似度分数
         */
        private double minScore = 0.75;
    }
}
