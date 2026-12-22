package com.agro.projectmonitoring.mapper.master;

import com.agro.projectmonitoring.dto.response.master.ProjectTypeResponse;
import com.agro.projectmonitoring.entity.master.ProjectType;

public final class ProjectTypeMapper {
    private ProjectTypeMapper() {}

    public static ProjectTypeResponse toResponse(ProjectType projectType) {
        return new ProjectTypeResponse(projectType.getId(), projectType.getCode(), projectType.getName(),
                projectType.getDescription(), projectType.isActive(), projectType.getCreatedBy(),
                projectType.getUpdatedBy(), projectType.getCreatedAt(), projectType.getUpdatedAt(),
                projectType.getVersion());
    }
}
