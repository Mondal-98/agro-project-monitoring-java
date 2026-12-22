package com.agro.projectmonitoring.repository.master;

import com.agro.projectmonitoring.entity.master.OrderingAuthority;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface OrderingAuthorityRepository extends JpaRepository<OrderingAuthority, UUID> {
    @Query("""
            select d from OrderingAuthority d
            where (:active is null or d.active = :active)
              and (locate(lower(:search), lower(d.name)) > 0
                or locate(lower(:search), lower(d.code)) > 0)
            """)
    Page<OrderingAuthority> search(@Param("search") String search, @Param("active") Boolean active, Pageable pageable);

    boolean existsByCodeIgnoreCaseOrNameIgnoreCase(String code, String name);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);
}
