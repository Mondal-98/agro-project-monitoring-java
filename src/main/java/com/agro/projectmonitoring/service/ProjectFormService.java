package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.response.project.OfficerOption;
import com.agro.projectmonitoring.dto.response.project.ProjectFormOptionsResponse;
import com.agro.projectmonitoring.dto.response.project.ProjectMetadataResponse;
import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.enums.UserStatus;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProjectFormService {
    private final UserRepository users;
    private final DivisionRepository divisions;
    private final ProjectTypeRepository projectTypes;
    private final SchemeRepository schemes;
    private final OrderingAuthorityRepository orderingAuthorities;
    private final ExecutingAgencyRepository executingAgencies;
    private final DocumentTypeRepository documentTypes;

    private void requireFormAccess(Jwt jwt) {
        if (!CurrentUser.requireActive(jwt, users).getRole().isGlobal()) {
            throw new ForbiddenOperationException("Only CMD and Developer Admin can access project forms");
        }
    }

    public List<OfficerOption> officers(Jwt jwt, Role role) {
        requireFormAccess(jwt);
        if (role != Role.PROJECT_HEAD && role != Role.EE && role != Role.AE && role != Role.JE) {
            throw new IllegalArgumentException("Select PROJECT_HEAD, EE, AE or JE");
        }
        return users.findByRoleAndStatusOrderByFullNameAscEmployeeCodeAsc(role, UserStatus.ACTIVE);
    }

    public ProjectMetadataResponse metadata(Jwt jwt) {
        requireFormAccess(jwt);
        return ProjectMetadataResponse.fromEnums();
    }

    public ProjectFormOptionsResponse options(Jwt jwt) {
        requireFormAccess(jwt);
        return new ProjectFormOptionsResponse(
                divisions.findByActiveTrueOrderByNameAscIdAsc(),
                projectTypes.findByActiveTrueOrderByNameAscIdAsc(),
                schemes.findByActiveTrueOrderByNameAscIdAsc(),
                orderingAuthorities.findByActiveTrueOrderByNameAscIdAsc(),
                executingAgencies.findByActiveTrueOrderByNameAscIdAsc(),
                documentTypes.findByActiveTrueOrderByNameAscIdAsc()
        );
    }
}
