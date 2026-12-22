package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.master.OrderingAuthorityRequest;
import com.agro.projectmonitoring.dto.response.master.OrderingAuthorityResponse;
import com.agro.projectmonitoring.entity.master.OrderingAuthority;
import com.agro.projectmonitoring.exception.DuplicateResourceException;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.exception.ResourceNotFoundException;
import com.agro.projectmonitoring.mapper.master.OrderingAuthorityMapper;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.OrderingAuthorityRepository;
import com.agro.projectmonitoring.service.master.OrderingAuthorityService;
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
public class OrderingAuthorityServiceImpl implements OrderingAuthorityService {
    private final OrderingAuthorityRepository authorities;
    private final UserRepository users;

    private UUID requireAdmin(Jwt jwt) {
        var user = CurrentUser.requireActive(jwt, users);
        if (!user.getRole().isGlobal()) {
            throw new ForbiddenOperationException("Only CMD and Developer Admin can manage ordering authorities");
        }
        return user.getId();
    }

    private OrderingAuthority find(UUID id) {
        return authorities.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ordering authority not found"));
    }

    @Override
    @Transactional
    public OrderingAuthorityResponse create(Jwt jwt, OrderingAuthorityRequest request) {
        UUID actor = requireAdmin(jwt);
        var authority = new OrderingAuthority(request.code(), request.name(), request.description(), actor);
        if (authorities.existsByCodeIgnoreCaseOrNameIgnoreCase(authority.getCode(), authority.getName())) {
            throw new DuplicateResourceException("Ordering authority code or name already exists");
        }
        return OrderingAuthorityMapper.toResponse(authorities.saveAndFlush(authority));
    }

    @Override
    public Page<OrderingAuthorityResponse> list(Jwt jwt, String search, Boolean active, int page, int size) {
        requireAdmin(jwt);
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be 1 to 100");
        }
        var pageable = PageRequest.of(page, size, Sort.by("name", "id"));
        return authorities.search(search.strip(), active, pageable).map(OrderingAuthorityMapper::toResponse);
    }

    @Override
    public OrderingAuthorityResponse get(Jwt jwt, UUID id) {
        requireAdmin(jwt);
        return OrderingAuthorityMapper.toResponse(find(id));
    }

    @Override
    @Transactional
    public OrderingAuthorityResponse update(Jwt jwt, UUID id, OrderingAuthorityRequest request) {
        UUID actor = requireAdmin(jwt);
        OrderingAuthority authority = find(id);
        if (authorities.existsByCodeIgnoreCaseAndIdNot(request.code(), id)
                || authorities.existsByNameIgnoreCaseAndIdNot(request.name().strip(), id)) {
            throw new DuplicateResourceException("Ordering authority code or name already exists");
        }
        authority.update(request.code(), request.name(), request.description(), actor);
        return OrderingAuthorityMapper.toResponse(authorities.saveAndFlush(authority));
    }

    @Override
    @Transactional
    public OrderingAuthorityResponse changeStatus(Jwt jwt, UUID id, boolean active) {
        UUID actor = requireAdmin(jwt);
        OrderingAuthority authority = find(id);
        authority.changeStatus(active, actor);
        return OrderingAuthorityMapper.toResponse(authorities.saveAndFlush(authority));
    }
}
