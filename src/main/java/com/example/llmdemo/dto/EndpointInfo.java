package com.example.llmdemo.dto;

public record EndpointInfo(
    String repoName,
    String method,
    String path,
    String summary,
    String description
) {}
