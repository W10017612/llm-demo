package com.example.llmdemo.controller;

import com.example.llmdemo.domain.RepoInfo;
import com.example.llmdemo.service.RepoIndexService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class RepoControllerTest {

    @Mock
    private RepoIndexService repoIndexService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        RepoController controller = new RepoController(repoIndexService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
            .build();
    }

    @Test
    void shouldRegisterRepo() throws Exception {
        when(repoIndexService.register(eq("test-repo"), eq("Test"), eq("team-a"), any()))
            .thenReturn(new RepoInfo("test-repo", "Test", "team-a", List.of("doc-1"), 1));

        String openApiJson = objectMapper.writeValueAsString(
            objectMapper.createObjectNode()
                .put("openapi", "3.0.0")
                .set("paths", objectMapper.createObjectNode()
                    .set("/test", objectMapper.createObjectNode()
                        .set("get", objectMapper.createObjectNode().put("summary", "Test")))));

        String requestBody = objectMapper.writeValueAsString(
            objectMapper.createObjectNode()
                .put("repoName", "test-repo")
                .put("description", "Test")
                .put("team", "team-a")
                .put("openApiJson", openApiJson));

        mockMvc.perform(post("/api/repos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.repoName").value("test-repo"))
            .andExpect(jsonPath("$.documentCount").value(1));
    }

    @Test
    void shouldListRepos() throws Exception {
        when(repoIndexService.listRepos())
            .thenReturn(List.of(new RepoInfo("repo-a", "A", "team", List.of(), 5)));

        mockMvc.perform(get("/api/repos"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].repoName").value("repo-a"))
            .andExpect(jsonPath("$[0].documentCount").value(5));
    }

    @Test
    void shouldDeleteRepo() throws Exception {
        when(repoIndexService.delete("test-repo")).thenReturn(true);

        mockMvc.perform(delete("/api/repos/test-repo"))
            .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturn404WhenDeletingNonExistentRepo() throws Exception {
        when(repoIndexService.delete("unknown")).thenReturn(false);

        mockMvc.perform(delete("/api/repos/unknown"))
            .andExpect(status().isNotFound());
    }
}
