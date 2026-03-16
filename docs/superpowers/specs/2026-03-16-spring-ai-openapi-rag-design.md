# Spring AI OpenAPI RAG Service Design

## Overview

회사의 백엔드 레포 정보(메타데이터 + OpenAPI/Swagger JSON)를 벡터 저장소에 저장하고,
자연어 질의를 통해 관련 API endpoint 정보를 검색하는 Spring AI 기반 RAG 서비스.

## Tech Stack

- Java 21
- Spring Boot 4.0.3 (Spring Framework 7.0)
- Spring AI 2.0.0-M2 (milestone)
- OpenAI (gpt-4o-mini default)
- SimpleVectorStore (추후 PGVector 전환 가능)
- Gradle Kotlin DSL (Gradle 8.14+)

## Project Structure

```
llm-demo/
├── build.gradle.kts
├── settings.gradle.kts
├── src/main/java/com/example/llmdemo/
│   ├── LlmDemoApplication.java
│   ├── config/
│   │   └── AiConfig.java
│   ├── domain/
│   │   └── RepoInfo.java
│   ├── service/
│   │   ├── OpenApiDocumentParser.java
│   │   ├── RepoIndexService.java
│   │   └── RepoQueryService.java
│   ├── controller/
│   │   ├── RepoController.java
│   │   └── QueryController.java
│   └── dto/
│       ├── RepoRegisterRequest.java
│       ├── QueryRequest.java
│       └── QueryResponse.java
├── src/main/resources/
│   └── application.yml
└── src/test/java/...
```

## Data Flow

### Registration Flow

```
POST /api/repos
  { repoName, description, team, openApiJson }
       |
  OpenApiDocumentParser: paths 순회 -> endpoint별 Document 생성
    - content: "GET /users - 사용자 목록 조회. parameters: ..."
    - metadata: { repoName, team, method, path, tags }
       |
  RepoIndexService: VectorStore에 Document 리스트 저장
```

### Query Flow

```
POST /api/query
  { question, repoName(optional), responseType: "json"|"text" }
       |
  QuestionAnswerAdvisor: VectorStore.similaritySearch -> 관련 Documents
       |
  ChatClient: 시스템 프롬프트 + 검색 결과 + 사용자 질문 -> LLM 호출
       |
  responseType에 따라 JSON 구조화 또는 자연어 텍스트 응답
```

## Key Components

### RepoInfo (domain)

레포 메타데이터를 담는 record. `ConcurrentHashMap<String, RepoInfo>`로 인메모리 관리.

```java
public record RepoInfo(
    String repoName,
    String description,
    String team,
    List<String> documentIds,  // VectorStore에 저장된 Document ID 목록
    int documentCount
)
```

- `documentIds`를 보관하여 재등록/삭제 시 기존 Document를 VectorStore에서 제거 가능

### OpenApiDocumentParser

OpenAPI JSON의 `paths` 객체를 순회하여 각 path + method 조합을 개별 Document로 변환.

- input: `JsonNode` (파싱된 OpenAPI JSON 객체)
- content: path, method, summary, description, parameters, responses를 사람이 읽기 좋게 포맷
- metadata: repoName, team, tags, path, method (필터링용)

### AiConfig

```java
// Spring AI 2.x builder pattern
SimpleVectorStore vectorStore = SimpleVectorStore.builder(embeddingModel).build();

// 파일 persistence: 시작 시 load, 등록 시 save
File storeFile = new File(persistPath);
if (storeFile.exists()) {
    vectorStore.load(storeFile);
}
```

- VectorStore 인터페이스로 추상화하여 추후 PGVector 전환 용이
- 앱 시작 시 파일에서 load, 등록/삭제 시 파일에 save

### RepoIndexService

- 등록: OpenApiDocumentParser로 Document 생성 -> VectorStore에 저장 -> RepoInfo에 documentIds 기록 -> 파일 save
- 재등록: 기존 documentIds로 VectorStore.delete() 호출 후 새로 등록
- 삭제: documentIds로 VectorStore.delete() 호출, RepoInfo 제거

### RepoQueryService

- ChatClient + QuestionAnswerAdvisor를 사용한 RAG
- repoName 필터 적용:
  ```java
  SearchRequest.builder()
      .query(question)
      .topK(5)
      .similarityThreshold(0.7)
      .filterExpression("repoName == 'user-service'")
      .build()
  ```
- responseType "json": ChatClient.prompt().call().entity(QueryResponse.class) 로 구조화 출력
- responseType "text": ChatClient.prompt().call().content() 로 자연어 출력

## API Specification

### POST /api/repos - Register Repository

동일한 repoName으로 재등록 시 기존 Document를 삭제 후 새로 등록 (upsert 방식).

Request:
```json
{
  "repoName": "user-service",
  "description": "사용자 관리 서비스",
  "team": "platform",
  "openApiJson": { ... OpenAPI 3.0 JSON 객체 (문자열이 아닌 JSON 객체) ... }
}
```

Response: 201 Created
```json
{
  "repoName": "user-service",
  "documentCount": 15
}
```

### GET /api/repos - List Repositories

Response:
```json
[
  { "repoName": "user-service", "description": "사용자 관리 서비스", "team": "platform", "documentCount": 15 }
]
```

### POST /api/query - Natural Language Query

Request:
```json
{
  "question": "사용자 목록을 조회하는 API가 뭐야?",
  "repoName": null,
  "responseType": "json"
}
```

Response (responseType: "json"):
```json
{
  "answer": null,
  "endpoints": [
    {
      "repoName": "user-service",
      "method": "GET",
      "path": "/users",
      "summary": "사용자 목록 조회",
      "description": "등록된 사용자의 목록을 페이지네이션으로 조회합니다."
    }
  ]
}
```

Response (responseType: "text"):
```json
{
  "answer": "사용자 목록을 조회하려면 user-service의 GET /users 엔드포인트를 사용하시면 됩니다. ...",
  "endpoints": []
}
```

## Dependencies (build.gradle.kts)

```kotlin
plugins {
    java
    id("org.springframework.boot") version "4.0.3"
    id("io.spring.dependency-management") version "1.1.7"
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
```

## Configuration (application.yml)

```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}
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
```

## Delete Repository

### DELETE /api/repos/{repoName}

- RepoInfo에서 documentIds 조회 -> VectorStore.delete(documentIds) -> RepoInfo 제거
- Response: 204 No Content
- repoName이 없으면: 404 Not Found

## Error Handling

| 상황 | HTTP Status | 응답 |
|------|-------------|------|
| openApiJson이 유효하지 않은 JSON | 400 Bad Request | `{ "error": "Invalid OpenAPI JSON" }` |
| openApiJson에 paths가 없음 | 400 Bad Request | `{ "error": "No paths found in OpenAPI spec" }` |
| 질의 시 repoName에 해당하는 레포 없음 | 404 Not Found | `{ "error": "Repository not found: {name}" }` |
| LLM 호출 실패/타임아웃 | 502 Bad Gateway | `{ "error": "LLM service unavailable" }` |
| 검색 결과 없음 | 200 OK | `{ "answer": "관련 API를 찾지 못했습니다.", "endpoints": [] }` |

## Search Configuration

```yaml
app:
  search:
    top-k: 5
    similarity-threshold: 0.7
```

## Notes

- Spring AI 2.0.0-M2는 마일스톤 릴리즈 (GA 예정: 2026-05-28). API가 변경될 수 있음.
- SimpleVectorStore는 인메모리 기반으로 프로토타입 용도. 프로덕션에서는 PGVector 등으로 전환 필요.
- OpenAI 기본 모델이 2.x에서 gpt-5-mini로 변경됨. 명시적으로 gpt-4o-mini 설정.
