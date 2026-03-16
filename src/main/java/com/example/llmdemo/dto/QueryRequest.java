package com.example.llmdemo.dto;

import jakarta.validation.constraints.NotBlank;

public record QueryRequest(
    @NotBlank String question,
    String repoName,
    String responseType  // "json" or "text", default "text"
) {}
