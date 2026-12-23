package com.agro.projectmonitoring.repository.master;

import com.agro.projectmonitoring.dto.response.project.MasterOption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.List;
import java.util.UUID;

@NoRepositoryBean
public interface MasterRepository<T> extends JpaRepository<T, UUID> {
    boolean existsByIdAndActiveTrue(UUID id);

    List<MasterOption> findByActiveTrueOrderByNameAscIdAsc();
}
