package com.sirius.DevMate.controller.dto.response;

import com.sirius.DevMate.controller.dto.request.KnowledgeDocumentRequest.Category;

import java.time.Instant;

public record KnowledgeDocumentDto(long id, Category category, String title, String content, Instant updatedAt) {}
