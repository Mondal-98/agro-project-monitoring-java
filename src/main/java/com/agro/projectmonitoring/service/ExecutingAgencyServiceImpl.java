package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.master.ExecutingAgencyRequest;
import com.agro.projectmonitoring.dto.response.master.ExecutingAgencyResponse;
import com.agro.projectmonitoring.entity.master.ExecutingAgency;
import com.agro.projectmonitoring.exception.DuplicateResourceException;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.exception.ResourceNotFoundException;
import com.agro.projectmonitoring.mapper.master.ExecutingAgencyMapper;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.ExecutingAgencyRepository;
import com.agro.projectmonitoring.service.master.ExecutingAgencyService;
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
public class ExecutingAgencyServiceImpl implements ExecutingAgencyService {
    private final ExecutingAgencyRepository agencies;
    private final UserRepository users;

    private UUID requireAdmin(Jwt jwt) {
        var user = CurrentUser.requireActive(jwt, users);
        if (!user.getRole().isGlobal()) {
            throw new ForbiddenOperationException("Only CMD and Developer Admin can manage executing agencies");
        }
        return user.getId();
    }

    private ExecutingAgency find(UUID id) {
        return agencies.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Executing agency not found"));
    }

    @Override
    @Transactional
    public ExecutingAgencyResponse create(Jwt jwt, ExecutingAgencyRequest request) {
        UUID actor = requireAdmin(jwt);
        var agency = new ExecutingAgency(request.code(), request.name(), request.description(), actor);
        if (agencies.existsByCodeIgnoreCaseOrNameIgnoreCase(agency.getCode(), agency.getName())) {
            throw new DuplicateResourceException("Executing agency code or name already exists");
        }
        return ExecutingAgencyMapper.toResponse(agencies.saveAndFlush(agency));
    }

    @Override
    public Page<ExecutingAgencyResponse> list(Jwt jwt, String search, Boolean active, int page, int size) {
        requireAdmin(jwt);
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be 1 to 100");
        }
        var pageable = PageRequest.of(page, size, Sort.by("name", "id"));
        return agencies.search(search.strip(), active, pageable).map(ExecutingAgencyMapper::toResponse);
    }

    @Override
    public ExecutingAgencyResponse get(Jwt jwt, UUID id) {
        requireAdmin(jwt);
        return ExecutingAgencyMapper.toResponse(find(id));
    }

    @Override
    @Transactional
    public ExecutingAgencyResponse update(Jwt jwt, UUID id, ExecutingAgencyRequest request) {
        UUID actor = requireAdmin(jwt);
        ExecutingAgency agency = find(id);
        if (agencies.existsByCodeIgnoreCaseAndIdNot(request.code(), id)
                || agencies.existsByNameIgnoreCaseAndIdNot(request.name().strip(), id)) {
            throw new DuplicateResourceException("Executing agency code or name already exists");
        }
        agency.update(request.code(), request.name(), request.description(), actor);
        return ExecutingAgencyMapper.toResponse(agencies.saveAndFlush(agency));
    }

    @Override
    @Transactional
    public ExecutingAgencyResponse changeStatus(Jwt jwt, UUID id, boolean active) {
        UUID actor = requireAdmin(jwt);
        ExecutingAgency agency = find(id);
        agency.changeStatus(active, actor);
        return ExecutingAgencyMapper.toResponse(agencies.saveAndFlush(agency));
    }
}
