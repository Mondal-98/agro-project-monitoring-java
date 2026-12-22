package com.agro.projectmonitoring.mapper.master;

import com.agro.projectmonitoring.dto.response.master.DivisionResponse;
import com.agro.projectmonitoring.entity.master.Division;

public final class DivisionMapper {
    private DivisionMapper() {}

    public static DivisionResponse toResponse(Division division) {
        return new DivisionResponse(division.getId(), division.getCode(), division.getName(),
                division.getDescription(), division.isActive(), division.getCreatedBy(),
                division.getUpdatedBy(), division.getCreatedAt(), division.getUpdatedAt(),
                division.getVersion());
    }
}
