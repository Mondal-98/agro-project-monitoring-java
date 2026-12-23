package com.agro.projectmonitoring.entity.project;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.time.LocalDate;

@Embeddable
public record ProjectFinancial(
        @Column(table = "project_financial_details", name = "sanctioned_amount", precision = 19, scale = 2)
        BigDecimal sanctionedAmount,
        @Column(table = "project_financial_details", name = "work_order_value", precision = 19, scale = 2)
        BigDecimal workOrderValue,
        @Column(table = "project_financial_details", name = "received_funds", precision = 19, scale = 2)
        BigDecimal receivedFunds,
        @Column(table = "project_financial_details", name = "initial_expenditure", precision = 19, scale = 2)
        BigDecimal initialExpenditure,
        @Column(table = "project_financial_details", name = "sanction_order_number", length = 100)
        String sanctionOrderNumber,
        @Column(table = "project_financial_details", name = "sanction_order_date")
        LocalDate sanctionOrderDate
) {
    @JsonProperty
    public BigDecimal balance() {
        return receivedFunds == null || initialExpenditure == null ? null : receivedFunds.subtract(initialExpenditure);
    }

    @JsonProperty
    public BigDecimal pendingFund() {
        return sanctionedAmount == null || receivedFunds == null ? null : sanctionedAmount.subtract(receivedFunds);
    }
}
