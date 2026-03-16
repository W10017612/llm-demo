package com.example.llmdemo.service;

import com.example.llmdemo.config.VectorStorePersistence;
import com.example.llmdemo.domain.RepoInfo;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RepoIndexService {

    private final VectorStore vectorStore;
    private final OpenApiDocumentParser parser;
    private final VectorStorePersistence persistence;
    private final ConcurrentHashMap<String, RepoInfo> repoStore = new ConcurrentHashMap<>();

    public RepoIndexService(VectorStore vectorStore, OpenApiDocumentParser parser,
                            VectorStorePersistence persistence) {
        this.vectorStore = vectorStore;
        this.parser = parser;
        this.persistence = persistence;
    }

    public RepoInfo register(String repoName, String description, String team, JsonNode openApiJson) {
        repoStore.computeIfPresent(repoName, (key, existing) -> {
            vectorStore.delete(existing.documentIds());
            return null;
        });

        List<Document> documents = parser.parse(openApiJson, repoName, team);
        vectorStore.add(documents);

        List<String> documentIds = documents.stream()
            .map(Document::getId)
            .toList();

        RepoInfo repoInfo = new RepoInfo(repoName, description, team, documentIds, documents.size());
        repoStore.put(repoName, repoInfo);

        persistence.save();
        return repoInfo;
    }

    public boolean delete(String repoName) {
        RepoInfo removed = repoStore.remove(repoName);
        if (removed == null) {
            return false;
        }
        vectorStore.delete(removed.documentIds());
        persistence.save();
        return true;
    }

    public Collection<RepoInfo> listRepos() {
        return repoStore.values();
    }

    public boolean exists(String repoName) {
        return repoStore.containsKey(repoName);
    }
}
