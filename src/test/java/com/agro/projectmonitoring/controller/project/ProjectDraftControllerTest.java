package com.agro.projectmonitoring.controller.project;

import com.agro.projectmonitoring.dto.request.project.CreateProjectDraftRequest;
import com.agro.projectmonitoring.entity.project.Project;
import com.agro.projectmonitoring.enums.ProjectEntryType;
import com.agro.projectmonitoring.mapper.project.ProjectDraftMapper;
import com.agro.projectmonitoring.service.ProjectDraftService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProjectDraftControllerTest {
    private static final String ROOT = "/api/v1/project-drafts";
    private final ProjectDraftService service = mock(ProjectDraftService.class);
    private final Jwt jwt = Jwt.withTokenValue("test").header("alg", "RS256").subject("admin").build();
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ProjectDraftController(service))
            .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver()).build();

    @org.junit.jupiter.api.BeforeEach
    void login() {
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @org.junit.jupiter.api.AfterEach
    void logout() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void emptyPostStartsDraft() throws Exception {
        var response = ProjectDraftMapper.toResponse(Project.draft(null, null, false, UUID.randomUUID()));
        when(service.create(jwt, new CreateProjectDraftRequest(null, null, false))).thenReturn(response);
        mvc.perform(post(ROOT)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.submissionStatus").value("DRAFT"))
                .andExpect(jsonPath("$.data.csr").value(false));
    }

    @Test
    void rejectsOverlongName() throws Exception {
        mvc.perform(post(ROOT).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectName\":\"" + "a".repeat(256) + "\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void routesListResumeAndDiscard() throws Exception {
        UUID id = UUID.randomUUID();
        var result = ProjectDraftMapper.toResponse(Project.draft("Canal", ProjectEntryType.EXISTING,
                true, UUID.randomUUID()));
        when(service.list(jwt, 0, 20)).thenReturn(new PageImpl<>(List.of(result), PageRequest.of(0, 20), 1));
        when(service.resume(jwt, id)).thenReturn(result);
        mvc.perform(get(ROOT)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].projectName").value("Canal"));
        mvc.perform(get(ROOT + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.csr").value(true));
        mvc.perform(delete(ROOT + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        verify(service).discard(jwt, id);
    }
}
