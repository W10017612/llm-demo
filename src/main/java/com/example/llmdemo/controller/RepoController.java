package com.example.llmdemo.controller;

import com.example.llmdemo.domain.RepoInfo;
import com.example.llmdemo.dto.ErrorResponse;
import com.example.llmdemo.dto.RepoListResponse;
import com.example.llmdemo.dto.RepoRegisterRequest;
import com.example.llmdemo.dto.RepoRegisterResponse;
import com.example.llmdemo.service.RepoIndexService;
import jakarta.validation.Valid;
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
    public ResponseEntity<?> register(@Valid @RequestBody RepoRegisterRequest request) {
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
