package com.agro.projectmonitoring.dto.request.project;

import com.agro.projectmonitoring.entity.project.ProjectFinancial;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ProjectFinancialRequest {
    @Getter @Setter @NotNull @PositiveOrZero
    private Long version;

    @PositiveOrZero @Digits(integer = 17, fraction = 2)
    private BigDecimal sanctionedAmount;
    private boolean sanctionedAmountPresent;

    public void setSanctionedAmount(BigDecimal value) {
        sanctionedAmountPresent = true;
        sanctionedAmount = value;
    }

    @PositiveOrZero @Digits(integer = 17, fraction = 2)
    private BigDecimal workOrderValue;
    private boolean workOrderValuePresent;

    public void setWorkOrderValue(BigDecimal value) {
        workOrderValuePresent = true;
        workOrderValue = value;
    }

    @PositiveOrZero @Digits(integer = 17, fraction = 2)
    private BigDecimal receivedFunds;
    private boolean receivedFundsPresent;

    public void setReceivedFunds(BigDecimal value) {
        receivedFundsPresent = true;
        receivedFunds = value;
    }

    @PositiveOrZero @Digits(integer = 17, fraction = 2)
    private BigDecimal initialExpenditure;
    private boolean initialExpenditurePresent;

    public void setInitialExpenditure(BigDecimal value) {
        initialExpenditurePresent = true;
        initialExpenditure = value;
    }

    @Size(max = 100)
    private String sanctionOrderNumber;
    private boolean sanctionOrderNumberPresent;

    public void setSanctionOrderNumber(String value) {
        sanctionOrderNumberPresent = true;
        sanctionOrderNumber = value == null || value.isBlank() ? null : value.strip();
    }

    private LocalDate sanctionOrderDate;
    private boolean sanctionOrderDatePresent;

    public void setSanctionOrderDate(LocalDate value) {
        sanctionOrderDatePresent = true;
        sanctionOrderDate = value;
    }

    public ProjectFinancial merge(ProjectFinancial current) {
        var result = new ProjectFinancial(
                sanctionedAmountPresent || current == null ? sanctionedAmount : current.sanctionedAmount(),
                workOrderValuePresent || current == null ? workOrderValue : current.workOrderValue(),
                receivedFundsPresent || current == null ? receivedFunds : current.receivedFunds(),
                initialExpenditurePresent || current == null ? initialExpenditure : current.initialExpenditure(),
                sanctionOrderNumberPresent || current == null ? sanctionOrderNumber : current.sanctionOrderNumber(),
                sanctionOrderDatePresent || current == null ? sanctionOrderDate : current.sanctionOrderDate()
        );
        return result.equals(new ProjectFinancial(null, null, null, null, null, null)) ? null : result;
    }
}
