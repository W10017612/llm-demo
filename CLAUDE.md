# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 빌드 및 실행

```bash
# 빌드
./gradlew build

# 실행 (OPENAI_API_KEY 환경변수 필요)
OPENAI_API_KEY=sk-... ./gradlew bootRun

# 전체 테스트
./gradlew test

# 단일 테스트 클래스 실행
./gradlew test --tests "com.example.llmdemo.service.RepoIndexServiceTest"

# 단일 테스트 메서드 실행
./gradlew test --tests "com.example.llmdemo.service.RepoIndexServiceTest.shouldRegisterRepoAndStoreDocuments"
```

## 아키텍처

백엔드 레포의 OpenAPI 스펙을 벡터 저장소에 인덱싱하고, 자연어 질의로 관련 API 엔드포인트를 검색하는 Spring AI 기반 RAG 서비스.

**기술 스택:** Java 21, Spring Boot 4.0.3, Spring AI 2.0.0-M2 (마일스톤), OpenAI (gpt-4o-mini + text-embedding-3-small), Gradle Kotlin DSL

### 핵심 흐름

1. **등록** (`POST /api/repos`): 레포 메타데이터 + OpenAPI JSON 수신 → `OpenApiDocumentParser`가 각 path+method 조합을 메타데이터(repoName, team, method, path, tags) 포함 `Document`로 변환 → `VectorStore`에 저장 → `RepoInfo`에 documentIds 보관 (삭제/재등록용)
2. **질의** (`POST /api/query`): 자연어 질문 → `QuestionAnswerAdvisor`가 VectorStore 유사도 검색 수행 → 검색 결과를 ChatClient에 RAG 컨텍스트로 전달 → `responseType` 파라미터에 따라 구조화 JSON 또는 자연어 텍스트 응답

### 주요 설계 결정

- **인메모리 레포 레지스트리**: `RepoIndexService`에서 `ConcurrentHashMap<String, RepoInfo>`로 관리 — DB 없음, 재시작 시 레포 메타데이터 유실 (벡터 저장소는 `./data/vector-store.json`에 파일 영속화되지만 레포 메타데이터는 아님)
- **재등록 시 Upsert**: 동일 repoName으로 재등록하면 저장된 `documentIds`로 기존 Document를 VectorStore에서 삭제 후 새로 등록
- **SimpleVectorStore 파일 영속화**: `AiConfig`에서 앱 시작 시 파일 load, `VectorStorePersistence`가 등록/삭제마다 save. `VectorStore` 인터페이스 추상화로 향후 PGVector 전환 용이
- **Spring AI 2.0.0-M2 API**: 빌더 패턴 사용 (`SimpleVectorStore.builder()`, `SearchRequest.Builder`, `QuestionAnswerAdvisor.builder()`). 마일스톤 릴리즈로 GA(2026-05-28 예정) 전 API 변경 가능
- **필터 표현식**: 질의 시 `filterExpression("repoName == 'name'")`으로 특정 레포 필터링 가능

### 테스트

Mockito (`@ExtendWith(MockitoExtension.class)`) 기반. `VectorStore`와 `VectorStorePersistence`는 mock, `OpenApiDocumentParser`는 실제 인스턴스 사용. 단언문은 AssertJ 사용.
