package com.example.llmdemo.domain;

import java.util.List;

public record RepoInfo(
    String repoName,
    String description,
    String team,
    List<String> documentIds,
    int documentCount
) {}
