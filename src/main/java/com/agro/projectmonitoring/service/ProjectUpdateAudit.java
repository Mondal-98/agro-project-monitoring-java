package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.response.project.ProjectDraftResponse;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.entity.project.Project;
import com.agro.projectmonitoring.entity.project.ProjectActivity;
import com.agro.projectmonitoring.mapper.project.ProjectDraftMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ProjectUpdateAudit {
    private final JdbcTemplate jdbc;
    private final JsonMapper json;

    String snapshot(Project project) {
        var activity = project.getActivity();
        return json.writeValueAsString(new Snapshot(ProjectDraftMapper.toResponse(project),
                activity.isEmpty() ? null : activity.getLast()));
    }

    private record Snapshot(ProjectDraftResponse project, ProjectActivity latestActivity) {}

    public record Entry(long auditId, long version, UUID actorId, String role, String section,
                        Instant changedAt, JsonNode before, JsonNode after) {}

    List<Entry> history(UUID id, long beforeId, int size) {
        if (beforeId <= 0 || size < 1 || size > 50) {
            throw new IllegalArgumentException("Use a positive beforeId and size between 1 and 50");
        }
        return jdbc.query("""
                SELECT audit_id, project_version, actor_id, actor_role, section_name, changed_at, before_json, after_json
                FROM project_update_audit WHERE project_id = ? AND audit_id < ?
                ORDER BY audit_id DESC LIMIT ?
                """, (rs, row) -> new Entry(rs.getLong(1), rs.getLong(2), UUID.fromString(rs.getString(3)),
                rs.getString(4), rs.getString(5), rs.getTimestamp(6).toInstant(),
                json.readTree(rs.getString(7)), json.readTree(rs.getString(8))), id.toString(), beforeId, size);
    }

    void log(Project project, User actor, String section, String before) {
        jdbc.update("""
                INSERT INTO project_update_audit
                (project_id, project_version, actor_id, actor_role, section_name, changed_at, before_json, after_json)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, project.getId().toString(), project.getVersion(), actor.getId().toString(),
                actor.getRole().name(), section, Timestamp.from(Instant.now()), before, snapshot(project));
    }
}
