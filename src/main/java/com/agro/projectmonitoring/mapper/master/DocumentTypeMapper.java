package com.agro.projectmonitoring.mapper.master;

import com.agro.projectmonitoring.dto.response.master.DocumentTypeResponse;
import com.agro.projectmonitoring.entity.master.DocumentType;

public final class DocumentTypeMapper {
    private DocumentTypeMapper() {}

    public static DocumentTypeResponse toResponse(DocumentType documentType) {
        return new DocumentTypeResponse(documentType.getId(), documentType.getCode(), documentType.getName(),
                documentType.getDescription(), documentType.isActive(), documentType.getCreatedBy(),
                documentType.getUpdatedBy(), documentType.getCreatedAt(), documentType.getUpdatedAt(),
                documentType.getVersion());
    }
}
