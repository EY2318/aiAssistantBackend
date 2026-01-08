package asia.lynne.aiassistantbackend.aiService;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import jakarta.annotation.Resource;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * PgVector 向量数据库配置类
 * 配置 PgVectorEmbeddingStore 用于存储和检索向量数据
 *
 * @author LingLed
 * @version 1.0
 */
@Configuration
@EnableConfigurationProperties(EmbeddingStoreForPgVector.PgVectorProperties.class)
public class EmbeddingStoreForPgVector {

    @Resource
    private EmbeddingModel embeddingModel;

    @Resource
    private PgVectorProperties pgVectorProperties;

    @Bean("pgVectorStore")
    public EmbeddingStore<TextSegment> embeddingStoreForPgVector() {
        return PgVectorEmbeddingStore.builder()
                .host(pgVectorProperties.getHost())
                .port(pgVectorProperties.getPort())
                .database(pgVectorProperties.getDatabase())
                .user(pgVectorProperties.getUser())
                .password(pgVectorProperties.getPassword())
                .table(pgVectorProperties.getTable())
                .dimension(embeddingModel.dimension())
                .build();
    }

    /**
     * PgVector 配置属性
     * 从 application.yml 中读取配置
     */
    @Data
    @ConfigurationProperties(prefix = "pgvector")
    public static class PgVectorProperties {
        /**
         * 数据库主机地址
         */
        private String host = "localhost";

        /**
         * 数据库端口
         */
        private int port = 5432;

        /**
         * 数据库名称
         */
        private String database = "postgres";

        /**
         * 数据库用户名
         */
        private String user = "postgres";

        /**
         * 数据库密码
         */
        private String password = "";

        /**
         * 向量表名称
         */
        private String table = "embeddings";
    }
}
