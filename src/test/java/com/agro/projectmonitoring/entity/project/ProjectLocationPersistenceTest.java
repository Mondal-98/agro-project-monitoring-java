package com.agro.projectmonitoring.entity.project;

import com.agro.projectmonitoring.enums.ProjectEntryType;
import com.agro.projectmonitoring.enums.Role;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ProjectLocationPersistenceTest {
    @Test
    void financialChangesVersionTheDraftAndSurviveReload() {
        var config = new Configuration().addAnnotatedClass(Project.class)
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:financial_test;MODE=MySQL")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop");
        try (var factory = config.buildSessionFactory()) {
            UUID actor = UUID.randomUUID();
            Project draft = Project.draft("Canal", ProjectEntryType.NEW, false, actor);
            ReflectionTestUtils.setField(draft, "createdAt", Instant.now());
            ReflectionTestUtils.setField(draft, "updatedAt", Instant.now());
            factory.inTransaction(session -> session.persist(draft));
            long version = draft.getVersion();
            for (String amount : new String[]{"100.50", "80.25", null}) {
                var details = amount == null ? null : new ProjectFinancial(
                        new java.math.BigDecimal(amount), null, null, null, null, null);
                factory.inTransaction(session ->
                        session.find(Project.class, draft.getId()).saveFinancial(details, actor));
                long expected = ++version;
                factory.inTransaction(session -> {
                    var saved = session.find(Project.class, draft.getId());
                    assertEquals(expected, saved.getVersion());
                    assertEquals(details, saved.getFinancial());
                });
            }
        }
    }

    @Test
    void timelineEditsAdvanceVersionAndReload() {
        var config = new Configuration().addAnnotatedClass(Project.class)
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:timeline_test;MODE=MySQL")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop");
        try (var factory = config.buildSessionFactory()) {
            UUID actor = UUID.randomUUID();
            Project draft = Project.draft("Canal", ProjectEntryType.NEW, false, actor);
            ReflectionTestUtils.setField(draft, "createdAt", Instant.now());
            ReflectionTestUtils.setField(draft, "updatedAt", Instant.now());
            factory.inTransaction(session -> session.persist(draft));
            long version = draft.getVersion();
            for (String progress : new String[]{"0.00", "75.25", null}) {
                var details = progress == null ? null : new ProjectTimeline(
                        null, null, null, null, new java.math.BigDecimal(progress), null,
                        com.agro.projectmonitoring.enums.ProjectStatus.ONGOING,
                        com.agro.projectmonitoring.enums.ReportingFrequency.MONTHLY);
                factory.inTransaction(session ->
                        session.find(Project.class, draft.getId()).saveTimeline(details, actor));
                long expected = ++version;
                factory.inTransaction(session -> {
                    var saved = session.find(Project.class, draft.getId());
                    assertEquals(expected, saved.getVersion());
                    assertEquals(details, saved.getTimeline());
                });
            }
        }
    }

    @Test
    void officerHistorySurvivesReassignmentAndRemovalWithoutDuplicateChanges() {
        var config = new Configuration().addAnnotatedClass(Project.class)
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:officer_test;MODE=MySQL")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop");
        try (var factory = config.buildSessionFactory()) {
            UUID actor = UUID.randomUUID();
            Project draft = Project.draft("Canal", ProjectEntryType.NEW, false, actor);
            ReflectionTestUtils.setField(draft, "createdAt", Instant.now());
            ReflectionTestUtils.setField(draft, "updatedAt", Instant.now());
            factory.inTransaction(session -> session.persist(draft));
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();
            var assignments = List.of(Map.of(Role.EE, first), Map.of(Role.EE, second),
                    Map.of(Role.EE, second), Map.<Role, UUID>of());
            for (var selection : assignments) {
                factory.inTransaction(session ->
                        session.find(Project.class, draft.getId()).replaceOfficers(selection, actor));
                factory.inTransaction(session ->
                        assertEquals(selection, session.find(Project.class, draft.getId()).getOfficers()));
            }
            factory.inTransaction(session -> {
                var saved = session.find(Project.class, draft.getId());
                assertEquals(draft.getVersion() + 3, saved.getVersion());
                var history = session.createQuery(
                        "select c from Project p join p.officerHistory c order by index(c)", OfficerChange.class)
                        .getResultList();
                assertEquals(3, history.size());
                assertEquals(first, history.get(0).officerId());
                assertEquals(second, history.get(1).officerId());
                assertNull(history.get(2).officerId());
                assertTrue(history.stream().allMatch(c -> actor.equals(c.changedBy()) && c.changedAt() != null));
            });
        }
    }

    @Test
    void documentEditsAdvanceDraftVersion() {
        var config = new Configuration().addAnnotatedClass(Project.class)
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:document_test;MODE=MySQL")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop");
        try (var factory = config.buildSessionFactory()) {
            UUID actor = UUID.randomUUID();
            Project draft = Project.draft("Canal", ProjectEntryType.NEW, false, actor);
            ReflectionTestUtils.setField(draft, "createdAt", Instant.now());
            ReflectionTestUtils.setField(draft, "updatedAt", Instant.now());
            factory.inTransaction(session -> session.persist(draft));
            var doc = new ProjectDocument(UUID.randomUUID(), UUID.randomUUID(), "Order", null, null,
                    true, "file.pdf", "application/pdf", 100, actor, Instant.now());
            factory.inTransaction(session -> session.find(Project.class, draft.getId()).addDocument(doc));
            factory.inTransaction(session -> {
                var saved = session.find(Project.class, draft.getId());
                assertEquals(draft.getVersion() + 1, saved.getVersion());
                assertEquals(doc.id(), saved.getDocuments().getFirst().id());
                assertThrows(IllegalArgumentException.class, () -> saved.addDocument(doc));
                saved.removeDocument(saved.getDocuments().getFirst(), actor);
            });
            factory.inTransaction(session -> {
                var saved = session.find(Project.class, draft.getId());
                assertEquals(draft.getVersion() + 2, saved.getVersion());
                assertTrue(saved.getDocuments().isEmpty());
            });
        }
    }

    @Test
    void submittedActivityPersistsInOrderAndVersionsConsecutiveNotes() {
        var config = new Configuration().addAnnotatedClass(Project.class)
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:activity_test;MODE=MySQL")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop");
        try (var factory = config.buildSessionFactory()) {
            UUID actor = UUID.randomUUID();
            Project project = Project.draft("Bridge", ProjectEntryType.NEW, false, actor);
            ReflectionTestUtils.setField(project, "createdAt", Instant.now());
            ReflectionTestUtils.setField(project, "updatedAt", Instant.now());
            project.submit("WBAIC-PRJ-2025-0001", actor);
            factory.inTransaction(session -> session.persist(project));
            for (String note : List.of("Started", "Site ready")) {
                factory.inTransaction(session -> session.find(Project.class, project.getId()).recordActivity(
                        new ProjectActivity(ProjectActivity.Action.PROGRESS, actor, Role.JE, Instant.now(),
                                note, "Equipment", null, null, null, null, null, null)));
            }
            factory.inTransaction(session -> {
                var saved = session.find(Project.class, project.getId());
                assertEquals(project.getVersion() + 2, saved.getVersion());
                assertEquals(List.of("Started", "Site ready"),
                        saved.getActivity().stream().map(ProjectActivity::note).toList());
                assertEquals(Role.JE, saved.getActivity().getLast().actorRole());
            });
        }
    }

    private ProjectLocation site(String name, boolean primary) {
        return new ProjectLocation("West Bengal", "Howrah", null, null, null, null,
                null, name, null, null, null, primary);
    }

    @Test
    void locationOnlyChangesAdvanceVersionAndPreserveOrder() {
        var config = new Configuration().addAnnotatedClass(Project.class)
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:location_test;MODE=MySQL")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop");
        try (var factory = config.buildSessionFactory()) {
            UUID actor = UUID.randomUUID();
            Project draft = Project.draft("Canal", ProjectEntryType.NEW, false, actor);
            ReflectionTestUtils.setField(draft, "createdAt", Instant.now());
            ReflectionTestUtils.setField(draft, "updatedAt", Instant.now());
            factory.inTransaction(session -> session.persist(draft));
            var sites = List.of(site("First", false), site("Second", true));
            factory.inTransaction(session -> {
                var project = session.find(Project.class, draft.getId());
                project.replaceLocations(sites, actor);
                session.flush();
                assertEquals(draft.getVersion() + 1, project.getVersion());
            });
            factory.inTransaction(session -> {
                var project = session.find(Project.class, draft.getId());
                assertEquals(sites, project.getLocations());
                project.replaceLocations(List.of(sites.getLast()), actor);
            });
            factory.inTransaction(session -> {
                var project = session.find(Project.class, draft.getId());
                assertEquals(List.of(sites.getLast()), project.getLocations());
                assertEquals(draft.getVersion() + 2, project.getVersion());
                project.replaceLocations(List.of(), actor);
            });
            factory.inTransaction(session -> {
                var project = session.find(Project.class, draft.getId());
                assertTrue(project.getLocations().isEmpty());
                assertEquals(draft.getVersion() + 3, project.getVersion());
            });
        }
    }
}
