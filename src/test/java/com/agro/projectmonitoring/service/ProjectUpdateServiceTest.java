package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.controller.project.ProjectUpdateController;
import com.agro.projectmonitoring.dto.request.project.*;
import com.agro.projectmonitoring.dto.request.project.ProjectUpdateRequest.*;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.entity.project.*;
import com.agro.projectmonitoring.enums.*;
import com.agro.projectmonitoring.exception.*;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.DocumentTypeRepository;
import com.agro.projectmonitoring.repository.project.ProjectRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static com.agro.projectmonitoring.dto.request.project.ProjectUpdateRequest.Decision.*;
import static com.agro.projectmonitoring.enums.Role.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProjectUpdateServiceTest {
    private final UUID id = UUID.randomUUID();
    private final LocalDate start = LocalDate.of(2025, 1, 1);
    private final LocalDate deadline = start.plusMonths(6);
    private final Map<Role, UUID> ids = new EnumMap<>(Role.class);
    private final UserRepository users = mock(UserRepository.class);
    private final ProjectRepository projects = mock(ProjectRepository.class);
    private final DocumentTypeRepository types = mock(DocumentTypeRepository.class);
    private final Project project = Project.draft("Bridge", ProjectEntryType.NEW, false, UUID.randomUUID());
    private final DriverManagerDataSource db = new DriverManagerDataSource(
            "jdbc:h2:mem:" + id + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
    private final JdbcTemplate jdbc = new JdbcTemplate(db);
    private ProjectUpdateService service;

    @BeforeEach
    void setup() {
        jdbc.execute("create table projects(id char(36) primary key)");
        jdbc.execute("create table users(id char(36) primary key)");
        jdbc.execute("create table project_document_files(id char(36) primary key, content longblob)");
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/V17__project_updates.sql")).execute(db);
        jdbc.update("insert into projects values (?)", id.toString());
        for (var role : Role.values()) {
            var uid = UUID.randomUUID();
            ids.put(role, uid);
            var user = mock(User.class);
            when(user.getId()).thenReturn(uid);
            when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
            when(user.getRole()).thenReturn(role);
            when(users.findById(uid)).thenReturn(Optional.of(user));
            jdbc.update("insert into users values (?)", uid.toString());
        }
        ReflectionTestUtils.setField(project, "id", id);
        ReflectionTestUtils.setField(project, "version", 1L);
        project.replaceOfficers(Map.of(PROJECT_HEAD, ids.get(PROJECT_HEAD), EE, ids.get(EE),
                AE, ids.get(AE), JE, ids.get(JE)), ids.get(CMD));
        project.saveTimeline(new ProjectTimeline(start, deadline, null, start, BigDecimal.TEN,
                BigDecimal.ONE, ProjectStatus.ONGOING, ReportingFrequency.MONTHLY), ids.get(CMD));
        project.submit("WBAIC-PRJ-2025-0001", ids.get(CMD));
        when(projects.findLockedByIdAndSubmissionStatus(id, ProjectSubmissionStatus.SUBMITTED))
                .thenReturn(Optional.of(project));
        when(projects.findByIdAndSubmissionStatus(id, ProjectSubmissionStatus.SUBMITTED)).thenReturn(Optional.of(project));
        when(projects.saveAndFlush(project)).thenReturn(project);
        var creation = new ProjectCreationService(projects, users, null, null, null, null, null);
        var validator = new ProjectSubmissionValidator(null, null, null, null, null, users, types);
        service = new ProjectUpdateService(projects, users, creation, validator,
                new ProjectDocumentService(creation, projects, types, jdbc),
                new ProjectUpdateAudit(jdbc, JsonMapper.builder().build()), mock(ProjectFormService.class), types, jdbc);
    }

    @AfterEach
    void close() {
        SecurityContextHolder.clearContext();
        jdbc.execute("shutdown");
    }

    private Jwt jwt(Role role) {
        return Jwt.withTokenValue("test").header("alg", "RS256").claim("userId", ids.get(role).toString()).build();
    }

    private UUID request(Role role) {
        return service.request(jwt(role), id, new Extension(1L, deadline.plusMonths(1), "Monsoon delays"))
                .activity().getLast().requestId();
    }

    private void review(Role role, UUID request, Decision decision) {
        service.review(jwt(role), id, request, new Review(1L, decision, "Site report reviewed"));
    }

    @Test
    void fullChainAndReverseAcknowledgements() {
        var request = request(JE);
        assertThrows(IllegalArgumentException.class, () -> request(AE));
        assertThrows(ForbiddenOperationException.class, () -> review(EE, request, FORWARD));
        assertThrows(ForbiddenOperationException.class, () -> review(AE, request, APPROVE));
        review(AE, request, FORWARD);
        review(EE, request, FORWARD);
        assertEquals(deadline, project.getTimeline().expectedCompletionDate());
        review(PROJECT_HEAD, request, APPROVE);
        assertEquals(deadline.plusMonths(1), project.getTimeline().expectedCompletionDate());
        assertThrows(IllegalArgumentException.class, () -> review(PROJECT_HEAD, request, APPROVE));
        assertThrows(ForbiddenOperationException.class, () -> service.acknowledge(jwt(JE), id, request, 1L));
        for (Role role : List.of(EE, AE, JE)) {
            assertEquals(role, project.getActivity().getLast().nextRole());
            service.acknowledge(jwt(role), id, request, 1L);
        }
        assertNull(project.getActivity().getLast().nextRole());
        assertEquals(7, service.history(jwt(CMD), id, Long.MAX_VALUE, 10).size());
    }

    @Test
    void aeRequestAndRejectionLeaveDateUnchanged() {
        var request = request(AE);
        review(EE, request, REJECT);
        assertEquals(AE, project.getActivity().getLast().nextRole());
        assertEquals(deadline, project.getTimeline().expectedCompletionDate());
        assertThrows(IllegalArgumentException.class, () -> service.request(jwt(JE), id,
                new Extension(1L, deadline, "No increase")));
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"AE", "JE"})
    void fieldOfficersCanLogPhysicalProgressButNotFinancialOrOfficerUpdates(Role role) {
        var user = jwt(role);
        service.progress(user, id, new Progress(1L, BigDecimal.valueOf(25), start.plusDays(2), "Done", "Gravel"));
        assertEquals(BigDecimal.ONE, project.getTimeline().financialProgress());
        assertEquals("Gravel", project.getActivity().getLast().requirement());
        var log = service.history(jwt(DEVELOPER_ADMIN), id, Long.MAX_VALUE, 10).getFirst();
        assertEquals(role.name(), log.role());
        assertEquals(ids.get(role), log.actorId());
        assertEquals(10, log.before().at("/project/timeline/physicalProgress").asInt());
        assertEquals(25, log.after().at("/project/timeline/physicalProgress").asInt());
        assertThrows(ForbiddenOperationException.class, () -> service.history(user, id, Long.MAX_VALUE, 10));
        assertThrows(ForbiddenOperationException.class, () -> service.financial(user, id, new ProjectFinancialRequest()));
        assertThrows(ForbiddenOperationException.class, () -> service.timeline(user, id, new ProjectTimelineRequest()));
        assertThrows(ForbiddenOperationException.class, () -> service.officers(user, id, new ProjectOfficersRequest(1L, List.of())));
        assertThrows(OptimisticLockingFailureException.class, () ->
                service.progress(user, id, new Progress(0L, null, null, "note", null)));
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"CMD", "DEVELOPER_ADMIN", "PROJECT_HEAD", "EE"})
    void managementCanEditFinancialProgressAndSupersedePendingDeadline(Role role) {
        UUID request = request(JE);
        var input = new ProjectTimelineRequest();
        input.setVersion(1L);
        input.setExpectedCompletionDate(deadline.plusDays(3));
        input.setFinancialProgress(BigDecimal.valueOf(55));
        service.timeline(jwt(role), id, input);
        assertEquals(BigDecimal.valueOf(55), project.getTimeline().financialProgress());
        assertThrows(IllegalArgumentException.class, () -> review(AE, request, FORWARD));
    }

    @Test
    void eeCannotRemoveOrReplaceEeAndOldAssignmentsLoseAccess() {
        var other = UUID.randomUUID();
        var replacement = mock(User.class);
        when(replacement.getRole()).thenReturn(EE);
        when(replacement.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(users.findById(other)).thenReturn(Optional.of(replacement));
        var assignments = new EnumMap<>(project.getOfficers());
        assignments.put(EE, other);
        var body = new ProjectOfficersRequest(1L, assignments.entrySet().stream()
                .map(e -> new ProjectOfficersRequest.Assignment(e.getKey(), e.getValue())).toList());
        assertThrows(ForbiddenOperationException.class, () -> service.officers(jwt(EE), id, body));
        assertThrows(ForbiddenOperationException.class, () -> service.officers(jwt(EE), id,
                new ProjectOfficersRequest(1L, List.of())));
        service.officers(jwt(PROJECT_HEAD), id, body);
        assertThrows(ResourceNotFoundException.class, () -> service.activity(jwt(EE), id));
        assertThrows(ResourceNotFoundException.class, () -> service.timeline(jwt(EE), id, new ProjectTimelineRequest()));
    }

    @Test
    void fieldUploadRequiresImageAndCannotBeSanction() throws Exception {
        UUID type = UUID.randomUUID();
        when(types.existsByIdAndActiveTrue(type)).thenReturn(true);
        var data = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(2, 2, 1), "png", data);
        var image = new MockMultipartFile("files", "site.png", "image/png", data.toByteArray());
        var input = new ProjectDocumentRequest(1L, type, "Site", null, null, false);
        service.upload(jwt(JE), id, input, List.of(image));
        assertEquals(1, project.getDocuments().size());
        assertThrows(ForbiddenOperationException.class, () -> service.upload(jwt(AE), id,
                new ProjectDocumentRequest(1L, type, "Sanction", null, null, true), List.of(image)));
        assertThrows(ForbiddenOperationException.class, () -> service.remove(jwt(JE), id, project.getDocuments().getFirst().id(), 1L));
        try (var pdf = new org.apache.pdfbox.pdmodel.PDDocument(); var bytes = new java.io.ByteArrayOutputStream()) {
            pdf.addPage(new org.apache.pdfbox.pdmodel.PDPage());
            pdf.save(bytes);
            var part = new MockMultipartFile("files", "file.pdf", "application/pdf", bytes.toByteArray());
            assertThrows(ForbiddenOperationException.class, () -> service.upload(jwt(AE), id, input, List.of(part)));
        }
    }

    @Test
    void rejectsMissingReasonAndFinancialFieldsOnProgressRoute() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt(JE)));
        var mvc = MockMvcBuilders.standaloneSetup(new ProjectUpdateController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver()).build();
        mvc.perform(post("/api/v1/project-updates/{id}/extensions", id).contentType("application/json")
                .content("""
                        {"version":1,"reason":" ","requestedDate":"2026-01-01"}
                        """)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/project-updates/{id}/progress", id).contentType("application/json")
                .content("""
                        {"version":1,"note":"Try","financialProgress":100}
                        """)).andExpect(status().isBadRequest());
        assertTrue(project.getActivity().isEmpty());
    }
}
