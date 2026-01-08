package asia.lynne.aiassistantbackend.aiService;

import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.splitter.DocumentByParagraphSplitter;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import jakarta.annotation.Resource;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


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
                // 为每个切割后的文档片段添加文件名作为元信息
                .textSegmentTransformer(textSegment -> TextSegment.from(
                        textSegment.metadata().getString("file_name") + "\n" + textSegment.text(),
                        textSegment.metadata()
                ))
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStoreForPgVector)
                .build();
    }

    /**
     * 为 AIServices 提供内容检索器
     * 通过模型将输入内容转换成向量，然后在向量数据库中检索相关文档
     *
     * @return 内容检索器
     */
    @Bean
    public ContentRetriever contentRetriever() {
        // 自定义内容检索器
        EmbeddingStoreContentRetriever contentRetriever = EmbeddingStoreContentRetriever.builder()
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStoreForPgVector)
                // 最多返回结果数
                .maxResults(ragDocumentProperties.getMaxResults())
                // 匹配置信度：最低分数
                .minScore(ragDocumentProperties.getMinScore())
                .build();

        return contentRetriever;
        // 前往测试单元查看如何获取检索到的 RAG 切片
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
