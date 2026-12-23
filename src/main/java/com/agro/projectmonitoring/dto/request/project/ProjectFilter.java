package com.agro.projectmonitoring.dto.request.project;

import com.agro.projectmonitoring.enums.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
public class ProjectFilter {
    @Size(max = 255)
    private String search;
    @Pattern(regexp = "[0-9]{4}-[0-9]{2}")
    private String financialYear;
    private ProjectEntryType entryType;
    private ProjectPriority priority;
    private Boolean csr;
    private ProjectStatus projectStatus;
    private ReportingFrequency reportingFrequency;
    private UUID divisionId;
    @Size(max = 150)
    private String projectType;
    private UUID schemeId;
    private UUID orderingAuthorityId;
    private UUID executingAgencyId;
    private UUID officerId;
    private Role officerRole;
    private String state;
    private String district;
    private String block;
    private String municipality;
    private String panchayatSamity;
    private String gramPanchayat;
    private String village;
    private String siteName;
    @Pattern(regexp = "[0-9]{6}")
    private String pinCode;
    private LocalDate startFrom;
    private LocalDate startTo;
    private LocalDate expectedCompletionFrom;
    private LocalDate expectedCompletionTo;
    @PositiveOrZero
    private BigDecimal minSanctionedAmount;
    @PositiveOrZero
    private BigDecimal maxSanctionedAmount;
    @Min(0)
    private int page;
    @Min(1) @Max(100)
    private int size = 20;
    private String sortBy = "updatedAt";
    private Sort.Direction direction = Sort.Direction.DESC;
}
