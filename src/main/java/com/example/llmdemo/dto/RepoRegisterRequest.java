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
