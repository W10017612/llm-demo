package com.example.llmdemo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RepoRegisterRequest(
    @NotBlank String repoName,
    @NotBlank String description,
    @NotBlank String team,
    @NotNull String openApiJson
) {}
