package com.example.llmdemo.controller;

import com.example.llmdemo.dto.QueryResponse;
import com.example.llmdemo.service.RepoIndexService;
import com.example.llmdemo.service.RepoQueryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class QueryControllerTest {

    @Mock
    private RepoQueryService repoQueryService;

    @Mock
    private RepoIndexService repoIndexService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        QueryController controller = new QueryController(repoQueryService, repoIndexService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
            .build();
    }

    @Test
    void shouldQueryWithTextResponse() throws Exception {
        when(repoQueryService.query("사용자 조회 API", null, "text"))
            .thenReturn(new QueryResponse("user-service의 GET /users를 사용하세요.", List.of()));

        mockMvc.perform(post("/api/query")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "question": "사용자 조회 API", "responseType": "text" }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.answer").value("user-service의 GET /users를 사용하세요."));
    }

    @Test
    void shouldReturn404WhenRepoNotFound() throws Exception {
        when(repoIndexService.exists("unknown")).thenReturn(false);

        mockMvc.perform(post("/api/query")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "question": "test", "repoName": "unknown", "responseType": "text" }
                    """))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error").exists());
    }
}
