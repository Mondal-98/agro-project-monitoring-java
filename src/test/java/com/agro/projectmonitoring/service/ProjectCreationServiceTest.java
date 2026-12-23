package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.controller.project.ProjectCreationController;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.entity.project.Project;
import com.agro.projectmonitoring.enums.*;
import com.agro.projectmonitoring.exception.GlobalExceptionHandler;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.*;
import com.agro.projectmonitoring.repository.project.ProjectRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.*;

import java.time.*;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProjectCreationServiceTest {
    private final ProjectRepository projects = mock(ProjectRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final DivisionRepository division = mock(DivisionRepository.class);
    private final SchemeRepository scheme = mock(SchemeRepository.class);
    private final OrderingAuthorityRepository orderingAuthority = mock(OrderingAuthorityRepository.class);
    private final ExecutingAgencyRepository executingAgency = mock(ExecutingAgencyRepository.class);
    private final UUID id = UUID.randomUUID();
    private final UUID admin = UUID.randomUUID();
    private final UUID creator = UUID.randomUUID();
    private final User actor = mock(User.class);
    private final Project draft = Project.draft("Old", ProjectEntryType.EXISTING, true, creator);
    private Jwt jwt;
    private MockMvc mvc;
    private final ProjectCodeGenerator codes = mock(ProjectCodeGenerator.class);
    private final DocumentTypeRepository documentTypes = mock(DocumentTypeRepository.class);

    @BeforeEach
    void setup() {
        jwt = Jwt.withTokenValue("test").header("alg", "RS256").claim("userId", admin.toString()).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        when(users.findById(admin)).thenReturn(Optional.of(actor));
        when(actor.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(actor.getId()).thenReturn(admin);
        when(actor.getRole()).thenReturn(Role.CMD);
        ReflectionTestUtils.setField(draft, "version", 3L);
        when(projects.findLockedByIdAndSubmissionStatus(id, ProjectSubmissionStatus.DRAFT))
                .thenReturn(Optional.of(draft));
        when(projects.saveAndFlush(draft)).thenReturn(draft);
        var clock = Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneId.of("Asia/Kolkata"));
        var service = new ProjectCreationService(projects, users, new FinancialYearService(users, clock, 2000, 1),
                division, scheme, orderingAuthority, executingAgency);
        var validator = new ProjectSubmissionValidator(new FinancialYearService(users, clock, 2000, 1),
                division, scheme, orderingAuthority, executingAgency, users, documentTypes);
        var submission = new ProjectSubmissionService(service, projects, validator, codes);
        when(projects.findByIdAndSubmissionStatus(id, ProjectSubmissionStatus.DRAFT)).thenReturn(Optional.of(draft));
        mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders
                .standaloneSetup(new ProjectCreationController(service, submission))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver()).build();
    }

    @AfterEach
    void logout() {
        SecurityContextHolder.clearContext();
    }

    private ResultActions submit(long version) throws Exception {
        return mvc.perform(post("/api/v1/project-creation/{id}/submit", id)
                .contentType(MediaType.APPLICATION_JSON).content("{\"version\":" + version + "}"));
    }

    @Test
    void reviewAndSubmitReportErrorsWithoutAllocatingCode() throws Exception {
        mvc.perform(get("/api/v1/project-creation/{id}/review", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.project.csr").value(true))
                .andExpect(jsonPath("$.data.validationErrors.locations").exists())
                .andExpect(jsonPath("$.data.validationErrors.financial").exists());
        submit(3).andExpect(status().isBadRequest()).andExpect(jsonPath("$.validationErrors.timeline").exists());
        submit(2).andExpect(status().isConflict());
        when(actor.getRole()).thenReturn(Role.EE);
        submit(3).andExpect(status().isForbidden());
        verifyNoInteractions(codes);
        assertEquals(ProjectSubmissionStatus.DRAFT, draft.getSubmissionStatus());
    }

    @Test
    void submitsHistoricalCompletedProjectWithOutstandingPayments() throws Exception {
        var key = UUID.randomUUID();
        for (MasterRepository<?> repo : java.util.List.<MasterRepository<?>>of(
                division, scheme, orderingAuthority, executingAgency)) {
            when(repo.existsByIdAndActiveTrue(key)).thenReturn(true);
        }
        draft.saveBasicInfo(new Project.BasicInfo(ProjectEntryType.EXISTING, true, "Road", null,
                "2023-24", ProjectPriority.NORMAL, null, key, null, key, key, key), creator);
        draft.replaceLocations(java.util.List.of(new com.agro.projectmonitoring.entity.project.ProjectLocation(
                "West Bengal", "Howrah", "Panchla", null, null, null, null, "Road", "711322",
                null, null, true)), creator);
        var officers = new java.util.EnumMap<Role, UUID>(Role.class);
        for (Role role : Role.values()) {
            if (!role.isProjectOfficer()) continue;
            var user = mock(User.class);
            var userId = UUID.randomUUID();
            when(user.getRole()).thenReturn(role);
            when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
            when(users.findById(userId)).thenReturn(Optional.of(user));
            officers.put(role, userId);
        }
        draft.replaceOfficers(officers, creator);
        financial("""
                {"version":3,"sanctionedAmount":100,"receivedFunds":60,"initialExpenditure":40,
                 "workOrderValue":95,"sanctionOrderNumber":"A1","sanctionOrderDate":"2023-05-01"}
                """).andExpect(status().isOk());
        timeline("""
                {"version":3,"projectStatus":"COMPLETED","workOrderStartDate":"2023-05-02",
                 "expectedCompletionDate":"2023-09-01","progressAsOfDate":"2023-08-31",
                 "physicalProgress":90,"financialProgress":40}
                """).andExpect(status().isOk());
        submit(3).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors['timeline.physicalProgress']").exists())
                .andExpect(jsonPath("$.validationErrors['timeline.actualCompletionDate']").exists());
        timeline("""
                {"version":3,"physicalProgress":100,"actualCompletionDate":"2023-08-31"}
                """).andExpect(status().isOk());
        mvc.perform(get("/api/v1/project-creation/{id}/review", id))
                .andExpect(jsonPath("$.data.validationErrors").isEmpty());
        when(scheme.existsByIdAndActiveTrue(key)).thenReturn(false);
        submit(3).andExpect(status().isBadRequest()).andExpect(jsonPath("$.validationErrors.schemeId").exists());
        verifyNoInteractions(codes);
        when(scheme.existsByIdAndActiveTrue(key)).thenReturn(true);
        when(codes.next("2023-24")).thenReturn("WBAIC-PRJ-2023-0001");
        submit(3).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.projectCode").value("WBAIC-PRJ-2023-0001"))
                .andExpect(jsonPath("$.data.submissionStatus").value("SUBMITTED"))
                .andExpect(jsonPath("$.data.createdBy").value(creator.toString()))
                .andExpect(jsonPath("$.data.updatedBy").value(admin.toString()));
        assertThrows(IllegalStateException.class, () -> draft.discard(admin));
        assertThrows(IllegalStateException.class, () -> draft.submit("second", admin));
    }

    private ResultActions officers(String json) throws Exception {
        return mvc.perform(put("/api/v1/project-creation/{id}/officers", id)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"PROJECT_HEAD", "EE", "AE", "JE"})
    void savesAndClearsActiveOfficer(Role role) throws Exception {
        UUID officerId = UUID.randomUUID();
        var officer = mock(User.class);
        when(users.findById(officerId)).thenReturn(Optional.of(officer));
        when(officer.getRole()).thenReturn(role);
        when(officer.getStatus()).thenReturn(UserStatus.ACTIVE);
        String selection = """
                {"role":"%s","officerId":"%s"}
                """.formatted(role, officerId);
        officers("""
                {"version":3,"officers":[%s]}
                """.formatted(selection)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.officers[0].officerId").value(officerId.toString()))
                .andExpect(jsonPath("$.data.officers[0].role").value(role.name()))
                .andExpect(jsonPath("$.data.updatedBy").value(admin.toString()));
        officers("""
                {"version":3,"officers":[%s,%s]}
                """.formatted(selection, selection)).andExpect(status().isBadRequest());
        assertEquals(officerId, draft.getOfficers().get(role));
        officers("""
                {"version":3,"officers":[]}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.data.officers").isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"INACTIVE,EE", "LOCKED,EE", "ACTIVE,JE"})
    void rejectsInvalidReplacements(UserStatus state, Role role) throws Exception {
        UUID previous = UUID.randomUUID();
        draft.replaceOfficers(java.util.Map.of(Role.EE, previous), creator);
        UUID candidate = UUID.randomUUID();
        var officer = mock(User.class);
        when(users.findById(candidate)).thenReturn(Optional.of(officer));
        when(officer.getRole()).thenReturn(role);
        when(officer.getStatus()).thenReturn(state);
        officers("""
                {"version":3,"officers":[{"role":"EE","officerId":"%s"}]}
                """.formatted(candidate)).andExpect(status().isBadRequest());
        assertEquals(previous, draft.getOfficers().get(Role.EE));
        verify(projects, never()).saveAndFlush(draft);
    }

    @Test
    void checksOfficerRequestAndAccess() throws Exception {
        officers("""
                {"version":3,"officers":[{"role":"CMD","officerId":"%s"}]}
                """.formatted(admin)).andExpect(status().isBadRequest());
        officers("""
                {"version":3,"officers":[{"role":"AE","officerId":"%s"}]}
                """.formatted(UUID.randomUUID())).andExpect(status().isBadRequest());
        officers("""
                {"version":3,"officers":[null]}
                """).andExpect(status().isBadRequest());
        officers("""
                {"version":2,"officers":[]}
                """).andExpect(status().isConflict());
        when(actor.getRole()).thenReturn(Role.PROJECT_HEAD);
        officers("""
                {"version":3,"officers":[]}
                """).andExpect(status().isForbidden());
        verify(projects, never()).saveAndFlush(draft);
    }

    private ResultActions timeline(String json) throws Exception {
        return mvc.perform(put("/api/v1/project-creation/{id}/timeline", id)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @ParameterizedTest
    @CsvSource({"DAILY,2024-02-01", "WEEKLY,2024-02-07", "FORTNIGHTLY,2024-02-14",
            "MONTHLY,2024-02-29", "QUARTERLY,2024-04-30"})
    void calculatesReportingDates(String frequency, String due) throws Exception {
        timeline("""
                {"version":3,"projectStatus":"ONGOING","workOrderStartDate":"2024-01-01",
                 "expectedCompletionDate":"2024-02-01","progressAsOfDate":"2024-01-31",
                 "reportingFrequency":"%s","physicalProgress":45.25,"financialProgress":35}
                """.formatted(frequency)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.timeline.durationDays").value(31))
                .andExpect(jsonPath("$.data.timeline.nextDueDate").value(due))
                .andExpect(jsonPath("$.data.updatedBy").value(admin.toString()));
        timeline("""
                {"version":3,"projectStatus":"COMPLETED","actualCompletionDate":"2024-01-31",
                 "physicalProgress":100,"expectedCompletionDate":null}
                """).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.timeline.nextDueDate").doesNotExist())
                .andExpect(jsonPath("$.data.timeline.durationDays").doesNotExist())
                .andExpect(jsonPath("$.data.timeline.financialProgress").value(35))
                .andExpect(jsonPath("$.data.submissionStatus").value("DRAFT"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "100.01", "1.234"})
    void validatesProgress(String value) throws Exception {
        timeline("""
                {"version":3,"physicalProgress":%s}
                """.formatted(value)).andExpect(status().isBadRequest());
        timeline("""
                {"version":3,"financialProgress":%s}
                """.formatted(value)).andExpect(status().isBadRequest());
        verifyNoInteractions(projects);
    }

    @Test
    void validatesTimelineAgainstSavedDates() throws Exception {
        timeline("""
                {"version":3,"workOrderStartDate":"2025-01-01"}
                """).andExpect(status().isOk());
        timeline("""
                {"version":3,"expectedCompletionDate":"2024-12-31"}
                """).andExpect(status().isBadRequest());
        assertNull(draft.getTimeline().expectedCompletionDate());
    }

    @Test
    void timelineRequiresCurrentVersionAndAdmin() throws Exception {
        timeline("{\"version\":2}").andExpect(status().isConflict());
        when(actor.getRole()).thenReturn(Role.JE);
        timeline("{\"version\":3}").andExpect(status().isForbidden());
        verify(projects, never()).saveAndFlush(draft);
    }

    private ResultActions financial(String json) throws Exception {
        return mvc.perform(put("/api/v1/project-creation/{id}/financial", id)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void financialEditsPreserveOmittedFieldsAndClearExplicitNulls() throws Exception {
        financial("""
                {"version":3,"sanctionedAmount":150,"receivedFunds":100.25,"initialExpenditure":30,
                 "workOrderValue":135,"sanctionOrderNumber":" A1 ","sanctionOrderDate":"2025-02-01"}
                """).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.financial.balance").value(70.25))
                .andExpect(jsonPath("$.data.financial.pendingFund").value(49.75))
                .andExpect(jsonPath("$.data.financial.sanctionOrderNumber").value("A1"))
                .andExpect(jsonPath("$.data.updatedBy").value(admin.toString()));
        financial("""
                {"version":3,"receivedFunds":null}
                """).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.financial.balance").doesNotExist())
                .andExpect(jsonPath("$.data.financial.receivedFunds").doesNotExist())
                .andExpect(jsonPath("$.data.financial.workOrderValue").value(135));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "0.001", "100000000000000000"})
    void rejectsInvalidAmounts(String amount) throws Exception {
        financial("""
                {"version":3,"receivedFunds":%s}
                """.formatted(amount)).andExpect(status().isBadRequest());
        verifyNoInteractions(projects);
    }

    @Test
    void financialRequiresCurrentVersionAndAdmin() throws Exception {
        financial("{\"version\":2}").andExpect(status().isConflict());
        when(actor.getRole()).thenReturn(Role.JE);
        financial("{\"version\":3}").andExpect(status().isForbidden());
        verify(projects, never()).saveAndFlush(draft);
    }

    private ResultActions locations(String json) throws Exception {
        return mvc.perform(put("/api/v1/project-creation/{id}/locations", id)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void savesReplacesAndClearsOrderedLocations() throws Exception {
        locations("""
                {"version":3,"locations":[
                  {"state":" West Bengal ","district":"Howrah","block":"Panchla","primary":true,
                   "gramPanchayat":"Jujarsaha","village":"Mauza","panchayatSamity":"Panchla",
                   "siteName":"Canal","pinCode":"711302","latitude":22.5958,"longitude":88.2636},
                  {"municipality":"Howrah"}]}
                """).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.locations[0].state").value("West Bengal"))
                .andExpect(jsonPath("$.data.locations[0].primary").value(true))
                .andExpect(jsonPath("$.data.locations[1].municipality").value("Howrah"))
                .andExpect(jsonPath("$.data.updatedBy").value(admin.toString()))
                .andExpect(jsonPath("$.data.projectName").value("Old"));
        var resumed = new ProjectDraftService(projects, users);
        when(projects.findByIdAndSubmissionStatus(id, ProjectSubmissionStatus.DRAFT))
                .thenReturn(Optional.of(draft));
        assertEquals(2, resumed.resume(jwt, id).locations().size());
        locations("""
                {"version":3,"locations":[{"siteName":"New site","pinCode":""}]}
                """).andExpect(status().isOk());
        assertEquals(1, draft.getLocations().size());
        assertEquals("New site", draft.getLocations().getFirst().siteName());
        locations("{\"version\":3,\"locations\":[]}").andExpect(status().isOk());
        assertTrue(draft.getLocations().isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "[null]", "[{\"primary\":true},{\"primary\":true}]",
            "[{\"latitude\":10}]", "[{\"longitude\":10}]", "[{\"pinCode\":\"12A456\"}]",
            "[{\"latitude\":91,\"longitude\":0}]", "[{\"latitude\":0,\"longitude\":-181}]"})
    void rejectsInvalidLocations(String sites) throws Exception {
        locations("{\"version\":3,\"locations\":" + sites + "}").andExpect(status().isBadRequest());
        verify(projects, never()).saveAndFlush(any(Project.class));
    }

    @Test
    void protectsLocationWrites() throws Exception {
        String body = "{\"version\":3,\"locations\":[]}";
        when(actor.getRole()).thenReturn(Role.EE);
        locations(body).andExpect(status().isForbidden());
        when(actor.getRole()).thenReturn(Role.DEVELOPER_ADMIN);
        locations("{\"version\":2,\"locations\":[]}").andExpect(status().isConflict());
        when(projects.findLockedByIdAndSubmissionStatus(id, ProjectSubmissionStatus.DRAFT))
                .thenReturn(Optional.empty());
        locations(body).andExpect(status().isNotFound());
        verify(projects, never()).saveAndFlush(any(Project.class));
    }

    @Test
    void optionalProjectTypeAcceptsFreeTextAndSupportsPartialUpdates() throws Exception {
        save("""
                {"version":3,"projectType":"  Rural irrigation / pilot  "}
                """).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.projectType").value("Rural irrigation / pilot"));
        save("{\"version\":3}").andExpect(jsonPath("$.data.projectType").value("Rural irrigation / pilot"));
        save("""
                {"version":3,"projectType":"%s"}
                """.formatted("a".repeat(151))).andExpect(status().isBadRequest());
        save("""
                {"version":3,"projectType":"  "}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.data.projectType").doesNotExist());
        save("""
                {"version":3,"projectType":"Canal"}
                """).andExpect(status().isOk());
        save("""
                {"version":3,"projectType":null}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.data.projectType").doesNotExist());
    }

    private ResultActions save(String json) throws Exception {
        return mvc.perform(put("/api/v1/project-creation/{id}/basic-info", id)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void savesHistoricalProjectThenClearsOnlyRequestedFields() throws Exception {
        when(actor.getRole()).thenReturn(Role.DEVELOPER_ADMIN);
        UUID divisionId = UUID.randomUUID();
        when(division.existsByIdAndActiveTrue(divisionId)).thenReturn(true);
        UUID schemeId = UUID.randomUUID();
        when(scheme.existsByIdAndActiveTrue(schemeId)).thenReturn(true);
        UUID orderingAuthorityId = UUID.randomUUID();
        when(orderingAuthority.existsByIdAndActiveTrue(orderingAuthorityId)).thenReturn(true);
        UUID executingAgencyId = UUID.randomUUID();
        when(executingAgency.existsByIdAndActiveTrue(executingAgencyId)).thenReturn(true);
        save("""
                {"version":3,"projectName":" Canal ","financialYear":"2022-23","legacyReference":"REF",
                 "priority":"HIGH","description":"Work","divisionId":"%s","projectType":"New type",
                 "schemeId":"%s","orderingAuthorityId":"%s","executingAgencyId":"%s"}
                """.formatted(divisionId, schemeId, orderingAuthorityId, executingAgencyId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.projectName").value("Canal"))
                .andExpect(jsonPath("$.data.csr").value(true))
                .andExpect(jsonPath("$.data.entryType").value("EXISTING"))
                .andExpect(jsonPath("$.data.createdBy").value(creator.toString()))
                .andExpect(jsonPath("$.data.updatedBy").value(admin.toString()));
        ReflectionTestUtils.setField(draft, "version", 4L);
        save("{\"version\":4,\"csr\":false,\"schemeId\":null,\"description\":null}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.csr").value(false))
                .andExpect(jsonPath("$.data.financialYear").value("2022-23"))
                .andExpect(jsonPath("$.data.orderingAuthorityId").value(orderingAuthorityId.toString()));
        assertNull(draft.getSchemeId());
        assertNull(draft.getDescription());
        assertNull(draft.getProjectCode());
        assertEquals(ProjectPriority.HIGH, draft.getPriority());
        assertEquals("REF", draft.getLegacyReference());
    }

    @ParameterizedTest
    @ValueSource(strings = {"divisionId", "schemeId", "orderingAuthorityId", "executingAgencyId"})
    void rejectsInactiveOrMissingMaster(String field) throws Exception {
        save("{\"version\":3,\"" + field + "\":\"" + UUID.randomUUID() + "\"}").andExpect(status().isBadRequest());
        verify(projects, never()).saveAndFlush(any(Project.class));
    }

    @Test
    void rejectsInvalidInputAndStaleVersions() throws Exception {
        save("{}").andExpect(status().isBadRequest());
        save("{\"version\":3,\"financialYear\":\"2022-25\"}").andExpect(status().isBadRequest());
        save("{\"version\":3,\"description\":\"" + "x".repeat(501) + "\"}").andExpect(status().isBadRequest());
        save("{\"version\":2,\"projectName\":\"Stale\"}").andExpect(status().isConflict());
        assertEquals("Old", draft.getProjectName());
        verify(projects, never()).saveAndFlush(any(Project.class));
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"PROJECT_HEAD", "EE", "AE", "JE"})
    void rejectsNonAdmins(Role role) throws Exception {
        when(actor.getRole()).thenReturn(role);
        save("{\"version\":3}").andExpect(status().isForbidden());
        verifyNoInteractions(projects);
    }

    @Test
    void excludesSubmittedAndDiscardedProjects() throws Exception {
        when(projects.findLockedByIdAndSubmissionStatus(id, ProjectSubmissionStatus.DRAFT))
                .thenReturn(Optional.empty());
        save("{\"version\":3}").andExpect(status().isNotFound());
    }
}
