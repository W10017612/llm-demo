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
