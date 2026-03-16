package com.example.llmdemo.service;

import com.example.llmdemo.dto.QueryResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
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
        SearchRequest.Builder searchBuilder = new SearchRequest.Builder()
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
