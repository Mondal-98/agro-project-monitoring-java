package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.controller.project.ProjectDocumentController;
import com.agro.projectmonitoring.dto.request.project.ProjectDocumentRequest;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.entity.project.Project;
import com.agro.projectmonitoring.enums.*;
import com.agro.projectmonitoring.exception.*;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.DocumentTypeRepository;
import com.agro.projectmonitoring.repository.project.ProjectRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.*;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.ByteArrayOutputStream;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProjectDocumentServiceTest {
    private final UUID admin = UUID.randomUUID(), id = UUID.randomUUID(), type = UUID.randomUUID();
    private final Jwt jwt = Jwt.withTokenValue("test").header("alg", "RS256").claim("userId", admin.toString()).build();
    private final Project draft = Project.draft("Bridge", ProjectEntryType.NEW, false, admin);
    private final User actor = mock(User.class);
    private final DocumentTypeRepository types = mock(DocumentTypeRepository.class);
    private final JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(
            "jdbc:h2:mem:" + id + ";MODE=MySQL;DB_CLOSE_DELAY=-1"));
    private ProjectDocumentService service;
    private MockMultipartFile pdf;

    @BeforeEach
    void setup() throws Exception {
        var projects = mock(ProjectRepository.class);
        var users = mock(UserRepository.class);
        when(users.findById(admin)).thenReturn(Optional.of(actor));
        when(actor.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(actor.getRole()).thenReturn(Role.CMD);
        when(actor.getId()).thenReturn(admin);
        when(types.existsByIdAndActiveTrue(type)).thenReturn(true);
        ReflectionTestUtils.setField(draft, "version", 3L);
        when(projects.findLockedByIdAndSubmissionStatus(id, ProjectSubmissionStatus.DRAFT)).thenReturn(Optional.of(draft));
        when(projects.findById(id)).thenReturn(Optional.of(draft));
        when(projects.saveAndFlush(draft)).thenReturn(draft);
        var creation = new ProjectCreationService(projects, users, null, null, null, null, null, null);
        service = new ProjectDocumentService(creation, projects, types, jdbc);
        jdbc.execute("create table project_document_files (id char(36) primary key, content longblob not null)");
        try (var doc = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
            doc.addPage(new PDPage());
            doc.save(bytes);
            pdf = new MockMultipartFile("files", "order.pdf", "application/octet-stream", bytes.toByteArray());
        }
    }

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
        jdbc.execute("shutdown");
    }

    @Test
    void multipartUploadAndRemoval() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        var mvc = MockMvcBuilders.standaloneSetup(new ProjectDocumentController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver()).build();
        var metadata = new MockMultipartFile("metadata", "", "application/json", """
                {"version":3,"title":"Order","documentTypeId":"%s","sanctionOrder":true}
                """.formatted(type).getBytes());
        mvc.perform(multipart("/api/v1/project-documents/{id}", id).file(metadata).file(pdf))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.sanctionDocumentId").exists())
                .andExpect(jsonPath("$.data.documents[0].mediaType").value("application/pdf"));
        var fileId = service.list(jwt, id).getFirst().id();
        var response = new ProjectDocumentController(service).download(jwt, id, fileId, true);
        assertTrue(response.getHeaders().getContentDisposition().isInline());
        assertArrayEquals(pdf.getBytes(), response.getBody());
        assertThrows(ResourceNotFoundException.class, () -> service.download(jwt, UUID.randomUUID(), fileId));
        assertThrows(ResourceNotFoundException.class, () -> service.remove(jwt, id, UUID.randomUUID(), 3L));
        assertThrows(OptimisticLockingFailureException.class, () -> service.remove(jwt, id, fileId, 2L));
        assertNull(service.remove(jwt, id, fileId, 3L).sanctionDocumentId());
        assertTrue(service.list(jwt, id).isEmpty());
        assertEquals(0, jdbc.queryForObject("select count(*) from project_document_files", Integer.class));
    }

    @Test
    void submittedDocumentsRequireCurrentAssignmentAndMatchingRole() {
        UUID officer = UUID.randomUUID();
        draft.replaceOfficers(Map.of(Role.EE, admin), admin);
        draft.replaceOfficers(Map.of(Role.EE, officer), admin);
        draft.submit("WBAIC-PRJ-2023-0001", admin);
        when(actor.getRole()).thenReturn(Role.EE);
        assertThrows(ForbiddenOperationException.class, () -> service.list(jwt, id));
        when(actor.getId()).thenReturn(officer);
        assertTrue(service.list(jwt, id).isEmpty());
        when(actor.getRole()).thenReturn(Role.JE);
        assertThrows(ForbiddenOperationException.class, () -> service.list(jwt, id));
    }

    @Test
    void validatesRoleAndDocumentType() {
        var input = new ProjectDocumentRequest(3L, type, "Order", null, null, false);
        when(types.existsByIdAndActiveTrue(type)).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> service.upload(jwt, id, input, List.of(pdf)));
        when(actor.getRole()).thenReturn(Role.EE);
        assertThrows(ForbiddenOperationException.class, () -> service.list(jwt, id));
        assertThrows(ForbiddenOperationException.class, () -> service.upload(jwt, id, input, List.of(pdf)));
        assertThrows(ForbiddenOperationException.class, () -> service.remove(jwt, id, UUID.randomUUID(), 3L));
    }

    @Test
    void checksImageFormatsAndSize() throws Exception {
        var image = new java.awt.image.BufferedImage(2, 2, java.awt.image.BufferedImage.TYPE_INT_RGB);
        for (String format : List.of("png", "jpeg")) {
            var bytes = new ByteArrayOutputStream();
            assertTrue(javax.imageio.ImageIO.write(image, format, bytes));
            var file = new MockMultipartFile("files", "scan." + format, null, bytes.toByteArray());
            assertEquals("image/" + format, ProjectDocumentFile.read(file).mediaType());
        }
        var oversized = spy(pdf);
        doReturn(15L * 1024 * 1024 + 1).when(oversized).getSize();
        assertThrows(IllegalArgumentException.class, () -> ProjectDocumentFile.read(oversized));
        verify(oversized, never()).getBytes();
    }

    @Test
    void validatesExcelContentAgainstExtension() throws Exception {
        try (var workbook = new org.apache.poi.hssf.usermodel.HSSFWorkbook()) {
            workbook.createSheet("Orders");
            var bytes = new ByteArrayOutputStream();
            workbook.write(bytes);
            var file = new MockMultipartFile("files", "orders.xls", null, bytes.toByteArray());
            assertEquals("application/vnd.ms-excel", ProjectDocumentFile.read(file).mediaType());
            var renamed = new MockMultipartFile("files", "orders.doc", null, bytes.toByteArray());
            assertThrows(IllegalArgumentException.class, () -> ProjectDocumentFile.read(renamed));
        }
    }

    @Test
    void validatesContentAndSupportsMultipleFiles() {
        for (String name : List.of("a.pdf", "a.docx", "a.xlsx", "a.doc", "a.xls", "a.jpg", "a.png", "a.exe")) {
            var bad = new MockMultipartFile("files", name, "application/pdf", new byte[]{1, 2, 3});
            assertThrows(IllegalArgumentException.class, () -> ProjectDocumentFile.read(bad));
        }
        var input = new ProjectDocumentRequest(3L, type, "Orders", null, null, false);
        assertEquals(2, service.upload(jwt, id, input, List.of(pdf, pdf)).documents().size());
    }
}
