package com.agro.projectmonitoring.repository;
import com.agro.projectmonitoring.dto.response.project.OfficerOption;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.enums.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    List<OfficerOption> findByRoleAndStatusOrderByFullNameAscEmployeeCodeAsc(Role role, UserStatus status);

    Page<User> findByIdNot(UUID id, Pageable pageable);

    Page<User> findByDepartment_IdAndRoleIn(UUID departmentId, Set<Role> roles, Pageable pageable);

    Optional<User> findByMobileNumber(String mobileNumber);

    Optional<User> findByEmployeeCode(String employeeCode);

    boolean existsByMobileNumber(String mobileNumber);

    boolean existsByEmployeeCode(String employeeCode);

    boolean existsByRole(Role role);

    Optional<User> findByMobileNumberAndStatus(
            String mobileNumber,
            UserStatus status
    );
}
