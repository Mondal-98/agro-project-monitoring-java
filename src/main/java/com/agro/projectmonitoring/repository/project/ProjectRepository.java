package com.agro.projectmonitoring.repository.project;

import com.agro.projectmonitoring.entity.project.Project;
import com.agro.projectmonitoring.enums.ProjectSubmissionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {
    Page<Project> findBySubmissionStatus(ProjectSubmissionStatus status, Pageable pageable);

    Optional<Project> findByIdAndSubmissionStatus(UUID id, ProjectSubmissionStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Project> findLockedByIdAndSubmissionStatus(UUID id, ProjectSubmissionStatus status);
}
