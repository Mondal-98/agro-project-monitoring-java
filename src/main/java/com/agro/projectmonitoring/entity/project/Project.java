package com.agro.projectmonitoring.entity.project;

import com.agro.projectmonitoring.entity.BaseEntity;
import com.agro.projectmonitoring.enums.ProjectEntryType;
import com.agro.projectmonitoring.enums.ProjectPriority;
import com.agro.projectmonitoring.enums.ProjectSubmissionStatus;
import com.agro.projectmonitoring.enums.Role;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "projects")
@SecondaryTable(name = "project_timelines", pkJoinColumns = @PrimaryKeyJoinColumn(name = "project_id"))
@SecondaryTable(name = "project_financial_details", pkJoinColumns = @PrimaryKeyJoinColumn(name = "project_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Project extends BaseEntity {
    @Enumerated(EnumType.STRING)
    @Column(name = "submission_status", nullable = false, length = 20)
    private ProjectSubmissionStatus submissionStatus = ProjectSubmissionStatus.DRAFT;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 20)
    private ProjectEntryType entryType;

    @Column(name = "project_name")
    private String projectName;

    @Column(name = "project_code", length = 50, unique = true)
    private String projectCode;

    @Column(name = "legacy_reference", length = 100)
    private String legacyReference;

    @Column(name = "financial_year", length = 7)
    private String financialYear;

    @Column(name = "is_csr", nullable = false)
    private boolean csr;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ProjectPriority priority;

    @Column(length = 500)
    private String description;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "division_id", length = 36)
    private UUID divisionId;

    @Column(name = "project_type", length = 150)
    private String projectType;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "scheme_id", length = 36)
    private UUID schemeId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "ordering_authority_id", length = 36)
    private UUID orderingAuthorityId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "executing_agency_id", length = 36)
    private UUID executingAgencyId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "created_by", length = 36, nullable = false, updatable = false)
    private UUID createdBy;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "updated_by", length = 36, nullable = false)
    private UUID updatedBy;

    @ElementCollection
    @CollectionTable(name = "project_documents", joinColumns = @JoinColumn(name = "project_id"))
    @OrderColumn(name = "document_index")
    @org.hibernate.annotations.BatchSize(size = 50)
    private List<ProjectDocument> documents = new ArrayList<>();

    public List<ProjectDocument> getDocuments() {
        return List.copyOf(documents);
    }

    public void addDocument(ProjectDocument document) {
        requireEditable();
        if (document.sanctionOrder() && documents.stream().anyMatch(ProjectDocument::sanctionOrder)) {
            throw new IllegalArgumentException("Remove the existing sanction order before replacing it");
        }
        updatedBy = Objects.requireNonNull(document.uploadedBy());
        documents.add(document);
    }

    public void removeDocument(ProjectDocument document, UUID actor) {
        if (submissionStatus == ProjectSubmissionStatus.DISCARDED || !documents.remove(document)) {
            throw new IllegalStateException("Document does not belong to this editable project");
        }
        updatedBy = Objects.requireNonNull(actor);
    }

    @Embedded
    private ProjectTimeline timeline;

    public void saveTimeline(ProjectTimeline details, UUID actor) {
        requireEditable();
        if (details != null) {
            details.validateDates();
        }
        if (!Objects.equals(timeline, details)) {
            updatedBy = Objects.requireNonNull(actor);
            timeline = details;
        }
    }

    @Embedded
    private ProjectFinancial financial;

    public void saveFinancial(ProjectFinancial details, UUID actor) {
        requireEditable();
        if (!Objects.equals(financial, details)) {
            updatedBy = Objects.requireNonNull(actor);
            financial = details;
        }
    }

    @ElementCollection
    @CollectionTable(name = "project_officer_assignments", joinColumns = @JoinColumn(name = "project_id"))
    @OrderColumn(name = "change_index")
    @org.hibernate.annotations.BatchSize(size = 50)
    @Getter(AccessLevel.NONE)
    private List<OfficerChange> officerHistory = new ArrayList<>();

    public Map<Role, UUID> getOfficers() {
        var current = new EnumMap<Role, UUID>(Role.class);
        for (OfficerChange change : officerHistory) {
            if (change.officerId() == null) {
                current.remove(change.role());
            } else {
                current.put(change.role(), change.officerId());
            }
        }
        return current;
    }

    public void replaceOfficers(Map<Role, UUID> assignments, UUID actor) {
        requireEditable();
        var current = getOfficers();
        var now = Instant.now();
        for (Role role : Role.values()) {
            UUID next = assignments.get(role);
            if (!Objects.equals(current.get(role), next)) {
                updatedBy = Objects.requireNonNull(actor);
                officerHistory.add(new OfficerChange(role, next, actor, now));
            }
        }
    }

    @ElementCollection
    @CollectionTable(name = "project_locations", joinColumns = @JoinColumn(name = "project_id"))
    @OrderColumn(name = "location_index")
    @org.hibernate.annotations.BatchSize(size = 50)
    private List<ProjectLocation> locations = new ArrayList<>();

    public List<ProjectLocation> getLocations() {
        return List.copyOf(locations);
    }

    public void replaceLocations(List<ProjectLocation> sites, UUID actor) {
        requireEditable();
        if (sites.stream().filter(ProjectLocation::primary).count() > 1) {
            throw new IllegalArgumentException("Select at most one primary location");
        }
        for (ProjectLocation site : sites) {
            if ((site.latitude() == null) != (site.longitude() == null)) {
                throw new IllegalArgumentException("Provide both latitude and longitude or leave both empty");
            }
        }
        if (!locations.equals(sites)) {
            updatedBy = Objects.requireNonNull(actor);
            // Mutating the owned collection lets Hibernate version the parent on flush.
            locations.clear();
            locations.addAll(sites);
        }
    }

    public static Project draft(String name, ProjectEntryType type, boolean csr, UUID actor) {
        Project project = new Project();
        project.projectName = name == null || name.isBlank() ? null : name.strip();
        project.entryType = type == null ? ProjectEntryType.NEW : type;
        project.csr = csr;
        project.createdBy = Objects.requireNonNull(actor);
        project.updatedBy = actor;
        return project;
    }

    public record BasicInfo(
            ProjectEntryType entryType, boolean csr, String projectName, String legacyReference,
            String financialYear, ProjectPriority priority, String description, UUID divisionId,
            String projectType, UUID schemeId, UUID orderingAuthorityId, UUID executingAgencyId
    ) {}

    public void saveBasicInfo(BasicInfo info, UUID actor) {
        requireEditable();
        updatedBy = Objects.requireNonNull(actor);
        entryType = Objects.requireNonNull(info.entryType());
        csr = info.csr();
        projectName = info.projectName();
        legacyReference = info.legacyReference();
        financialYear = info.financialYear();
        priority = info.priority();
        description = info.description();
        divisionId = info.divisionId();
        projectType = info.projectType();
        schemeId = info.schemeId();
        orderingAuthorityId = info.orderingAuthorityId();
        executingAgencyId = info.executingAgencyId();
    }

    private void requireEditable() {
        if (submissionStatus != ProjectSubmissionStatus.DRAFT && submissionStatus != ProjectSubmissionStatus.SUBMITTED) {
            throw new IllegalStateException("Discarded projects cannot be edited");
        }
    }

    @ElementCollection
    @CollectionTable(name = "project_activity", joinColumns = @JoinColumn(name = "project_id"))
    @OrderColumn(name = "activity_index")
    private List<ProjectActivity> activity = new ArrayList<>();

    public List<ProjectActivity> getActivity() {
        return List.copyOf(activity);
    }

    public void recordActivity(ProjectActivity event) {
        if (submissionStatus != ProjectSubmissionStatus.SUBMITTED) {
            throw new IllegalStateException("Activity requires a submitted project");
        }
        updatedBy = event.actorId();
        activity.add(event);
    }

    public void submit(String code, UUID actor) {
        if (submissionStatus != ProjectSubmissionStatus.DRAFT || projectCode != null) {
            throw new IllegalStateException("Only an uncoded draft can be submitted");
        }
        updatedBy = Objects.requireNonNull(actor);
        projectCode = Objects.requireNonNull(code);
        submissionStatus = ProjectSubmissionStatus.SUBMITTED;
    }

    public void discard(UUID actor) {
        if (submissionStatus != ProjectSubmissionStatus.DRAFT) {
            throw new IllegalStateException("Only a draft can be discarded");
        }
        updatedBy = Objects.requireNonNull(actor);
        submissionStatus = ProjectSubmissionStatus.DISCARDED;
    }
}
