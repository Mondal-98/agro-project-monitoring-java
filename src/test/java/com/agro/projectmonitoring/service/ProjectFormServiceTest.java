package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.response.project.MasterOption;
import com.agro.projectmonitoring.dto.response.project.OfficerOption;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.enums.UserStatus;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.repository.UserRepository;
import com.agro.projectmonitoring.repository.master.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProjectFormServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final DivisionRepository divisions = mock(DivisionRepository.class);
    private final ProjectTypeRepository projectTypes = mock(ProjectTypeRepository.class);
    private final SchemeRepository schemes = mock(SchemeRepository.class);
    private final OrderingAuthorityRepository orderingAuthorities = mock(OrderingAuthorityRepository.class);
    private final ExecutingAgencyRepository executingAgencies = mock(ExecutingAgencyRepository.class);
    private final DocumentTypeRepository documentTypes = mock(DocumentTypeRepository.class);
    private final ProjectFormService service = new ProjectFormService(users, divisions, projectTypes,
            schemes, orderingAuthorities, executingAgencies, documentTypes);
    private final UUID id = UUID.randomUUID();
    private final Jwt jwt = Jwt.withTokenValue("test").header("alg", "RS256")
            .claim("userId", id.toString()).build();
    private final User actor = mock(User.class);

    ProjectFormServiceTest() {
        when(users.findById(id)).thenReturn(Optional.of(actor));
        when(actor.getStatus()).thenReturn(UserStatus.ACTIVE);
    }

    private List<MasterOption> options(String name) {
        return List.of(new MasterOption(id, "CODE", name));
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void restrictsAndMapsEachDropdown(Role role) {
        when(actor.getRole()).thenReturn(role);
        if (role != Role.CMD && role != Role.DEVELOPER_ADMIN) {
            assertThrows(ForbiddenOperationException.class, () -> service.options(jwt));
            verifyNoInteractions(divisions, projectTypes, schemes, orderingAuthorities, executingAgencies, documentTypes);
            return;
        }
        when(divisions.findByActiveTrueOrderByNameAscIdAsc()).thenReturn(options("Division"));
        when(projectTypes.findByActiveTrueOrderByNameAscIdAsc()).thenReturn(options("ProjectType"));
        when(schemes.findByActiveTrueOrderByNameAscIdAsc()).thenReturn(options("Scheme"));
        when(orderingAuthorities.findByActiveTrueOrderByNameAscIdAsc()).thenReturn(options("OrderingAuthority"));
        when(executingAgencies.findByActiveTrueOrderByNameAscIdAsc()).thenReturn(options("ExecutingAgency"));
        when(documentTypes.findByActiveTrueOrderByNameAscIdAsc()).thenReturn(options("DocumentType"));
        var result = service.options(jwt);
        assertEquals(options("Division"), result.divisions());
        assertEquals(options("ProjectType"), result.projectTypes());
        assertEquals(options("Scheme"), result.schemes());
        assertEquals(options("OrderingAuthority"), result.orderingAuthorities());
        assertEquals(options("ExecutingAgency"), result.executingAgencies());
        assertEquals(options("DocumentType"), result.documentTypes());
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void metadataRequiresAdminAndReturnsAllDropdowns(Role role) {
        when(actor.getRole()).thenReturn(role);
        if (role == Role.CMD || role == Role.DEVELOPER_ADMIN) {
            var data = service.metadata(jwt);
            assertEquals(List.of("NEW", "EXISTING"), data.projectEntryTypes().stream().map(Enum::name).toList());
            assertEquals(List.of("NORMAL", "HIGH", "CRITICAL"), data.priorities().stream().map(Enum::name).toList());
            assertEquals(List.of("NOT_STARTED", "ONGOING", "ON_HOLD", "COMPLETED"),
                    data.projectStatuses().stream().map(Enum::name).toList());
            assertEquals(List.of("DAILY", "WEEKLY", "FORTNIGHTLY", "MONTHLY", "QUARTERLY"),
                    data.reportingFrequencies().stream().map(Enum::name).toList());
        } else {
            assertThrows(ForbiddenOperationException.class, () -> service.metadata(jwt));
        }
        verifyNoInteractions(divisions, projectTypes, schemes, orderingAuthorities, executingAgencies, documentTypes);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void onlyAdminsCanRequestOfficers(Role role) {
        when(actor.getRole()).thenReturn(role);
        if (role == Role.CMD || role == Role.DEVELOPER_ADMIN) {
            assertTrue(service.officers(jwt, Role.EE).isEmpty());
        } else {
            assertThrows(ForbiddenOperationException.class, () -> service.officers(jwt, Role.EE));
            verify(users, never()).findByRoleAndStatusOrderByFullNameAscEmployeeCodeAsc(any(), any());
        }
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"PROJECT_HEAD", "EE", "AE", "JE"})
    void requestsActiveOfficersForSelectedRole(Role role) {
        when(actor.getRole()).thenReturn(Role.CMD);
        var expected = List.of(new OfficerOption(UUID.randomUUID(), "Test Officer", "EMP01", role));
        when(users.findByRoleAndStatusOrderByFullNameAscEmployeeCodeAsc(role, UserStatus.ACTIVE))
                .thenReturn(expected);
        assertEquals(expected, service.officers(jwt, role));
    }

    @ParameterizedTest
    @NullSource
    @EnumSource(value = Role.class, names = {"CMD", "DEVELOPER_ADMIN"})
    void rejectsMissingOrAdministrativeRole(Role role) {
        when(actor.getRole()).thenReturn(Role.CMD);
        assertThrows(IllegalArgumentException.class, () -> service.officers(jwt, role));
        verify(users, never()).findByRoleAndStatusOrderByFullNameAscEmployeeCodeAsc(any(), any());
    }

    @Test
    void emptyMastersReturnEmptyLists() {
        when(actor.getRole()).thenReturn(Role.CMD);
        var result = service.options(jwt);
        assertTrue(result.divisions().isEmpty());
        assertTrue(result.documentTypes().isEmpty());
    }
}
