package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.master.SchemeRequest;
import com.agro.projectmonitoring.dto.response.master.SchemeResponse;
import com.agro.projectmonitoring.entity.master.Scheme;
import com.agro.projectmonitoring.exception.DuplicateResourceException;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.exception.ResourceNotFoundException;
import com.agro.projectmonitoring.mapper.master.SchemeMapper;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.SchemeRepository;
import com.agro.projectmonitoring.service.master.SchemeService;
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
public class SchemeServiceImpl implements SchemeService {
    private final SchemeRepository schemes;
    private final UserRepository users;

    private UUID requireAdmin(Jwt jwt) {
        var user = CurrentUser.requireActive(jwt, users);
        if (!user.getRole().isGlobal()) {
            throw new ForbiddenOperationException("Only CMD and Developer Admin can manage schemes");
        }
        return user.getId();
    }

    private Scheme find(UUID id) {
        return schemes.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Scheme not found"));
    }

    @Override
    @Transactional
    public SchemeResponse create(Jwt jwt, SchemeRequest request) {
        UUID actor = requireAdmin(jwt);
        var scheme = new Scheme(request.code(), request.name(), request.description(), actor);
        if (schemes.existsByCodeIgnoreCaseOrNameIgnoreCase(scheme.getCode(), scheme.getName())) {
            throw new DuplicateResourceException("Scheme code or name already exists");
        }
        return SchemeMapper.toResponse(schemes.saveAndFlush(scheme));
    }

    @Override
    public Page<SchemeResponse> list(Jwt jwt, String search, Boolean active, int page, int size) {
        requireAdmin(jwt);
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be 1 to 100");
        }
        var pageable = PageRequest.of(page, size, Sort.by("name", "id"));
        return schemes.search(search.strip(), active, pageable).map(SchemeMapper::toResponse);
    }

    @Override
    public SchemeResponse get(Jwt jwt, UUID id) {
        requireAdmin(jwt);
        return SchemeMapper.toResponse(find(id));
    }

    @Override
    @Transactional
    public SchemeResponse update(Jwt jwt, UUID id, SchemeRequest request) {
        UUID actor = requireAdmin(jwt);
        Scheme scheme = find(id);
        if (schemes.existsByCodeIgnoreCaseAndIdNot(request.code(), id)
                || schemes.existsByNameIgnoreCaseAndIdNot(request.name().strip(), id)) {
            throw new DuplicateResourceException("Scheme code or name already exists");
        }
        scheme.update(request.code(), request.name(), request.description(), actor);
        return SchemeMapper.toResponse(schemes.saveAndFlush(scheme));
    }

    @Override
    @Transactional
    public SchemeResponse changeStatus(Jwt jwt, UUID id, boolean active) {
        UUID actor = requireAdmin(jwt);
        Scheme scheme = find(id);
        scheme.changeStatus(active, actor);
        return SchemeMapper.toResponse(schemes.saveAndFlush(scheme));
    }
}
