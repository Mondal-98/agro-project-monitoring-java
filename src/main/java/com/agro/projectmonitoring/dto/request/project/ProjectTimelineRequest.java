package com.agro.projectmonitoring.dto.request.project;

import com.agro.projectmonitoring.entity.project.ProjectTimeline;
import com.agro.projectmonitoring.enums.ProjectStatus;
import com.agro.projectmonitoring.enums.ReportingFrequency;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ProjectTimelineRequest {
    @Getter @Setter @NotNull @PositiveOrZero
    private Long version;

    private LocalDate workOrderStartDate;
    private boolean workOrderStartDatePresent;

    public void setWorkOrderStartDate(LocalDate value) {
        workOrderStartDatePresent = true;
        workOrderStartDate = value;
    }

    private LocalDate expectedCompletionDate;
    private boolean expectedCompletionDatePresent;

    public void setExpectedCompletionDate(LocalDate value) {
        expectedCompletionDatePresent = true;
        expectedCompletionDate = value;
    }

    private LocalDate actualCompletionDate;
    private boolean actualCompletionDatePresent;

    public void setActualCompletionDate(LocalDate value) {
        actualCompletionDatePresent = true;
        actualCompletionDate = value;
    }

    private LocalDate progressAsOfDate;
    private boolean progressAsOfDatePresent;

    public void setProgressAsOfDate(LocalDate value) {
        progressAsOfDatePresent = true;
        progressAsOfDate = value;
    }

    @PositiveOrZero @DecimalMax("100") @Digits(integer = 3, fraction = 2)
    private BigDecimal physicalProgress;
    private boolean physicalProgressPresent;

    public void setPhysicalProgress(BigDecimal value) {
        physicalProgressPresent = true;
        physicalProgress = value;
    }

    @PositiveOrZero @DecimalMax("100") @Digits(integer = 3, fraction = 2)
    private BigDecimal financialProgress;
    private boolean financialProgressPresent;

    public void setFinancialProgress(BigDecimal value) {
        financialProgressPresent = true;
        financialProgress = value;
    }

    private ProjectStatus projectStatus;
    private boolean projectStatusPresent;

    public void setProjectStatus(ProjectStatus value) {
        projectStatusPresent = true;
        projectStatus = value;
    }

    private ReportingFrequency reportingFrequency;
    private boolean reportingFrequencyPresent;

    public void setReportingFrequency(ReportingFrequency value) {
        reportingFrequencyPresent = true;
        reportingFrequency = value;
    }

    public ProjectTimeline merge(ProjectTimeline current) {
        var result = new ProjectTimeline(
                workOrderStartDatePresent || current == null ? workOrderStartDate : current.workOrderStartDate(),
                expectedCompletionDatePresent || current == null ? expectedCompletionDate : current.expectedCompletionDate(),
                actualCompletionDatePresent || current == null ? actualCompletionDate : current.actualCompletionDate(),
                progressAsOfDatePresent || current == null ? progressAsOfDate : current.progressAsOfDate(),
                physicalProgressPresent || current == null ? physicalProgress : current.physicalProgress(),
                financialProgressPresent || current == null ? financialProgress : current.financialProgress(),
                projectStatusPresent || current == null ? projectStatus : current.projectStatus(),
                reportingFrequencyPresent || current == null ? reportingFrequency : current.reportingFrequency()
        );
        return result.equals(new ProjectTimeline(null, null, null, null, null, null, null, null)) ? null : result;
    }
}
