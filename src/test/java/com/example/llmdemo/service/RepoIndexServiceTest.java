package com.example.llmdemo.service;

import com.example.llmdemo.config.VectorStorePersistence;
import com.example.llmdemo.domain.RepoInfo;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RepoIndexServiceTest {

    @Mock
    private VectorStore vectorStore;

    @Mock
    private VectorStorePersistence vectorStorePersistence;

    private RepoIndexService repoIndexService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        OpenApiDocumentParser parser = new OpenApiDocumentParser();
        repoIndexService = new RepoIndexService(vectorStore, parser, vectorStorePersistence);
        objectMapper = new ObjectMapper();
    }

    @Test
    void shouldRegisterRepoAndStoreDocuments() throws Exception {
        JsonNode openApiJson = objectMapper.readTree("""
            {
              "openapi": "3.0.0",
              "info": { "title": "Test", "version": "1.0.0" },
              "paths": {
                "/test": {
                  "get": { "summary": "Test endpoint" }
                }
              }
            }
            """);

        RepoInfo result = repoIndexService.register("test-repo", "Test repo", "team-a", openApiJson);

        assertThat(result.repoName()).isEqualTo("test-repo");
        assertThat(result.documentCount()).isEqualTo(1);
        assertThat(result.documentIds()).hasSize(1);
        verify(vectorStore).add(anyList());
        verify(vectorStorePersistence).save();
    }

    @Test
    void shouldDeleteOldDocumentsOnReRegister() throws Exception {
        JsonNode openApiJson = objectMapper.readTree("""
            {
              "openapi": "3.0.0",
              "info": { "title": "Test", "version": "1.0.0" },
              "paths": { "/v1": { "get": { "summary": "v1" } } }
            }
            """);

        repoIndexService.register("test-repo", "v1", "team-a", openApiJson);

        JsonNode updatedJson = objectMapper.readTree("""
            {
              "openapi": "3.0.0",
              "info": { "title": "Test", "version": "2.0.0" },
              "paths": { "/v2": { "get": { "summary": "v2" } } }
            }
            """);

        repoIndexService.register("test-repo", "v2", "team-a", updatedJson);

        verify(vectorStore).delete(anyList());
        verify(vectorStore, times(2)).add(anyList());
        verify(vectorStorePersistence, times(2)).save();
    }

    @Test
    void shouldDeleteRepo() throws Exception {
        JsonNode openApiJson = objectMapper.readTree("""
            {
              "openapi": "3.0.0",
              "info": { "title": "Test", "version": "1.0.0" },
              "paths": { "/test": { "get": { "summary": "Test" } } }
            }
            """);

        repoIndexService.register("test-repo", "Test", "team-a", openApiJson);
        boolean deleted = repoIndexService.delete("test-repo");

        assertThat(deleted).isTrue();
        assertThat(repoIndexService.listRepos()).isEmpty();
        verify(vectorStore).delete(anyList());
    }

    @Test
    void shouldReturnFalseWhenDeletingNonExistentRepo() {
        boolean deleted = repoIndexService.delete("non-existent");
        assertThat(deleted).isFalse();
    }

    @Test
    void shouldListRegisteredRepos() throws Exception {
        JsonNode openApiJson = objectMapper.readTree("""
            {
              "openapi": "3.0.0",
              "info": { "title": "Test", "version": "1.0.0" },
              "paths": { "/test": { "get": { "summary": "Test" } } }
            }
            """);

        repoIndexService.register("repo-a", "Repo A", "team-a", openApiJson);
        repoIndexService.register("repo-b", "Repo B", "team-b", openApiJson);

        Collection<RepoInfo> repos = repoIndexService.listRepos();
        assertThat(repos).hasSize(2);
    }
}
