package com.agro.projectmonitoring.mapper.master;

import com.agro.projectmonitoring.dto.response.master.ExecutingAgencyResponse;
import com.agro.projectmonitoring.entity.master.ExecutingAgency;

public final class ExecutingAgencyMapper {
    private ExecutingAgencyMapper() {}

    public static ExecutingAgencyResponse toResponse(ExecutingAgency agency) {
        return new ExecutingAgencyResponse(agency.getId(), agency.getCode(), agency.getName(),
                agency.getDescription(), agency.isActive(), agency.getCreatedBy(),
                agency.getUpdatedBy(), agency.getCreatedAt(), agency.getUpdatedAt(),
                agency.getVersion());
    }
}
