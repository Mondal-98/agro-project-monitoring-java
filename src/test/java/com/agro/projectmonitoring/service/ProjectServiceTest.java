package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.controller.project.ProjectController;
import com.agro.projectmonitoring.dto.request.project.ProjectFilter;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.entity.project.Project;
import com.agro.projectmonitoring.enums.*;
import com.agro.projectmonitoring.exception.*;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.project.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProjectServiceTest {
    private final UUID viewer = UUID.randomUUID(), other = UUID.randomUUID(), first = UUID.randomUUID();
    private final UUID second = UUID.randomUUID(), division = UUID.randomUUID();
    private final JdbcTemplate db = new JdbcTemplate(new DriverManagerDataSource(
            "jdbc:h2:mem:" + viewer + ";MODE=MySQL;DB_CLOSE_DELAY=-1"));
    private final User actor = mock(User.class);
    private final UserRepository users = mock(UserRepository.class);
    private final ProjectRepository projects = mock(ProjectRepository.class);
    private final ProjectService service = new ProjectService(users,
            new ProjectReadRepository(new NamedParameterJdbcTemplate(db)), projects);
    private final Jwt jwt = Jwt.withTokenValue("test").header("alg", "RS256").claim("userId", viewer.toString()).build();
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        when(actor.getId()).thenReturn(viewer);
        when(actor.getRole()).thenReturn(Role.CMD);
        when(actor.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(users.findById(viewer)).thenReturn(Optional.of(actor));
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        mvc = MockMvcBuilders.standaloneSetup(new ProjectController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver()).build();
        for (String table : List.of("divisions", "schemes", "ordering_authorities", "executing_agencies")) {
            db.execute("create table " + table + " (id char(36) primary key, name varchar(150))");
        }
        db.update("insert into divisions values (?, 'Central')", division.toString());
        db.execute("""
                create table projects(id char(36) primary key, submission_status varchar, project_name varchar,
                project_code varchar, financial_year varchar, entry_type varchar, is_csr boolean, priority varchar,
                division_id char(36), project_type varchar(150), scheme_id char(36), ordering_authority_id char(36),
                executing_agency_id char(36), updated_at timestamp, created_at timestamp, legacy_reference varchar)
                """);
        db.execute("""
                create table project_locations(project_id char(36), is_primary boolean, district varchar,
                site_name varchar, block varchar, pin_code varchar)
                """);
        db.execute("""
                create table project_officer_assignments(project_id char(36), officer_role varchar,
                officer_id char(36), change_index int)
                """);
        db.execute("""
                create table project_timelines(project_id char(36), project_status varchar,
                physical_progress decimal, financial_progress decimal, work_order_start_date date,
                expected_completion_date date, reporting_frequency varchar)
                """);
        db.execute("create table project_financial_details(project_id char(36), sanctioned_amount decimal, work_order_value decimal)");
        add(first, "SUBMITTED", "Bridge", false);
        db.update("update projects set project_type = ? where id = ?", "Canal Repair", first.toString());
        add(second, "SUBMITTED", "Canal", true);
        add(UUID.randomUUID(), "DRAFT", "Bridge", false);
        add(UUID.randomUUID(), "DISCARDED", "Bridge", false);
        db.update("insert into project_locations values (?,true,'Howrah','Main','Panchla','711322')", first.toString());
        db.update("insert into project_locations values (?,false,'Hooghly','Branch','Bali','712001')", first.toString());
        db.update("insert into project_timelines values (?,'ONGOING',30,25,'2023-04-05','2024-01-31','MONTHLY')", first.toString());
        db.update("insert into project_financial_details values (?,100,90)", first.toString());
    }

    private void add(UUID id, String state, String name, boolean csr) {
        db.update("""
                insert into projects (id,submission_status,project_name,project_code,financial_year,entry_type,
                is_csr,priority,division_id,updated_at,legacy_reference)
                values (?,?,?,?,'2023-24','EXISTING',?,'HIGH',?,current_timestamp,'OLD%01')
                """, id.toString(), state, name, "PRJ-" + name, csr, division.toString());
    }

    private void assign(UUID project, Role role, UUID officer, int index) {
        db.update("insert into project_officer_assignments values (?,?,?,?)", project.toString(),
                role.name(), officer == null ? null : officer.toString(), index);
    }

    @AfterEach
    void close() {
        SecurityContextHolder.clearContext();
        db.execute("shutdown");
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"CMD", "DEVELOPER_ADMIN"})
    void globalPaginationAndSearch(Role role) {
        when(actor.getRole()).thenReturn(role);
        var filter = new ProjectFilter();
        filter.setSize(1);
        filter.setSortBy("projectName");
        filter.setSearch("old%");
        var page = service.list(jwt, filter);
        assertEquals(2, page.getTotalElements());
        assertEquals(second, page.getContent().getFirst().id());
        filter.setPage(1);
        assertEquals(first, service.list(jwt, filter).getContent().getFirst().id());
        filter.setSearch("old_");
        assertEquals(0, service.list(jwt, filter).getTotalElements());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"PROJECT_HEAD", "EE", "AE", "JE"})
    void restrictsByCurrentRoleAndOfficerBeforeCounting(Role role) {
        when(actor.getRole()).thenReturn(role);
        var filter = new ProjectFilter();
        assertTrue(service.list(jwt, filter).isEmpty());
        assign(first, role, viewer, 0);
        assign(second, role, viewer, 0);
        assign(second, role, other, 1);
        assertEquals(1, service.list(jwt, filter).getTotalElements());
        filter.setOfficerId(other);
        assertTrue(service.list(jwt, filter).isEmpty());
        assertThrows(ResourceNotFoundException.class, () -> service.details(jwt, second));
        verifyNoInteractions(projects);
        assign(first, role, null, 1);
        filter.setOfficerId(null);
        assertTrue(service.list(jwt, filter).isEmpty());
    }

    @Test
    void teammateFilterIntersectsViewerScopeAndDoesNotRestoreOldAssignments() throws Exception {
        when(actor.getRole()).thenReturn(Role.EE);
        assign(first, Role.EE, viewer, 0);
        assign(first, Role.JE, other, 1);
        assign(second, Role.JE, other, 0);
        assign(second, Role.AE, viewer, 1);
        var filter = new ProjectFilter();
        filter.setOfficerRole(Role.JE);
        filter.setOfficerId(other);
        var matches = service.list(jwt, filter);
        assertEquals(1, matches.getTotalElements());
        assertEquals(first, matches.getContent().getFirst().id());
        assign(first, Role.JE, null, 2);
        assertTrue(service.list(jwt, filter).isEmpty());
        mvc.perform(get("/api/v1/projects/{id}", second)).andExpect(status().isNotFound());
    }

    @Test
    void migratesExistingTypeNamesAndKeepsUnclassifiedProjects() {
        prepareLegacyTypes();
        removeLegacyTypes();
        assertEquals("Legacy type", db.queryForObject("select project_type from projects where id = ?",
                String.class, first.toString()));
        assertNull(db.queryForObject("select project_type from projects where id = ?", String.class, second.toString()));
        assertEquals(0, db.queryForObject("select count(*) from information_schema.tables where table_name = 'PROJECT_TYPES'", Integer.class));
    }

    @Test
    void stopsRemovalBeforeDroppingUnverifiedTypes() {
        prepareLegacyTypes();
        db.update("update projects set project_type = null where id = ?", first.toString());
        assertThrows(org.springframework.jdbc.datasource.init.ScriptStatementFailedException.class, this::removeLegacyTypes);
        assertEquals("Legacy type", db.queryForObject(
                "select t.name from project_types t join projects p on t.id = p.project_type_id", String.class));
    }

    private void removeLegacyTypes() {
        var migration = new org.springframework.core.io.ClassPathResource("db/migration/V19__remove_project_type_master.sql");
        try {
            // H2 accepts DROP TABLE for temporary tables. Keep the applied MySQL migration unchanged.
            var utf8 = java.nio.charset.StandardCharsets.UTF_8;
            String sql = migration.getContentAsString(utf8)
                    .replace("DROP TEMPORARY TABLE project_type_copy_check;", "DROP TABLE project_type_copy_check;");
            new org.springframework.jdbc.datasource.init.ResourceDatabasePopulator(
                    new org.springframework.core.io.ByteArrayResource(sql.getBytes(utf8))).execute(db.getDataSource());
        } catch (java.io.IOException ex) {
            throw new java.io.UncheckedIOException(ex);
        }
    }

    private void prepareLegacyTypes() {
        db.execute("alter table projects drop column project_type");
        db.execute("alter table projects add column project_type_id char(36)");
        db.execute("create table project_types(id char(36) primary key, name varchar(150))");
        db.execute("alter table projects add constraint fk_projects_project_type foreign key (project_type_id) references project_types(id)");
        db.update("insert into project_types values (?, 'Legacy type')", other.toString());
        db.update("update projects set project_type_id = ? where id = ?", other.toString(), first.toString());
        new org.springframework.jdbc.datasource.init.ResourceDatabasePopulator(
                new org.springframework.core.io.ClassPathResource("db/migration/V18__optional_project_type_text.sql"))
                .execute(db.getDataSource());
        assertEquals("Legacy type", db.queryForObject("select project_type from projects where id = ?",
                String.class, first.toString()));
        assertNull(db.queryForObject("select project_type from projects where id = ?", String.class, second.toString()));
    }

    @Test
    void projectTypeFilterUsesOptionalFreeText() throws Exception {
        mvc.perform(get("/api/v1/projects").param("projectType", " REPair "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].projectType").value("Canal Repair"));
    }

    @Test
    void combinesFiltersOnOneSiteAndDisplaysPrimaryLocation() throws Exception {
        assign(first, Role.EE, other, 0);
        mvc.perform(get("/api/v1/projects").param("search", "prj-BR").param("csr", "false")
                .param("financialYear", "2023-24").param("projectStatus", "ONGOING")
                .param("priority", "HIGH").param("entryType", "EXISTING").param("reportingFrequency", "MONTHLY")
                .param("divisionId", division.toString()).param("officerRole", "EE").param("officerId", other.toString())
                .param("district", "hooghly").param("block", "Bali").param("pinCode", "712001")
                .param("startFrom", "2023-04-05").param("expectedCompletionTo", "2024-01-31")
                .param("minSanctionedAmount", "100").param("maxSanctionedAmount", "100"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].district").value("Howrah"))
                .andExpect(jsonPath("$.data.content[0].divisionName").value("Central"));
        mvc.perform(get("/api/v1/projects").param("district", "Howrah").param("block", "Bali"))
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void detailsAndInvalidRequests() throws Exception {
        var project = Project.draft("Bridge", ProjectEntryType.EXISTING, false, viewer);
        ReflectionTestUtils.setField(project, "id", first);
        project.submit("PRJ-Bridge", viewer);
        when(projects.findByIdAndSubmissionStatus(first, ProjectSubmissionStatus.SUBMITTED)).thenReturn(Optional.of(project));
        mvc.perform(get("/api/v1/projects/{id}", first)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.projectCode").value("PRJ-Bridge"))
                .andExpect(jsonPath("$.data.divisionName").value("Central"));
        mvc.perform(get("/api/v1/projects").param("size", "101")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/projects").param("sortBy", "invalid")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/projects").param("startFrom", "2025-01-01").param("startTo", "2024-01-01"))
                .andExpect(status().isBadRequest());
        when(actor.getStatus()).thenReturn(UserStatus.INACTIVE);
        mvc.perform(get("/api/v1/projects")).andExpect(status().isForbidden());
    }
}
