package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.entity.project.Project;
import com.agro.projectmonitoring.entity.project.ProjectLocation;
import com.agro.projectmonitoring.enums.ProjectStatus;
import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.enums.UserStatus;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ProjectSubmissionValidator {
    private final FinancialYearService years;
    private final DivisionRepository divisions;
    private final SchemeRepository schemes;
    private final OrderingAuthorityRepository authorities;
    private final ExecutingAgencyRepository agencies;
    private final UserRepository users;
    private final DocumentTypeRepository documentTypes;

    public enum Section { BASIC_INFO, LOCATIONS, FINANCIAL, TIMELINE, OFFICERS, DOCUMENTS }

    public Map<String, String> validate(Project project) {
        return validate(project, EnumSet.allOf(Section.class));
    }

    Map<String, String> validate(Project project, EnumSet<Section> sections) {
        var errors = new LinkedHashMap<String, String>();
        for (var section : sections) {
            switch (section) {
                case BASIC_INFO -> validateBasic(project, errors);
                case LOCATIONS -> validateLocations(project, errors);
                case FINANCIAL -> validateFinancial(project, errors);
                case TIMELINE -> validateTimeline(project, errors);
                case OFFICERS -> validateOfficers(project, errors);
                case DOCUMENTS -> validateDocuments(project, errors);
            }
        }
        return errors;
    }

    private void validateBasic(Project project, Map<String, String> errors) {
        required(errors, "projectName", project.getProjectName());
        required(errors, "priority", project.getPriority());
        if (!years.isSelectable(project.getFinancialYear())) {
            errors.put("financialYear", "Choose an available financial year");
        }
        active(errors, "divisionId", project.getDivisionId(), divisions);
        active(errors, "schemeId", project.getSchemeId(), schemes);
        active(errors, "orderingAuthorityId", project.getOrderingAuthorityId(), authorities);
        active(errors, "executingAgencyId", project.getExecutingAgencyId(), agencies);
    }

    private void validateLocations(Project project, Map<String, String> errors) {
        var locations = project.getLocations();
        if (locations.stream().filter(ProjectLocation::primary).count() != 1) {
            errors.put("locations", "Select exactly one primary location");
        }
        for (int i = 0; i < locations.size(); i++) {
            var location = locations.get(i);
            String prefix = "locations[" + i + "].";
            required(errors, prefix + "state", location.state());
            required(errors, prefix + "district", location.district());
            required(errors, prefix + "siteName", location.siteName());
            required(errors, prefix + "pinCode", location.pinCode());
            if (location.block() == null && location.municipality() == null) {
                errors.put(prefix + "block", "Provide a block or municipality");
            }
        }
    }

    private void validateOfficers(Project project, Map<String, String> errors) {
        var officers = project.getOfficers();
        for (Role role : List.of(Role.PROJECT_HEAD, Role.EE, Role.AE, Role.JE)) {
            UUID id = officers.get(role);
            if (id == null || users.findById(id)
                    .filter(user -> user.getRole() == role && user.getStatus() == UserStatus.ACTIVE).isEmpty()) {
                errors.put("officers." + role, "Select an active " + role);
            }
        }
    }

    private void validateDocuments(Project project, Map<String, String> errors) {
        var documents = project.getDocuments();
        for (int i = 0; i < documents.size(); i++) {
            active(errors, "documents[" + i + "].documentTypeId", documents.get(i).documentTypeId(), documentTypes);
        }
    }

    private static void validateFinancial(Project project, Map<String, String> errors) {
        var details = project.getFinancial();
        if (details == null) {
            errors.put("financial", "Complete financial information");
            return;
        }
        required(errors, "financial.sanctionedAmount", details.sanctionedAmount());
        required(errors, "financial.workOrderValue", details.workOrderValue());
        required(errors, "financial.receivedFunds", details.receivedFunds());
        required(errors, "financial.initialExpenditure", details.initialExpenditure());
        required(errors, "financial.sanctionOrderNumber", details.sanctionOrderNumber());
        required(errors, "financial.sanctionOrderDate", details.sanctionOrderDate());
    }

    private static void validateTimeline(Project project, Map<String, String> errors) {
        var timeline = project.getTimeline();
        if (timeline == null) {
            errors.put("timeline", "Complete timeline information");
            return;
        }
        required(errors, "timeline.projectStatus", timeline.projectStatus());
        required(errors, "timeline.workOrderStartDate", timeline.workOrderStartDate());
        required(errors, "timeline.expectedCompletionDate", timeline.expectedCompletionDate());
        required(errors, "timeline.progressAsOfDate", timeline.progressAsOfDate());
        required(errors, "timeline.physicalProgress", timeline.physicalProgress());
        required(errors, "timeline.financialProgress", timeline.financialProgress());
        if (timeline.projectStatus() == ProjectStatus.COMPLETED) {
            required(errors, "timeline.actualCompletionDate", timeline.actualCompletionDate());
            if (BigDecimal.valueOf(100).compareTo(timeline.physicalProgress() == null
                    ? BigDecimal.ZERO : timeline.physicalProgress()) != 0) {
                errors.put("timeline.physicalProgress", "Completed projects require 100% physical progress");
            }
        } else {
            required(errors, "timeline.reportingFrequency", timeline.reportingFrequency());
        }
    }

    private static void required(Map<String, String> errors, String field, Object value) {
        if (value == null || value instanceof String text && text.isBlank()) {
            errors.put(field, "Required for submission");
        }
    }

    private static void active(Map<String, String> errors, String field, UUID id, MasterRepository<?> repository) {
        if (id == null || !repository.existsByIdAndActiveTrue(id)) {
            errors.put(field, "Select an active record");
        }
    }
}
