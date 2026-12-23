package com.agro.projectmonitoring.entity.project;

import com.agro.projectmonitoring.enums.ProjectStatus;
import com.agro.projectmonitoring.enums.ReportingFrequency;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Embeddable
public record ProjectTimeline(
        @Column(table = "project_timelines", name = "work_order_start_date")
        LocalDate workOrderStartDate,
        @Column(table = "project_timelines", name = "expected_completion_date")
        LocalDate expectedCompletionDate,
        @Column(table = "project_timelines", name = "actual_completion_date")
        LocalDate actualCompletionDate,
        @Column(table = "project_timelines", name = "progress_as_of_date")
        LocalDate progressAsOfDate,
        @Column(table = "project_timelines", name = "physical_progress", precision = 5, scale = 2)
        BigDecimal physicalProgress,
        @Column(table = "project_timelines", name = "financial_progress", precision = 5, scale = 2)
        BigDecimal financialProgress,
        @Enumerated(EnumType.STRING)
        @Column(table = "project_timelines", name = "project_status", length = 20)
        ProjectStatus projectStatus,
        @Enumerated(EnumType.STRING)
        @Column(table = "project_timelines", name = "reporting_frequency", length = 20)
        ReportingFrequency reportingFrequency
) {
    public void validateDates() {
        if (workOrderStartDate == null) {
            return;
        }
        if (expectedCompletionDate != null && expectedCompletionDate.isBefore(workOrderStartDate)) {
            throw new IllegalArgumentException("Expected completion cannot precede work order start");
        }
        if (actualCompletionDate != null && actualCompletionDate.isBefore(workOrderStartDate)) {
            throw new IllegalArgumentException("Actual completion cannot precede work order start");
        }
    }

    @JsonProperty
    public Long durationDays() {
        return workOrderStartDate == null || expectedCompletionDate == null ? null
                : ChronoUnit.DAYS.between(workOrderStartDate, expectedCompletionDate);
    }

    @JsonProperty
    public LocalDate nextDueDate() {
        if (progressAsOfDate == null || reportingFrequency == null || projectStatus == ProjectStatus.COMPLETED) {
            return null;
        }
        return switch (reportingFrequency) {
            case DAILY -> progressAsOfDate.plusDays(1);
            case WEEKLY -> progressAsOfDate.plusWeeks(1);
            case FORTNIGHTLY -> progressAsOfDate.plusWeeks(2);
            case MONTHLY -> progressAsOfDate.plusMonths(1);
            case QUARTERLY -> progressAsOfDate.plusMonths(3);
        };
    }
}
