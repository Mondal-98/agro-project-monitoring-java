package com.agro.projectmonitoring.repository.project;

import com.agro.projectmonitoring.dto.request.project.ProjectFilter;
import com.agro.projectmonitoring.dto.response.project.ProjectListItem;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class ProjectReadRepository {
    private final NamedParameterJdbcTemplate jdbc;
    private static final DataClassRowMapper<ProjectListItem> MAPPER = new DataClassRowMapper<>(ProjectListItem.class) {
        @Override
        protected Object getColumnValue(ResultSet rs, int index, Class<?> type) throws SQLException {
            // MySQL DATETIME may otherwise be returned as LocalDateTime.
            if (type == Instant.class) return rs.getTimestamp(index).toInstant();
            return super.getColumnValue(rs, index, type);
        }
    };
    private static final String SELECT = """
            SELECT p.id, p.project_code, p.project_name, p.financial_year, p.entry_type, p.is_csr AS csr,
                   p.priority, t.project_status, d.name AS division_name, p.project_type,
                   s.name AS scheme_name, oa.name AS ordering_authority_name, ea.name AS executing_agency_name,
                   site.district, site.site_name, f.sanctioned_amount, f.work_order_value,
                   t.physical_progress, t.financial_progress, t.work_order_start_date, t.expected_completion_date,
                   p.updated_at
            FROM projects p
            LEFT JOIN divisions d ON d.id = p.division_id
            LEFT JOIN schemes s ON s.id = p.scheme_id
            LEFT JOIN ordering_authorities oa ON oa.id = p.ordering_authority_id
            LEFT JOIN executing_agencies ea ON ea.id = p.executing_agency_id
            LEFT JOIN project_locations site ON site.project_id = p.id AND site.is_primary = TRUE
            """;
    private static final String JOINS = """
            LEFT JOIN project_timelines t ON t.project_id = p.id
            LEFT JOIN project_financial_details f ON f.project_id = p.id
            """;
    private static final Map<String, String> SORT = Map.of(
            "updatedAt", "p.updated_at", "createdAt", "p.created_at",
            "projectCode", "p.project_code", "projectName", "p.project_name",
            "financialYear", "p.financial_year", "sanctionedAmount", "f.sanctioned_amount",
            "physicalProgress", "t.physical_progress", "financialProgress", "t.financial_progress",
            "workOrderStartDate", "t.work_order_start_date", "expectedCompletionDate", "t.expected_completion_date");

    public Optional<ProjectListItem> findVisible(User actor, UUID id) {
        var query = new Conditions(actor);
        query.equal("p.id", "id", id);
        return jdbc.query(SELECT + JOINS + query.sql, query.params, MAPPER).stream().findFirst();
    }

    public Page<ProjectListItem> list(User actor, ProjectFilter filter) {
        String order = SORT.get(filter.getSortBy());
        if (order == null || filter.getDirection() == null) {
            throw new IllegalArgumentException("Invalid project sort field or direction");
        }
        var page = PageRequest.of(filter.getPage(), filter.getSize(),
                Sort.by(filter.getDirection(), filter.getSortBy()));
        var query = new Conditions(actor);
        query.apply(filter);
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM projects p " + JOINS + query.sql,
                query.params, Long.class);
        if (page.getOffset() >= total) return new PageImpl<>(List.of(), page, total);
        query.params.put("limitRows", page.getPageSize());
        query.params.put("offsetRows", page.getOffset());
        String sql = SELECT + JOINS + query.sql + " ORDER BY " + order + " " + filter.getDirection().name()
                + ", p.id ASC LIMIT :limitRows OFFSET :offsetRows";
        return new PageImpl<>(jdbc.query(sql, query.params, MAPPER), page, total);
    }

    private static class Conditions {
        private final StringBuilder sql = new StringBuilder(" WHERE p.submission_status = 'SUBMITTED'");
        private final Map<String, Object> params = new HashMap<>();

        Conditions(User actor) {
            if (!actor.getRole().isGlobal()) {
                officer("viewer", Objects.requireNonNull(actor.getId()), actor.getRole());
            }
        }

        void apply(ProjectFilter f) {
            if (f.getSearch() != null && !f.getSearch().isBlank()) {
                params.put("search", f.getSearch().strip().toLowerCase(Locale.ROOT));
                sql.append("""
                         AND (LOCATE(:search, LOWER(p.project_name)) > 0
                           OR LOCATE(:search, LOWER(p.project_code)) > 0
                           OR LOCATE(:search, LOWER(p.legacy_reference)) > 0)
                        """);
            }
            equal("p.financial_year", "fy", f.getFinancialYear());
            equal("p.entry_type", "entryType", f.getEntryType());
            equal("p.priority", "priority", f.getPriority());
            equal("p.is_csr", "csr", f.getCsr());
            equal("p.division_id", "division", f.getDivisionId());
            if (f.getProjectType() != null && !f.getProjectType().isBlank()) {
                sql.append(" AND LOCATE(:projectType, LOWER(p.project_type)) > 0");
                params.put("projectType", f.getProjectType().strip().toLowerCase(Locale.ROOT));
            }
            equal("p.scheme_id", "scheme", f.getSchemeId());
            equal("p.ordering_authority_id", "authority", f.getOrderingAuthorityId());
            equal("p.executing_agency_id", "agency", f.getExecutingAgencyId());
            equal("t.project_status", "status", f.getProjectStatus());
            equal("t.reporting_frequency", "frequency", f.getReportingFrequency());
            range("t.work_order_start_date", "start", f.getStartFrom(), f.getStartTo());
            range("t.expected_completion_date", "completion", f.getExpectedCompletionFrom(), f.getExpectedCompletionTo());
            range("f.sanctioned_amount", "sanctionedAmount", f.getMinSanctionedAmount(), f.getMaxSanctionedAmount());
            if (f.getOfficerId() != null || f.getOfficerRole() != null) {
                officer("filter", f.getOfficerId(), f.getOfficerRole());
            }
            int before = sql.length();
            sql.append(" AND EXISTS (SELECT 1 FROM project_locations l WHERE l.project_id = p.id");
            int start = sql.length();
            location("state", f.getState());
            location("district", f.getDistrict());
            location("block", f.getBlock());
            location("municipality", f.getMunicipality());
            location("panchayat_samity", f.getPanchayatSamity());
            location("gram_panchayat", f.getGramPanchayat());
            location("village", f.getVillage());
            location("site_name", f.getSiteName());
            location("pin_code", f.getPinCode());
            if (sql.length() == start) sql.setLength(before);
            else sql.append(")");
        }

        private void location(String column, String value) {
            if (value != null && !value.isBlank()) {
                equal("LOWER(l." + column + ")", column, value.strip().toLowerCase(Locale.ROOT));
            }
        }

        private void officer(String key, UUID id, Role role) {
            if (role != null && !role.isProjectOfficer()) {
                throw new IllegalArgumentException("Select PROJECT_HEAD, EE, AE or JE");
            }
            // Check for a newer row across all officers, including removals.
            sql.append("""
                     AND EXISTS (SELECT 1 FROM project_officer_assignments a
                         WHERE a.project_id = p.id AND a.officer_id IS NOT NULL
                           AND NOT EXISTS (SELECT 1 FROM project_officer_assignments newer
                               WHERE newer.project_id = a.project_id AND newer.officer_role = a.officer_role
                                 AND newer.change_index > a.change_index)
                    """);
            equal("a.officer_id", key + "Id", id);
            equal("a.officer_role", key + "Role", role);
            sql.append(")");
        }

        private void equal(String column, String key, Object value) {
            if (value == null) return;
            sql.append(" AND ").append(column).append(" = :").append(key);
            params.put(key, value instanceof UUID || value instanceof Enum<?> ? value.toString() : value);
        }

        private <T extends Comparable<? super T>> void range(String column, String key, T from, T to) {
            if (from != null && to != null && from.compareTo(to) > 0) {
                throw new IllegalArgumentException("Invalid " + key + " range");
            }
            if (from != null) {
                sql.append(" AND ").append(column).append(" >= :").append(key).append("From");
                params.put(key + "From", from);
            }
            if (to != null) {
                sql.append(" AND ").append(column).append(" <= :").append(key).append("To");
                params.put(key + "To", to);
            }
        }
    }
}
