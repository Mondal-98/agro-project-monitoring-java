package com.agro.projectmonitoring.repository.master;

import com.agro.projectmonitoring.entity.master.ExecutingAgency;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ExecutingAgencyRepository extends JpaRepository<ExecutingAgency, UUID> {
    @Query("""
            select d from ExecutingAgency d
            where (:active is null or d.active = :active)
              and (locate(lower(:search), lower(d.name)) > 0
                or locate(lower(:search), lower(d.code)) > 0)
            """)
    Page<ExecutingAgency> search(@Param("search") String search, @Param("active") Boolean active, Pageable pageable);

    boolean existsByCodeIgnoreCaseOrNameIgnoreCase(String code, String name);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);
}
