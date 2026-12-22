package com.agro.projectmonitoring.mapper.master;

import com.agro.projectmonitoring.dto.response.master.OrderingAuthorityResponse;
import com.agro.projectmonitoring.entity.master.OrderingAuthority;

public final class OrderingAuthorityMapper {
    private OrderingAuthorityMapper() {}

    public static OrderingAuthorityResponse toResponse(OrderingAuthority authority) {
        return new OrderingAuthorityResponse(authority.getId(), authority.getCode(), authority.getName(),
                authority.getDescription(), authority.isActive(), authority.getCreatedBy(),
                authority.getUpdatedBy(), authority.getCreatedAt(), authority.getUpdatedAt(),
                authority.getVersion());
    }
}
