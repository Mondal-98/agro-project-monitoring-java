package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.project.ProjectUpdateRequest.*;
import com.agro.projectmonitoring.entity.User;
import com.agro.projectmonitoring.entity.project.*;
import com.agro.projectmonitoring.enums.ProjectStatus;
import com.agro.projectmonitoring.enums.Role;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;

import java.time.Instant;
import java.util.*;

import static com.agro.projectmonitoring.entity.project.ProjectActivity.Action.*;

final class ProjectExtensionWorkflow {
    private ProjectExtensionWorkflow() {}

    static ProjectActivity pending(Project project) {
        var events = project.getActivity();
        for (var event : events.reversed()) {
            if (event.requestId() != null && event.action() != ACKNOWLEDGED) {
                return event.action() == REQUESTED || event.action() == FORWARDED ? event : null;
            }
        }
        return null;
    }

    static void request(Project project, User actor, Extension input) {
        Role next = switch (actor.getRole()) {
            case JE -> Role.AE;
            case AE -> Role.EE;
            default -> throw new ForbiddenOperationException("Only assigned AE and JE can request an extension");
        };
        var timeline = project.getTimeline();
        if (pending(project) != null || timeline.projectStatus() == ProjectStatus.COMPLETED
                || !input.requestedDate().isAfter(timeline.expectedCompletionDate())) {
            throw new IllegalArgumentException("Choose a later date for an incomplete project without a pending request");
        }
        project.recordActivity(new ProjectActivity(REQUESTED, actor.getId(), actor.getRole(), Instant.now(),
                input.reason().strip(), null, null, null, UUID.randomUUID(), timeline.expectedCompletionDate(),
                input.requestedDate(), next));
    }

    static void review(Project project, User actor, UUID requestId, Review input) {
        var request = pending(project);
        if (request == null || !request.requestId().equals(requestId)) {
            throw new IllegalArgumentException("No matching pending extension");
        }
        if (request.nextRole() != actor.getRole()) {
            throw new ForbiddenOperationException("This request is awaiting " + request.nextRole());
        }
        if (project.getActivity().stream().anyMatch(e -> requestId.equals(e.requestId())
                && actor.getId().equals(e.actorId()))) {
            throw new ForbiddenOperationException("An officer cannot review their own request or forwarding decision");
        }
        switch (input.decision()) {
            case FORWARD -> {
                Role next = switch (actor.getRole()) {
                    case AE -> Role.EE;
                    case EE -> Role.PROJECT_HEAD;
                    default -> throw new ForbiddenOperationException("Project Head must approve or reject");
                };
                append(project, request, actor, FORWARDED, input.reason(), next);
            }
            case APPROVE -> {
                if (actor.getRole() != Role.PROJECT_HEAD) {
                    throw new ForbiddenOperationException("Only Project Head can approve an extension");
                }
                var t = project.getTimeline();
                if (!request.originalDate().equals(t.expectedCompletionDate()) || t.projectStatus() == ProjectStatus.COMPLETED) {
                    throw new IllegalArgumentException("Project deadline or status changed");
                }
                project.saveTimeline(new ProjectTimeline(t.workOrderStartDate(), request.requestedDate(),
                        t.actualCompletionDate(), t.progressAsOfDate(), t.physicalProgress(), t.financialProgress(),
                        t.projectStatus(), t.reportingFrequency()), actor.getId());
                append(project, request, actor, APPROVED, input.reason(), request.actorRole());
            }
            case REJECT -> append(project, request, actor, REJECTED, input.reason(), request.actorRole());
        }
    }

    // Return the decision in reverse order through the roles that sent it up.
    static void acknowledge(Project project, User actor, UUID requestId) {
        var chain = project.getActivity().stream().filter(e -> requestId.equals(e.requestId())).toList();
        if (chain.isEmpty()) throw new IllegalArgumentException("Unknown extension");
        var last = chain.getLast();
        if (last.nextRole() != actor.getRole() || (last.action() != APPROVED
                && last.action() != REJECTED && last.action() != ACKNOWLEDGED)) {
            throw new ForbiddenOperationException("No decision awaiting your acknowledgement");
        }
        Role next = null;
        for (int i = 1; i < chain.size(); i++) {
            var step = chain.get(i);
            if (step.action() == FORWARDED && step.actorRole() == actor.getRole()) {
                next = chain.get(i - 1).actorRole();
            }
        }
        append(project, last, actor, ACKNOWLEDGED, "Decision received", next);
    }

    static void reconcile(Project project, User actor) {
        var request = pending(project);
        var t = project.getTimeline();
        if (request != null && (!request.originalDate().equals(t.expectedCompletionDate())
                || t.projectStatus() == ProjectStatus.COMPLETED)) {
            append(project, request, actor, SUPERSEDED, "Deadline changed or project completed", null);
        }
    }

    private static void append(Project project, ProjectActivity request, User actor,
                               ProjectActivity.Action action, String reason, Role next) {
        project.recordActivity(new ProjectActivity(action, actor.getId(), actor.getRole(), Instant.now(),
                reason.strip(), null, null, null, request.requestId(), request.originalDate(), request.requestedDate(), next));
    }
}
