package com.agro.projectmonitoring.mapper.master;

import com.agro.projectmonitoring.dto.response.master.SchemeResponse;
import com.agro.projectmonitoring.entity.master.Scheme;

public final class SchemeMapper {
    private SchemeMapper() {}

    public static SchemeResponse toResponse(Scheme scheme) {
        return new SchemeResponse(scheme.getId(), scheme.getCode(), scheme.getName(),
                scheme.getDescription(), scheme.isActive(), scheme.getCreatedBy(),
                scheme.getUpdatedBy(), scheme.getCreatedAt(), scheme.getUpdatedAt(),
                scheme.getVersion());
    }
}
