package com.agro.projectmonitoring.dto.response.project;

import com.agro.projectmonitoring.enums.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ProjectListItem(
        UUID id, String projectCode, String projectName, String financialYear,
        ProjectEntryType entryType, boolean csr, ProjectPriority priority, ProjectStatus projectStatus,
        String divisionName, String projectTypeName, String schemeName,
        String orderingAuthorityName, String executingAgencyName,
        String district, String siteName, BigDecimal sanctionedAmount, BigDecimal workOrderValue,
        BigDecimal physicalProgress, BigDecimal financialProgress,
        LocalDate workOrderStartDate, LocalDate expectedCompletionDate, Instant updatedAt
) {}
