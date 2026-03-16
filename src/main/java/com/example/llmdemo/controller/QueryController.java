package com.example.llmdemo.controller;

import com.example.llmdemo.dto.ErrorResponse;
import com.example.llmdemo.dto.QueryRequest;
import com.example.llmdemo.dto.QueryResponse;
import com.example.llmdemo.service.RepoIndexService;
import com.example.llmdemo.service.RepoQueryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
    public ResponseEntity<?> query(@Valid @RequestBody QueryRequest request) {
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
