package com.vladmihalcea.hpjp.spring.data.pgvector.config;

import com.vladmihalcea.hpjp.spring.data.base.config.SpringDataJPABaseConfiguration;
import com.vladmihalcea.hpjp.spring.data.pgvector.domain.Post;
import io.hypersistence.utils.spring.repository.BaseJpaRepositoryImpl;
import org.hibernate.cfg.AvailableSettings;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.OllamaEmbeddingModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.ollama.api.OllamaEmbeddingOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.util.Properties;

/**
 * To run the tests, you need:
 * <ul>
 *     <li>a PostgreSQL database with the <a href="https://github.com/pgvector/pgvector">pgvector</a> extension,
 *     like the {@code pgvector/pgvector:pg18} Docker image</li>
 *     <li>a local <a href="https://ollama.com">Ollama</a> server with the {@code bge-m3} and {@code qwen3:8b} models
 *     ({@code ollama pull bge-m3} and {@code ollama pull qwen3:8b})</li>
 * </ul>
 *
 * @author Vlad Mihalcea
 */
@ComponentScan(
    basePackages = {
        "com.vladmihalcea.hpjp.spring.data.pgvector"
    }
)
@EnableJpaRepositories(
    basePackages = "com.vladmihalcea.hpjp.spring.data.pgvector.repository",
    repositoryBaseClass = BaseJpaRepositoryImpl.class
)
public class SpringDataJPAPgVectorConfiguration extends SpringDataJPABaseConfiguration {

    @Value("${ollama.base-url}")
    private String ollamaBaseUrl;

    @Value("${ollama.embedding-model}")
    private String embeddingModel;

    @Value("${ollama.chat-model}")
    private String chatModel;

    @Override
    protected String packageToScan() {
        return Post.class.getPackageName();
    }

    @Override
    protected void additionalProperties(Properties properties) {
        super.additionalProperties(properties);
        properties.put(AvailableSettings.STATEMENT_BATCH_SIZE, "50");
        properties.put(AvailableSettings.ORDER_INSERTS, "true");
        //The Hikari auto-commit mode is disabled by the base configuration,
        //so the connection acquisition can be delayed until the first SQL statement
        properties.put(AvailableSettings.CONNECTION_PROVIDER_DISABLES_AUTOCOMMIT, "true");

        //The vector extension must be created prior to the tables using the vector column type
        properties.put(AvailableSettings.JAKARTA_HBM2DDL_CREATE_SOURCE, "script-then-metadata");
        properties.put(AvailableSettings.JAKARTA_HBM2DDL_CREATE_SCRIPT_SOURCE, "pgvector/create-extension.sql");
        //The HNSW indexes are created after the tables
        properties.put(AvailableSettings.JAKARTA_HBM2DDL_LOAD_SCRIPT_SOURCE, "pgvector/create-indexes.sql");
        properties.put(AvailableSettings.HBM2DDL_HALT_ON_ERROR, "true");
    }

    @Bean
    public OllamaApi ollamaApi() {
        return OllamaApi.builder()
            .baseUrl(ollamaBaseUrl)
            .build();
    }

    @Bean
    public EmbeddingModel embeddingModel(OllamaApi ollamaApi) {
        return OllamaEmbeddingModel.builder()
            .ollamaApi(ollamaApi)
            .options(
                OllamaEmbeddingOptions.builder()
                    .model(embeddingModel)
                    .build()
            )
            .build();
    }

    @Bean
    public ChatModel chatModel(OllamaApi ollamaApi) {
        return OllamaChatModel.builder()
            .ollamaApi(ollamaApi)
            .options(
                OllamaChatOptions.builder()
                    .model(chatModel)
                    .temperature(0.0)
                    .disableThinking()
                    .build()
            )
            .build();
    }
}
