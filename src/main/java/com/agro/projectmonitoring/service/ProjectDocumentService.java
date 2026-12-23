package com.agro.projectmonitoring.service;

import com.agro.projectmonitoring.dto.request.project.ProjectDocumentRequest;
import com.agro.projectmonitoring.dto.response.project.ProjectDraftResponse;
import com.agro.projectmonitoring.entity.project.Project;
import com.agro.projectmonitoring.entity.project.ProjectDocument;
import com.agro.projectmonitoring.enums.ProjectSubmissionStatus;
import com.agro.projectmonitoring.exception.ForbiddenOperationException;
import com.agro.projectmonitoring.exception.ResourceNotFoundException;
import com.agro.projectmonitoring.mapper.project.ProjectDraftMapper;
import com.agro.projectmonitoring.repository.master.DocumentTypeRepository;
import com.agro.projectmonitoring.repository.project.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProjectDocumentService {
    private final ProjectCreationService creation;
    private final ProjectRepository projects;
    private final DocumentTypeRepository types;
    private final JdbcTemplate jdbc;

    @Transactional
    public ProjectDraftResponse upload(Jwt jwt, UUID id, ProjectDocumentRequest input, List<MultipartFile> files) {
        UUID actor = creation.requireAdmin(jwt);
        Project draft = creation.lockedDraft(id, input.version());
        attach(draft, actor, input, files, false);
        return ProjectDraftMapper.toResponse(projects.saveAndFlush(draft));
    }

    void attach(Project draft, UUID actor, ProjectDocumentRequest input, List<MultipartFile> files, boolean imagesOnly) {
        if (imagesOnly && input.sanctionOrder()) {
            throw new ForbiddenOperationException("Progress images cannot be sanction orders");
        }
        if (files == null || files.isEmpty() || (input.sanctionOrder() && files.size() != 1)) {
            throw new IllegalArgumentException("Select at least one file or exactly one sanction order");
        }
        if (!types.existsByIdAndActiveTrue(input.documentTypeId())) {
            throw new IllegalArgumentException("Select an active document type");
        }
        for (MultipartFile part : files) {
            var file = ProjectDocumentFile.read(part);
            if (imagesOnly && !file.mediaType().startsWith("image/")) {
                throw new ForbiddenOperationException("Only progress images are permitted");
            }
            UUID fileId = UUID.randomUUID();
            draft.addDocument(new ProjectDocument(fileId, input.documentTypeId(), input.title().strip(),
                    input.memo(), input.documentDate(), input.sanctionOrder(), file.name(), file.mediaType(),
                    file.content().length, actor, Instant.now()));
            jdbc.update("insert into project_document_files (id, content) values (?, ?)",
                    fileId.toString(), file.content());
        }
    }

    public List<ProjectDocument> list(Jwt jwt, UUID id) {
        var actor = creation.requireActive(jwt);
        var project = projects.findById(id)
                .filter(p -> p.getSubmissionStatus() != ProjectSubmissionStatus.DISCARDED)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        if (!actor.getRole().isGlobal() && (project.getSubmissionStatus() != ProjectSubmissionStatus.SUBMITTED
                || !actor.getId().equals(project.getOfficers().get(actor.getRole())))) {
            throw new ForbiddenOperationException("No access to project documents");
        }
        return project.getDocuments();
    }

    private ProjectDocument find(List<ProjectDocument> documents, UUID documentId) {
        return documents.stream().filter(doc -> doc.id().equals(documentId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
    }

    public ProjectDocument details(Jwt jwt, UUID id, UUID documentId) {
        return find(list(jwt, id), documentId);
    }

    public record Download(ProjectDocument document, byte[] content) {}

    public Download download(Jwt jwt, UUID id, UUID documentId) {
        var document = details(jwt, id, documentId);
        byte[] bytes = jdbc.queryForObject("select content from project_document_files where id = ?",
                byte[].class, document.id().toString());
        return new Download(document, bytes);
    }

    @Transactional
    public ProjectDraftResponse remove(Jwt jwt, UUID id, UUID documentId, Long version) {
        UUID actor = creation.requireAdmin(jwt);
        Project draft = creation.lockedDraft(id, version);
        draft.removeDocument(find(draft.getDocuments(), documentId), actor);
        var saved = projects.saveAndFlush(draft);
        jdbc.update("delete from project_document_files where id = ?", documentId.toString());
        return ProjectDraftMapper.toResponse(saved);
    }
}
