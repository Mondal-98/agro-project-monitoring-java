package com.agro.projectmonitoring.repository;

import com.agro.projectmonitoring.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DepartmentRepository
        extends JpaRepository<Department, UUID> {

    Optional<Department> findByCodeIgnoreCase(String code);

    Optional<Department> findByIdAndActiveTrue(UUID id);

    List<Department> findAllByActiveTrueOrderByNameAsc();

    boolean existsByCodeIgnoreCase(String code);
}