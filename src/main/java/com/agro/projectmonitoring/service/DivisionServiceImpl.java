package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.master.DivisionRequest;
import com.agro.projectmonitoring.dto.response.master.DivisionResponse;
import com.agro.projectmonitoring.entity.master.Division;
import com.agro.projectmonitoring.exception.DuplicateResourceException;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.exception.ResourceNotFoundException;
import com.agro.projectmonitoring.mapper.master.DivisionMapper;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.DivisionRepository;
import com.agro.projectmonitoring.service.master.DivisionService;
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
public class DivisionServiceImpl implements DivisionService {
    private final DivisionRepository divisions;
    private final UserRepository users;

    private UUID requireAdmin(Jwt jwt) {
        var user = CurrentUser.requireActive(jwt, users);
        if (!user.getRole().isGlobal()) {
            throw new ForbiddenOperationException("Only CMD and Developer Admin can manage divisions");
        }
        return user.getId();
    }

    private Division find(UUID id) {
        return divisions.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Division not found"));
    }

    @Override
    @Transactional
    public DivisionResponse create(Jwt jwt, DivisionRequest request) {
        UUID actor = requireAdmin(jwt);
        var division = new Division(request.code(), request.name(), request.description(), actor);
        if (divisions.existsByCodeIgnoreCaseOrNameIgnoreCase(division.getCode(), division.getName())) {
            throw new DuplicateResourceException("Division code or name already exists");
        }
        return DivisionMapper.toResponse(divisions.saveAndFlush(division));
    }

    @Override
    public Page<DivisionResponse> list(Jwt jwt, String search, Boolean active, int page, int size) {
        requireAdmin(jwt);
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be 1 to 100");
        }
        var pageable = PageRequest.of(page, size, Sort.by("name", "id"));
        return divisions.search(search.strip(), active, pageable).map(DivisionMapper::toResponse);
    }

    @Override
    public DivisionResponse get(Jwt jwt, UUID id) {
        requireAdmin(jwt);
        return DivisionMapper.toResponse(find(id));
    }

    @Override
    @Transactional
    public DivisionResponse update(Jwt jwt, UUID id, DivisionRequest request) {
        UUID actor = requireAdmin(jwt);
        Division division = find(id);
        if (divisions.existsByCodeIgnoreCaseAndIdNot(request.code(), id)
                || divisions.existsByNameIgnoreCaseAndIdNot(request.name().strip(), id)) {
            throw new DuplicateResourceException("Division code or name already exists");
        }
        division.update(request.code(), request.name(), request.description(), actor);
        return DivisionMapper.toResponse(divisions.saveAndFlush(division));
    }

    @Override
    @Transactional
    public DivisionResponse changeStatus(Jwt jwt, UUID id, boolean active) {
        UUID actor = requireAdmin(jwt);
        Division division = find(id);
        division.changeStatus(active, actor);
        return DivisionMapper.toResponse(divisions.saveAndFlush(division));
    }
}
