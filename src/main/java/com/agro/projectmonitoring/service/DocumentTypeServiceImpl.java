package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.master.DocumentTypeRequest;
import com.agro.projectmonitoring.dto.response.master.DocumentTypeResponse;
import com.agro.projectmonitoring.entity.master.DocumentType;
import com.agro.projectmonitoring.exception.DuplicateResourceException;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.exception.ResourceNotFoundException;
import com.agro.projectmonitoring.mapper.master.DocumentTypeMapper;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.DocumentTypeRepository;
import com.agro.projectmonitoring.service.master.DocumentTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DocumentTypeServiceImpl implements DocumentTypeService {
    private final DocumentTypeRepository documentTypes;
    private final UserRepository users;

    private UUID requireAdmin(Jwt jwt) {
        var user = CurrentUser.requireActive(jwt, users);
        if (!user.getRole().isGlobal()) {
            throw new ForbiddenOperationException("Only CMD and Developer Admin can manage document types");
        }
        return user.getId();
    }

    private DocumentType find(UUID id) {
        return documentTypes.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document type not found"));
    }

    @Override
    @Transactional
    public DocumentTypeResponse create(Jwt jwt, DocumentTypeRequest request) {
        UUID actor = requireAdmin(jwt);
        var documentType = new DocumentType(request.code(), request.name(), request.description(), actor);
        if (documentTypes.existsByCodeIgnoreCaseOrNameIgnoreCase(documentType.getCode(), documentType.getName())) {
            throw new DuplicateResourceException("Document type code or name already exists");
        }
        return DocumentTypeMapper.toResponse(documentTypes.saveAndFlush(documentType));
    }

    @Override
    public Page<DocumentTypeResponse> list(Jwt jwt, String search, Boolean active, int page, int size) {
        requireAdmin(jwt);
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be 1 to 100");
        }
        var pageable = PageRequest.of(page, size, Sort.by("name", "id"));
        return documentTypes.search(search.strip(), active, pageable).map(DocumentTypeMapper::toResponse);
    }

    @Override
    public DocumentTypeResponse get(Jwt jwt, UUID id) {
        requireAdmin(jwt);
        return DocumentTypeMapper.toResponse(find(id));
    }

    @Override
    @Transactional
    public DocumentTypeResponse update(Jwt jwt, UUID id, DocumentTypeRequest request) {
        UUID actor = requireAdmin(jwt);
        DocumentType documentType = find(id);
        if (documentTypes.existsByCodeIgnoreCaseAndIdNot(request.code(), id)
                || documentTypes.existsByNameIgnoreCaseAndIdNot(request.name().strip(), id)) {
            throw new DuplicateResourceException("Document type code or name already exists");
        }
        documentType.update(request.code(), request.name(), request.description(), actor);
        return DocumentTypeMapper.toResponse(documentTypes.saveAndFlush(documentType));
    }

    @Override
    @Transactional
    public DocumentTypeResponse changeStatus(Jwt jwt, UUID id, boolean active) {
        UUID actor = requireAdmin(jwt);
        DocumentType documentType = find(id);
        documentType.changeStatus(active, actor);
        return DocumentTypeMapper.toResponse(documentTypes.saveAndFlush(documentType));
    }
}
