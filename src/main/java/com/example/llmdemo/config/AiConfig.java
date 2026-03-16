package com.example.llmdemo.config;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.File;

@Configuration
public class AiConfig {

    @Value("${app.vector-store.persist-path:./data/vector-store.json}")
    private String persistPath;

    @Bean
    public SimpleVectorStore simpleVectorStore(EmbeddingModel embeddingModel) {
        SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();
        File storeFile = new File(persistPath);
        if (storeFile.exists()) {
            store.load(storeFile);
        }
        return store;
    }

    @Bean
    public VectorStore vectorStore(SimpleVectorStore simpleVectorStore) {
        return simpleVectorStore;
    }

    @Bean
    public VectorStorePersistence vectorStorePersistence(SimpleVectorStore simpleVectorStore) {
        return new VectorStorePersistence(simpleVectorStore, new File(persistPath));
    }
}
