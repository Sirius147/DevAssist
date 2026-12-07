package com.sirius.DevMate.controller;

import com.sirius.DevMate.controller.dto.request.KnowledgeDocumentRequest;
import com.sirius.DevMate.controller.dto.response.KnowledgeDocumentDto;
import com.sirius.DevMate.service.rag.KnowledgeDocumentService;
import com.sirius.DevMate.service.rag.ProjectSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import com.sirius.DevMate.service.rag.ProjectAnswerService;
import com.sirius.DevMate.service.rag.ProjectSourceService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@RequestMapping("/my-project/participation/{projectId}/knowledge")
public class ProjectKnowledgeController {
    private final ProjectSourceService sources;
    private final ProjectAnswerService answers;
    private final KnowledgeDocumentService documents;

    @PostMapping("/search")
    public List<ProjectSource> search(@PathVariable long projectId, @Valid @RequestBody SearchRequest request) {
        return sources.retrieve(projectId, request.query());
    }

    @PostMapping("/answer")
    public ProjectAnswerService.Answer answer(@PathVariable long projectId,
                                               @Valid @RequestBody AnswerRequest request) {
        var previous = request.previous();
        return answers.answer(projectId, request.query(), previous == null ? null
                : new ProjectAnswerService.PreviousTurn(previous.question(), previous.answer()));
    }

    @GetMapping("/documents")
    public List<KnowledgeDocumentDto> documents(@PathVariable long projectId) {
        return documents.list(projectId);
    }

    @PostMapping("/documents")
    @ResponseStatus(HttpStatus.CREATED)
    public void create(@PathVariable long projectId, @Valid @RequestBody KnowledgeDocumentRequest request) {
        documents.create(projectId, request);
    }

    @PutMapping("/documents/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable long projectId, @PathVariable long documentId,
                       @Valid @RequestBody KnowledgeDocumentRequest request) {
        documents.update(projectId, documentId, request);
    }

    @DeleteMapping("/documents/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long projectId, @PathVariable long documentId) {
        documents.delete(projectId, documentId);
    }

    public record SearchRequest(@NotBlank @Size(max = 1000) String query) {}

    public record AnswerRequest(@NotBlank @Size(max = 1000) String query, @Valid PreviousTurnRequest previous) {}

    public record PreviousTurnRequest(@NotBlank @Size(max = 1000) String question,
                                      @NotBlank @Size(max = 2000) String answer) {}
}
