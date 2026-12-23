package com.agro.projectmonitoring.dto.request.project;

import com.agro.projectmonitoring.enums.ProjectEntryType;
import com.agro.projectmonitoring.enums.ProjectPriority;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
public class ProjectBasicInfoRequest {
    @Setter
    @NotNull
    @PositiveOrZero
    private Long version;

    @Setter
    private ProjectEntryType entryType;

    @Setter
    private Boolean csr;

    @Size(max = 255)
    private String projectName;
    @Size(max = 100)
    private String legacyReference;
    @Size(max = 7)
    private String financialYear;
    private ProjectPriority priority;
    @Size(max = 500)
    private String description;
    private UUID divisionId;
    @Size(max = 150)
    private String projectType;
    private UUID schemeId;
    private UUID orderingAuthorityId;
    private UUID executingAgencyId;

    // A missing field preserves the draft value. Explicit null clears a nullable field.
    @Getter(lombok.AccessLevel.NONE)
    private boolean projectNamePresent;
    @Getter(lombok.AccessLevel.NONE)
    private boolean legacyReferencePresent;
    @Getter(lombok.AccessLevel.NONE)
    private boolean financialYearPresent;
    @Getter(lombok.AccessLevel.NONE)
    private boolean priorityPresent;
    @Getter(lombok.AccessLevel.NONE)
    private boolean descriptionPresent;
    @Getter(lombok.AccessLevel.NONE)
    private boolean divisionIdPresent;
    @Getter(lombok.AccessLevel.NONE)
    private boolean projectTypePresent;
    @Getter(lombok.AccessLevel.NONE)
    private boolean schemeIdPresent;
    @Getter(lombok.AccessLevel.NONE)
    private boolean orderingAuthorityIdPresent;
    @Getter(lombok.AccessLevel.NONE)
    private boolean executingAgencyIdPresent;

    public void setProjectName(String value) {
        projectName = value == null || value.isBlank() ? null : value.strip();
        projectNamePresent = true;
    }

    public String resolveProjectName(String current) {
        return projectNamePresent ? projectName : current;
    }

    public void setLegacyReference(String value) {
        legacyReference = value == null || value.isBlank() ? null : value.strip();
        legacyReferencePresent = true;
    }

    public String resolveLegacyReference(String current) {
        return legacyReferencePresent ? legacyReference : current;
    }

    public void setFinancialYear(String value) {
        financialYear = value == null || value.isBlank() ? null : value.strip();
        financialYearPresent = true;
    }

    public String resolveFinancialYear(String current) {
        return financialYearPresent ? financialYear : current;
    }

    public void setPriority(ProjectPriority value) {
        priority = value;
        priorityPresent = true;
    }

    public ProjectPriority resolvePriority(ProjectPriority current) {
        return priorityPresent ? priority : current;
    }

    public void setDescription(String value) {
        description = value == null || value.isBlank() ? null : value.strip();
        descriptionPresent = true;
    }

    public String resolveDescription(String current) {
        return descriptionPresent ? description : current;
    }

    public void setDivisionId(UUID value) {
        divisionId = value;
        divisionIdPresent = true;
    }

    public UUID resolveDivisionId(UUID current) {
        return divisionIdPresent ? divisionId : current;
    }

    public void setProjectType(String value) {
        projectType = value == null || value.isBlank() ? null : value.strip();
        projectTypePresent = true;
    }

    public String resolveProjectType(String current) {
        return projectTypePresent ? projectType : current;
    }

    public void setSchemeId(UUID value) {
        schemeId = value;
        schemeIdPresent = true;
    }

    public UUID resolveSchemeId(UUID current) {
        return schemeIdPresent ? schemeId : current;
    }

    public void setOrderingAuthorityId(UUID value) {
        orderingAuthorityId = value;
        orderingAuthorityIdPresent = true;
    }

    public UUID resolveOrderingAuthorityId(UUID current) {
        return orderingAuthorityIdPresent ? orderingAuthorityId : current;
    }

    public void setExecutingAgencyId(UUID value) {
        executingAgencyId = value;
        executingAgencyIdPresent = true;
    }

    public UUID resolveExecutingAgencyId(UUID current) {
        return executingAgencyIdPresent ? executingAgencyId : current;
    }
}
