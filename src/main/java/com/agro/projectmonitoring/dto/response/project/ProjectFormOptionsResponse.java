package com.agro.projectmonitoring.dto.response.project;

import java.util.List;

public record ProjectFormOptionsResponse(
        List<MasterOption> divisions,
        List<MasterOption> projectTypes,
        List<MasterOption> schemes,
        List<MasterOption> orderingAuthorities,
        List<MasterOption> executingAgencies,
        List<MasterOption> documentTypes
) {}
