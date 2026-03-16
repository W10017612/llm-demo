package com.example.llmdemo.dto;

import java.util.List;

public record QueryResponse(
    String answer,
    List<EndpointInfo> endpoints
) {}
