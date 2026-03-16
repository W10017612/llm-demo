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
