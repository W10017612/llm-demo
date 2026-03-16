# Spring AI OpenAPI RAG Service Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** OpenAPI/Swagger JSON을 벡터 저장소에 저장하고 자연어로 검색하는 Spring AI RAG 서비스 구축

**Architecture:** Spring Boot 4.0.3 + Spring AI 2.0.0-M2 기반. OpenAPI JSON을 endpoint별로 청킹하여 SimpleVectorStore에 저장하고, QuestionAnswerAdvisor를 통해 RAG 질의를 수행. REST API로 등록/질의/삭제를 제공.

**Tech Stack:** Java 21, Spring Boot 4.0.3, Spring AI 2.0.0-M2, OpenAI (gpt-4o-mini), SimpleVectorStore, Gradle Kotlin DSL

**Spec:** `docs/superpowers/specs/2026-03-16-spring-ai-openapi-rag-design.md`

---

## Chunk 1: Project Scaffolding & Environment Setup

### Task 1: Environment Setup

**Files:** None (system-level)

- [ ] **Step 1: Install Java 21 via SDKMAN**

```bash
sdk install java 21.0.6-tem
sdk use java 21.0.6-tem
```

Verify: `java -version` should show Java 21.

- [ ] **Step 2: Upgrade Gradle**

We'll use Gradle Wrapper (gradlew) which will be set up in the next task, so no global upgrade needed. Just verify Java 21 is active.

### Task 2: Initialize Gradle Project

**Files:**
- Create: `build.gradle.kts`
- Create: `settings.gradle.kts`
- Create: `gradle/wrapper/gradle-wrapper.properties` (via gradle wrapper)

- [ ] **Step 1: Initialize Gradle wrapper with 8.14**

```bash
cd /home/seokju/workspace/llm-demo
gradle wrapper --gradle-version 8.14
```

- [ ] **Step 2: Write settings.gradle.kts**

```kotlin
rootProject.name = "llm-demo"
```

- [ ] **Step 3: Write build.gradle.kts**

```kotlin
plugins {
    java
    id("org.springframework.boot") version "4.0.3"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.example"
version = "0.0.1-SNAPSHOT"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

repositories {
    mavenCentral()
    maven { url = uri("https://repo.spring.io/milestone") }
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.ai:spring-ai-bom:2.0.0-M2")
    }
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.ai:spring-ai-starter-model-openai")
    implementation("org.springframework.ai:spring-ai-advisors-vector-store")
    implementation("com.fasterxml.jackson.core:jackson-databind")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
}

tasks.withType<Test> {
    useJUnitPlatform()
}
```

- [ ] **Step 4: Verify build resolves dependencies**

Run: `./gradlew dependencies --configuration compileClasspath 2>&1 | head -50`
Expected: Dependencies resolve without errors. Spring AI and Spring Boot artifacts present.

- [ ] **Step 5: Commit**

```bash
git init
echo ".gradle/\nbuild/\ndata/\n.env\n*.iml\n.idea/\n" > .gitignore
git add .gitignore build.gradle.kts settings.gradle.kts gradle/ gradlew gradlew.bat
git commit -m "chore: initialize Spring Boot 4.0.3 + Spring AI 2.0.0-M2 project"
```

### Task 3: Spring Boot Application Entry Point & Configuration

**Files:**
- Create: `src/main/java/com/example/llmdemo/LlmDemoApplication.java`
- Create: `src/main/resources/application.yml`
- Create: `src/test/java/com/example/llmdemo/LlmDemoApplicationTests.java`

- [ ] **Step 1: Create directory structure**

```bash
mkdir -p src/main/java/com/example/llmdemo/{config,domain,service,controller,dto}
mkdir -p src/main/resources
mkdir -p src/test/java/com/example/llmdemo
```

- [ ] **Step 2: Write LlmDemoApplication.java**

```java
package com.example.llmdemo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class LlmDemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(LlmDemoApplication.class, args);
    }
}
```

- [ ] **Step 3: Write application.yml**

```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY:sk-placeholder}
      chat:
        options:
          model: gpt-4o-mini
          temperature: 0.3
      embedding:
        options:
          model: text-embedding-3-small

app:
  vector-store:
    persist-path: ./data/vector-store.json
  search:
    top-k: 5
    similarity-threshold: 0.7
```

- [ ] **Step 4: Write smoke test**

```java
package com.example.llmdemo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.ai.openai.api-key=test-key",
    "spring.ai.openai.chat.enabled=false",
    "spring.ai.openai.embedding.enabled=false"
})
class LlmDemoApplicationTests {
    @Test
    void contextLoads() {
    }
}
```

- [ ] **Step 5: Run test**

Run: `./gradlew test`
Expected: Context loads successfully (may need adjustment if Spring AI auto-config requires real API key; in that case, exclude auto-config in test).

- [ ] **Step 6: Commit**

```bash
git add src/
git commit -m "chore: add Spring Boot application entry point and configuration"
```

---

## Chunk 2: Domain, DTOs, and OpenAPI Parser

### Task 4: Domain Model & DTOs

**Files:**
- Create: `src/main/java/com/example/llmdemo/domain/RepoInfo.java`
- Create: `src/main/java/com/example/llmdemo/dto/RepoRegisterRequest.java`
- Create: `src/main/java/com/example/llmdemo/dto/RepoRegisterResponse.java`
- Create: `src/main/java/com/example/llmdemo/dto/RepoListResponse.java`
- Create: `src/main/java/com/example/llmdemo/dto/QueryRequest.java`
- Create: `src/main/java/com/example/llmdemo/dto/QueryResponse.java`
- Create: `src/main/java/com/example/llmdemo/dto/EndpointInfo.java`
- Create: `src/main/java/com/example/llmdemo/dto/ErrorResponse.java`

- [ ] **Step 1: Write RepoInfo.java**

```java
package com.example.llmdemo.domain;

import java.util.List;

public record RepoInfo(
    String repoName,
    String description,
    String team,
    List<String> documentIds,
    int documentCount
) {}
```

- [ ] **Step 2: Write all DTOs**

`RepoRegisterRequest.java`:
```java
package com.example.llmdemo.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RepoRegisterRequest(
    @NotBlank String repoName,
    @NotBlank String description,
    @NotBlank String team,
    @NotNull JsonNode openApiJson
) {}
```

`RepoRegisterResponse.java`:
```java
package com.example.llmdemo.dto;

public record RepoRegisterResponse(String repoName, int documentCount) {}
```

`RepoListResponse.java`:
```java
package com.example.llmdemo.dto;

public record RepoListResponse(String repoName, String description, String team, int documentCount) {}
```

`QueryRequest.java`:
```java
package com.example.llmdemo.dto;

import jakarta.validation.constraints.NotBlank;

public record QueryRequest(
    @NotBlank String question,
    String repoName,
    String responseType  // "json" or "text", default "text"
) {}
```

`EndpointInfo.java`:
```java
package com.example.llmdemo.dto;

public record EndpointInfo(
    String repoName,
    String method,
    String path,
    String summary,
    String description
) {}
```

`QueryResponse.java`:
```java
package com.example.llmdemo.dto;

import java.util.List;

public record QueryResponse(
    String answer,
    List<EndpointInfo> endpoints
) {}
```

`ErrorResponse.java`:
```java
package com.example.llmdemo.dto;

public record ErrorResponse(String error) {}
```

- [ ] **Step 3: Verify compilation**

Run: `./gradlew compileJava`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/example/llmdemo/domain/ src/main/java/com/example/llmdemo/dto/
git commit -m "feat: add domain model and DTO records"
```

### Task 5: OpenApiDocumentParser

**Files:**
- Create: `src/main/java/com/example/llmdemo/service/OpenApiDocumentParser.java`
- Create: `src/test/java/com/example/llmdemo/service/OpenApiDocumentParserTest.java`

- [ ] **Step 1: Write the failing test**

```java
package com.example.llmdemo.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OpenApiDocumentParserTest {

    private OpenApiDocumentParser parser;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        parser = new OpenApiDocumentParser();
        objectMapper = new ObjectMapper();
    }

    @Test
    void shouldParseEndpointsFromOpenApiJson() throws Exception {
        String openApiJson = """
            {
              "openapi": "3.0.0",
              "info": { "title": "User Service", "version": "1.0.0" },
              "paths": {
                "/users": {
                  "get": {
                    "summary": "사용자 목록 조회",
                    "description": "등록된 사용자의 목록을 조회합니다.",
                    "tags": ["users"],
                    "parameters": [
                      { "name": "page", "in": "query", "schema": { "type": "integer" } }
                    ]
                  },
                  "post": {
                    "summary": "사용자 생성",
                    "description": "새 사용자를 생성합니다.",
                    "tags": ["users"]
                  }
                },
                "/users/{id}": {
                  "get": {
                    "summary": "사용자 상세 조회",
                    "description": "특정 사용자의 상세 정보를 조회합니다.",
                    "tags": ["users"],
                    "parameters": [
                      { "name": "id", "in": "path", "required": true, "schema": { "type": "string" } }
                    ]
                  }
                }
              }
            }
            """;
        JsonNode jsonNode = objectMapper.readTree(openApiJson);

        List<Document> documents = parser.parse(jsonNode, "user-service", "platform");

        assertThat(documents).hasSize(3);

        Document getUsersDoc = documents.stream()
            .filter(d -> d.getMetadata().get("path").equals("/users")
                      && d.getMetadata().get("method").equals("GET"))
            .findFirst().orElseThrow();

        assertThat(getUsersDoc.getText()).contains("GET");
        assertThat(getUsersDoc.getText()).contains("/users");
        assertThat(getUsersDoc.getText()).contains("사용자 목록 조회");
        assertThat(getUsersDoc.getMetadata()).containsEntry("repoName", "user-service");
        assertThat(getUsersDoc.getMetadata()).containsEntry("team", "platform");
    }

    @Test
    void shouldThrowWhenNoPathsFound() throws Exception {
        String json = """
            { "openapi": "3.0.0", "info": { "title": "Empty", "version": "1.0.0" } }
            """;
        JsonNode jsonNode = objectMapper.readTree(json);

        assertThatThrownBy(() -> parser.parse(jsonNode, "test", "test"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("No paths found");
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew test --tests "com.example.llmdemo.service.OpenApiDocumentParserTest"`
Expected: FAIL — class does not exist yet.

- [ ] **Step 3: Write OpenApiDocumentParser.java**

```java
package com.example.llmdemo.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Component
public class OpenApiDocumentParser {

    private static final List<String> HTTP_METHODS = List.of(
        "get", "post", "put", "delete", "patch", "head", "options"
    );

    public List<Document> parse(JsonNode openApiJson, String repoName, String team) {
        JsonNode paths = openApiJson.get("paths");
        if (paths == null || paths.isEmpty()) {
            throw new IllegalArgumentException("No paths found in OpenAPI spec");
        }

        List<Document> documents = new ArrayList<>();
        Iterator<Map.Entry<String, JsonNode>> pathEntries = paths.fields();

        while (pathEntries.hasNext()) {
            Map.Entry<String, JsonNode> pathEntry = pathEntries.next();
            String path = pathEntry.getKey();
            JsonNode methods = pathEntry.getValue();

            for (String httpMethod : HTTP_METHODS) {
                JsonNode operation = methods.get(httpMethod);
                if (operation == null) continue;

                String content = formatEndpoint(path, httpMethod, operation);
                Map<String, Object> metadata = buildMetadata(path, httpMethod, operation, repoName, team);

                documents.add(new Document(content, metadata));
            }
        }

        if (documents.isEmpty()) {
            throw new IllegalArgumentException("No paths found in OpenAPI spec");
        }

        return documents;
    }

    private String formatEndpoint(String path, String method, JsonNode operation) {
        StringBuilder sb = new StringBuilder();
        sb.append(method.toUpperCase()).append(" ").append(path);

        String summary = textOrEmpty(operation, "summary");
        if (!summary.isEmpty()) {
            sb.append(" - ").append(summary);
        }

        String description = textOrEmpty(operation, "description");
        if (!description.isEmpty()) {
            sb.append("\nDescription: ").append(description);
        }

        JsonNode parameters = operation.get("parameters");
        if (parameters != null && parameters.isArray() && !parameters.isEmpty()) {
            sb.append("\nParameters:");
            for (JsonNode param : parameters) {
                sb.append("\n  - ").append(textOrEmpty(param, "name"));
                sb.append(" (").append(textOrEmpty(param, "in")).append(")");
                if (param.has("required") && param.get("required").asBoolean()) {
                    sb.append(" [required]");
                }
            }
        }

        JsonNode requestBody = operation.get("requestBody");
        if (requestBody != null) {
            sb.append("\nRequest Body: ").append(requestBody.toString());
        }

        return sb.toString();
    }

    private Map<String, Object> buildMetadata(String path, String method, JsonNode operation,
                                               String repoName, String team) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("repoName", repoName);
        metadata.put("team", team);
        metadata.put("path", path);
        metadata.put("method", method.toUpperCase());

        JsonNode tags = operation.get("tags");
        if (tags != null && tags.isArray()) {
            List<String> tagList = new ArrayList<>();
            tags.forEach(t -> tagList.add(t.asText()));
            metadata.put("tags", String.join(",", tagList));
        }

        return metadata;
    }

    private String textOrEmpty(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null ? value.asText() : "";
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew test --tests "com.example.llmdemo.service.OpenApiDocumentParserTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/example/llmdemo/service/OpenApiDocumentParser.java src/test/java/com/example/llmdemo/service/OpenApiDocumentParserTest.java
git commit -m "feat: add OpenAPI JSON to Document parser with endpoint-level chunking"
```

---

## Chunk 3: AI Config & RepoIndexService

### Task 6: AiConfig — VectorStore & ChatClient Setup

**Files:**
- Create: `src/main/java/com/example/llmdemo/config/AiConfig.java`
- Create: `src/main/java/com/example/llmdemo/config/VectorStorePersistence.java`

- [ ] **Step 1: Write AiConfig.java**

```java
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
```

Also create `src/main/java/com/example/llmdemo/config/VectorStorePersistence.java`:

```java
package com.example.llmdemo.config;

import org.springframework.ai.vectorstore.SimpleVectorStore;

import java.io.File;

public class VectorStorePersistence {

    private final SimpleVectorStore store;
    private final File file;

    public VectorStorePersistence(SimpleVectorStore store, File file) {
        this.store = store;
        this.file = file;
    }

    public void save() {
        file.getParentFile().mkdirs();
        store.save(file);
    }
}
```

Note: The `EmbeddingModel` bean is auto-configured by `spring-ai-starter-model-openai`. The `ChatModel` bean is also auto-configured. `ChatClient.Builder` is auto-configured and injectable. `VectorStorePersistence` is a simple helper to decouple `RepoIndexService` from `SimpleVectorStore` directly.

- [ ] **Step 2: Verify compilation**

Run: `./gradlew compileJava`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/example/llmdemo/config/AiConfig.java src/main/java/com/example/llmdemo/config/VectorStorePersistence.java
git commit -m "feat: add AI config with SimpleVectorStore and file persistence"
```

### Task 7: RepoIndexService

**Files:**
- Create: `src/main/java/com/example/llmdemo/service/RepoIndexService.java`
- Create: `src/test/java/com/example/llmdemo/service/RepoIndexServiceTest.java`

- [ ] **Step 1: Write the failing test**

```java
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

        // Should have deleted old documents then added new ones
        verify(vectorStore).delete(anyList());
        verify(vectorStore, times(2)).add(anyList());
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
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew test --tests "com.example.llmdemo.service.RepoIndexServiceTest"`
Expected: FAIL — RepoIndexService does not exist.

- [ ] **Step 3: Write RepoIndexService.java**

```java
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
        // Delete existing documents if re-registering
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
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew test --tests "com.example.llmdemo.service.RepoIndexServiceTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/example/llmdemo/service/RepoIndexService.java src/test/java/com/example/llmdemo/service/RepoIndexServiceTest.java
git commit -m "feat: add RepoIndexService with register, delete, and list operations"
```

---

## Chunk 4: Query Service

### Task 8: RepoQueryService

**Files:**
- Create: `src/main/java/com/example/llmdemo/service/RepoQueryService.java`
- Create: `src/test/java/com/example/llmdemo/service/RepoQueryServiceTest.java`

- [ ] **Step 1: Write the failing test**

```java
package com.example.llmdemo.service;

import com.example.llmdemo.dto.EndpointInfo;
import com.example.llmdemo.dto.QueryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.vectorstore.VectorStore;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RepoQueryServiceTest {

    @Mock
    private ChatModel chatModel;

    @Mock
    private VectorStore vectorStore;

    private RepoQueryService queryService;

    @BeforeEach
    void setUp() {
        ChatClient.Builder builder = ChatClient.builder(chatModel);
        queryService = new RepoQueryService(builder, vectorStore, 5, 0.7);
    }

    @Test
    void shouldCreateInstanceWithDependencies() {
        assertThat(queryService).isNotNull();
    }
}
```

Note: Full integration testing of the RAG pipeline requires a real LLM. Unit tests here verify construction and wiring. We will add an integration test in the final task.

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew test --tests "com.example.llmdemo.service.RepoQueryServiceTest"`
Expected: FAIL — RepoQueryService does not exist.

- [ ] **Step 3: Write RepoQueryService.java**

```java
package com.example.llmdemo.service;

import com.example.llmdemo.dto.EndpointInfo;
import com.example.llmdemo.dto.QueryResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RepoQueryService {

    private final ChatClient chatClient;
    private final VectorStore vectorStore;
    private final int topK;
    private final double similarityThreshold;

    private static final String SYSTEM_PROMPT_JSON = """
        You are an API search assistant. Based on the provided API documentation context,
        find the most relevant API endpoints for the user's question.

        Return your response as a JSON object with this exact structure:
        {
          "answer": null,
          "endpoints": [
            {
              "repoName": "the repository name",
              "method": "HTTP method",
              "path": "the API path",
              "summary": "brief summary",
              "description": "detailed description"
            }
          ]
        }

        Only include endpoints that are directly relevant. If no relevant endpoints found,
        return {"answer": "관련 API를 찾지 못했습니다.", "endpoints": []}.
        Respond in Korean when the user's question is in Korean.
        """;

    private static final String SYSTEM_PROMPT_TEXT = """
        You are an API search assistant. Based on the provided API documentation context,
        answer the user's question about API endpoints in a clear, natural way.
        Include the repository name, HTTP method, path, and a brief explanation.
        If no relevant endpoints are found, say "관련 API를 찾지 못했습니다."
        Respond in Korean when the user's question is in Korean.
        """;

    public RepoQueryService(
            ChatClient.Builder chatClientBuilder,
            VectorStore vectorStore,
            @Value("${app.search.top-k:5}") int topK,
            @Value("${app.search.similarity-threshold:0.7}") double similarityThreshold) {
        this.chatClient = chatClientBuilder.build();
        this.vectorStore = vectorStore;
        this.topK = topK;
        this.similarityThreshold = similarityThreshold;
    }

    public QueryResponse query(String question, String repoName, String responseType) {
        SearchRequest.Builder searchBuilder = SearchRequest.builder()
            .query(question)
            .topK(topK)
            .similarityThreshold(similarityThreshold);

        if (repoName != null && !repoName.isBlank()) {
            searchBuilder.filterExpression("repoName == '" + repoName + "'");
        }

        QuestionAnswerAdvisor advisor = QuestionAnswerAdvisor.builder(vectorStore)
            .searchRequest(searchBuilder.build())
            .build();

        String systemPrompt = "json".equalsIgnoreCase(responseType) ? SYSTEM_PROMPT_JSON : SYSTEM_PROMPT_TEXT;

        if ("json".equalsIgnoreCase(responseType)) {
            return chatClient.prompt()
                .system(systemPrompt)
                .user(question)
                .advisors(advisor)
                .call()
                .entity(QueryResponse.class);
        } else {
            String answer = chatClient.prompt()
                .system(systemPrompt)
                .user(question)
                .advisors(advisor)
                .call()
                .content();

            return new QueryResponse(answer, List.of());
        }
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew test --tests "com.example.llmdemo.service.RepoQueryServiceTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/example/llmdemo/service/RepoQueryService.java src/test/java/com/example/llmdemo/service/RepoQueryServiceTest.java
git commit -m "feat: add RepoQueryService with RAG-based natural language query"
```

---

## Chunk 5: REST Controllers & Error Handling

### Task 9: RepoController

**Files:**
- Create: `src/main/java/com/example/llmdemo/controller/RepoController.java`
- Create: `src/test/java/com/example/llmdemo/controller/RepoControllerTest.java`

- [ ] **Step 1: Write the failing test**

```java
package com.example.llmdemo.controller;

import com.example.llmdemo.domain.RepoInfo;
import com.example.llmdemo.service.RepoIndexService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RepoController.class)
class RepoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepoIndexService repoIndexService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldRegisterRepo() throws Exception {
        when(repoIndexService.register(eq("test-repo"), eq("Test"), eq("team-a"), any()))
            .thenReturn(new RepoInfo("test-repo", "Test", "team-a", List.of("doc-1"), 1));

        mockMvc.perform(post("/api/repos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "repoName": "test-repo",
                      "description": "Test",
                      "team": "team-a",
                      "openApiJson": {
                        "openapi": "3.0.0",
                        "paths": { "/test": { "get": { "summary": "Test" } } }
                      }
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.repoName").value("test-repo"))
            .andExpect(jsonPath("$.documentCount").value(1));
    }

    @Test
    void shouldListRepos() throws Exception {
        when(repoIndexService.listRepos())
            .thenReturn(List.of(new RepoInfo("repo-a", "A", "team", List.of(), 5)));

        mockMvc.perform(get("/api/repos"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].repoName").value("repo-a"))
            .andExpect(jsonPath("$[0].documentCount").value(5));
    }

    @Test
    void shouldDeleteRepo() throws Exception {
        when(repoIndexService.delete("test-repo")).thenReturn(true);

        mockMvc.perform(delete("/api/repos/test-repo"))
            .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturn404WhenDeletingNonExistentRepo() throws Exception {
        when(repoIndexService.delete("unknown")).thenReturn(false);

        mockMvc.perform(delete("/api/repos/unknown"))
            .andExpect(status().isNotFound());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew test --tests "com.example.llmdemo.controller.RepoControllerTest"`
Expected: FAIL — RepoController does not exist.

- [ ] **Step 3: Write RepoController.java**

```java
package com.example.llmdemo.controller;

import com.example.llmdemo.domain.RepoInfo;
import com.example.llmdemo.dto.ErrorResponse;
import com.example.llmdemo.dto.RepoListResponse;
import com.example.llmdemo.dto.RepoRegisterRequest;
import com.example.llmdemo.dto.RepoRegisterResponse;
import com.example.llmdemo.service.RepoIndexService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/repos")
public class RepoController {

    private final RepoIndexService repoIndexService;

    public RepoController(RepoIndexService repoIndexService) {
        this.repoIndexService = repoIndexService;
    }

    @PostMapping
    public ResponseEntity<?> register(@RequestBody RepoRegisterRequest request) {
        try {
            RepoInfo repoInfo = repoIndexService.register(
                request.repoName(),
                request.description(),
                request.team(),
                request.openApiJson()
            );
            return ResponseEntity.status(HttpStatus.CREATED)
                .body(new RepoRegisterResponse(repoInfo.repoName(), repoInfo.documentCount()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
    }

    @GetMapping
    public List<RepoListResponse> list() {
        return repoIndexService.listRepos().stream()
            .map(r -> new RepoListResponse(r.repoName(), r.description(), r.team(), r.documentCount()))
            .toList();
    }

    @DeleteMapping("/{repoName}")
    public ResponseEntity<Void> delete(@PathVariable String repoName) {
        boolean deleted = repoIndexService.delete(repoName);
        return deleted
            ? ResponseEntity.noContent().build()
            : ResponseEntity.notFound().build();
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew test --tests "com.example.llmdemo.controller.RepoControllerTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/example/llmdemo/controller/RepoController.java src/test/java/com/example/llmdemo/controller/RepoControllerTest.java
git commit -m "feat: add RepoController with register, list, and delete endpoints"
```

### Task 10: QueryController

**Files:**
- Create: `src/main/java/com/example/llmdemo/controller/QueryController.java`
- Create: `src/test/java/com/example/llmdemo/controller/QueryControllerTest.java`

- [ ] **Step 1: Write the failing test**

```java
package com.example.llmdemo.controller;

import com.example.llmdemo.dto.QueryResponse;
import com.example.llmdemo.service.RepoIndexService;
import com.example.llmdemo.service.RepoQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(QueryController.class)
class QueryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepoQueryService repoQueryService;

    @MockitoBean
    private RepoIndexService repoIndexService;

    @Test
    void shouldQueryWithTextResponse() throws Exception {
        when(repoQueryService.query("사용자 조회 API", null, "text"))
            .thenReturn(new QueryResponse("user-service의 GET /users를 사용하세요.", List.of()));

        mockMvc.perform(post("/api/query")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "question": "사용자 조회 API", "responseType": "text" }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.answer").value("user-service의 GET /users를 사용하세요."));
    }

    @Test
    void shouldReturn404WhenRepoNotFound() throws Exception {
        when(repoIndexService.exists("unknown")).thenReturn(false);

        mockMvc.perform(post("/api/query")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "question": "test", "repoName": "unknown", "responseType": "text" }
                    """))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error").exists());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew test --tests "com.example.llmdemo.controller.QueryControllerTest"`
Expected: FAIL — QueryController does not exist.

- [ ] **Step 3: Write QueryController.java**

```java
package com.example.llmdemo.controller;

import com.example.llmdemo.dto.ErrorResponse;
import com.example.llmdemo.dto.QueryRequest;
import com.example.llmdemo.dto.QueryResponse;
import com.example.llmdemo.service.RepoIndexService;
import com.example.llmdemo.service.RepoQueryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/query")
public class QueryController {

    private final RepoQueryService repoQueryService;
    private final RepoIndexService repoIndexService;

    public QueryController(RepoQueryService repoQueryService, RepoIndexService repoIndexService) {
        this.repoQueryService = repoQueryService;
        this.repoIndexService = repoIndexService;
    }

    @PostMapping
    public ResponseEntity<?> query(@RequestBody QueryRequest request) {
        if (request.repoName() != null && !request.repoName().isBlank()
                && !repoIndexService.exists(request.repoName())) {
            return ResponseEntity.status(404)
                .body(new ErrorResponse("Repository not found: " + request.repoName()));
        }

        try {
            String responseType = request.responseType() != null ? request.responseType() : "text";
            QueryResponse response = repoQueryService.query(request.question(), request.repoName(), responseType);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(502)
                .body(new ErrorResponse("LLM service unavailable"));
        }
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew test --tests "com.example.llmdemo.controller.QueryControllerTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/example/llmdemo/controller/QueryController.java src/test/java/com/example/llmdemo/controller/QueryControllerTest.java
git commit -m "feat: add QueryController with natural language query endpoint"
```

---

## Chunk 6: Final Wiring & Verification

### Task 11: Run All Tests & Fix Issues

**Files:** None new — fixing compilation/wiring issues if any.

- [ ] **Step 1: Run full test suite**

Run: `./gradlew test`
Expected: All tests pass.

- [ ] **Step 2: Fix any compilation or test failures**

Address issues discovered in Step 1. Common issues:
- Spring AI 2.x API differences (method signatures, builder patterns)
- Auto-configuration conflicts in tests (mock vs real beans)
- Import path changes for Spring AI 2.x packages

- [ ] **Step 3: Verify application starts** (requires OPENAI_API_KEY)

Run: `OPENAI_API_KEY=sk-test ./gradlew bootRun` (will fail to connect to OpenAI but should start the app context)
Expected: Application starts, endpoints are registered.

- [ ] **Step 4: Commit any fixes**

```bash
git add -A
git commit -m "fix: resolve compilation and test issues for Spring AI 2.x compatibility"
```

### Task 12: Manual Smoke Test (requires real API key)

**Files:** None

- [ ] **Step 1: Start the application**

```bash
export OPENAI_API_KEY=<your-key>
./gradlew bootRun
```

- [ ] **Step 2: Register a sample repo**

```bash
curl -X POST http://localhost:8080/api/repos \
  -H "Content-Type: application/json" \
  -d '{
    "repoName": "petstore",
    "description": "Petstore sample API",
    "team": "demo",
    "openApiJson": {
      "openapi": "3.0.0",
      "info": { "title": "Petstore", "version": "1.0.0" },
      "paths": {
        "/pets": {
          "get": { "summary": "List all pets", "description": "Returns all pets in the store", "tags": ["pets"] },
          "post": { "summary": "Create a pet", "description": "Creates a new pet in the store", "tags": ["pets"] }
        },
        "/pets/{petId}": {
          "get": { "summary": "Get pet by ID", "description": "Returns a single pet", "tags": ["pets"], "parameters": [{"name": "petId", "in": "path", "required": true}] }
        }
      }
    }
  }'
```

Expected: `201 Created` with `{ "repoName": "petstore", "documentCount": 3 }`

- [ ] **Step 3: List repos**

```bash
curl http://localhost:8080/api/repos
```

Expected: JSON array with petstore entry.

- [ ] **Step 4: Query in text mode**

```bash
curl -X POST http://localhost:8080/api/query \
  -H "Content-Type: application/json" \
  -d '{ "question": "펫 목록을 조회하려면 어떤 API를 써야 해?", "responseType": "text" }'
```

Expected: Natural language answer mentioning GET /pets.

- [ ] **Step 5: Query in JSON mode**

```bash
curl -X POST http://localhost:8080/api/query \
  -H "Content-Type: application/json" \
  -d '{ "question": "새로운 펫을 등록하는 API", "responseType": "json" }'
```

Expected: JSON response with POST /pets endpoint info.

- [ ] **Step 6: Final commit**

```bash
git add -A
git commit -m "chore: finalize Spring AI OpenAPI RAG service"
```
