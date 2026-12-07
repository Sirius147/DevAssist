package com.sirius.DevMate.service.rag;

import com.sirius.DevMate.service.project.ProjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;


import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProjectSourceService {
    private static final int CANDIDATES = 8;
    private static final int TOP_K = 5;

    private final ProjectService projects;
    private final ProjectRetrieval retrieval;
    private final KnowledgeDocumentService knowledge;
    private final ProjectChunking chunking;

    private final PgVectorProjectRetrieval vectorRetrieval;
    private final ObjectProvider<EmbeddingModel> embeddingModels;

    public List<ProjectSource> retrieve(long projectId, String query) {
        List<ProjectSource> sources = collect(projectId);
        List<ProjectSource> lexical = retrieval.bm25(query, sources, CANDIDATES);
        EmbeddingModel embeddingModel = embeddingModels.getIfAvailable();
        if (embeddingModel == null) {
            return lexical.stream().limit(TOP_K).toList();
        }
        try {
            var semantic = vectorRetrieval.search(projectId, embeddingModel, query, sources, CANDIDATES);
            return retrieval.reciprocalRankFusion(List.of(lexical, semantic), TOP_K);
        } catch (RuntimeException ex) {
            log.warn("Project vector retrieval failed: {}", ex.getClass().getSimpleName());
            return lexical.stream().limit(TOP_K).toList();
        }
    }

    List<ProjectSource> apiInventory(long projectId) {
        // The same project permission check as the normal API specification list.
        return projects.getDoc(projectId).content().stream()
                .map(doc -> new ProjectSource("api:" + doc.docId(), doc.name(),
                        (Objects.toString(doc.method(), "") + " " + text(doc.path())).strip()))
                .toList();
    }

    List<ProjectSource> collect(long projectId) {
        // Collaboration service checks membership before returning any project material.
        var documents = projects.getDoc(projectId).content();
        var todos = projects.getTodoList(projectId).content();
        var project = projects.getProjectById(projectId);
        List<ProjectSource> sources = new ArrayList<>();
        sources.add(new ProjectSource("project:" + projectId, project.getTitle(),
                """
                프로젝트 개요 %s
                상태 %s
                참여 인원 %d / %d
                일정 %s ~ %s
                """.formatted(project.getShortDescription(), project.getProjectStatus(),
                        project.getCurrentSize(), project.getRecruitSize(), project.getStartDate(), project.getEndDate())));
        documents.forEach(doc -> sources.add(new ProjectSource("api:" + doc.docId(), doc.name(),
                "%s %s%n요청 파라미터 %s%n응답 예시 %s".formatted(doc.method(), doc.path(),
                        text(doc.parameter()), text(doc.responseExample())))));
        todos.forEach(todo -> sources.add(new ProjectSource("todo:" + todo.toDoListId(), todo.title(),
                "%s%n우선순위 %s%n마감일 %s%n상태 %s".formatted(text(todo.content()), todo.priority(),
                        todo.endDate(), Boolean.TRUE.equals(todo.isDone()) ? "완료" : "미완료"))));
        for (var document : knowledge.list(projectId)) {
            sources.addAll(chunking.split(document.id(), document.title(),
                    document.category() + " " + document.content()));
        }
        return sources;
    }

    private String text(String value) {
        return value == null ? "" : value;
    }
}
