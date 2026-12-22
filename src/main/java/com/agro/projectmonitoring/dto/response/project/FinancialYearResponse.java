package com.agro.projectmonitoring.dto.response.project;

import java.util.List;

public record FinancialYearResponse(String currentFinancialYear, List<String> financialYears) {}
