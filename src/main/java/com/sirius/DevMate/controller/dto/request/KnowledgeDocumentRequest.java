package com.sirius.DevMate.controller.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record KnowledgeDocumentRequest(
        @NotNull Category category,
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 20000) String content
) {
    public enum Category { OVERVIEW, REQUIREMENTS, WBS, MEETING_NOTES, PROGRESS, GUIDELINES }
}
