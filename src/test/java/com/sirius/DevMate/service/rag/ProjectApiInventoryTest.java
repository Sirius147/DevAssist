package com.sirius.DevMate.service.rag;

import com.sirius.DevMate.controller.dto.response.DocDto;
import com.sirius.DevMate.controller.dto.response.PageList;
import com.sirius.DevMate.domain.common.project.ProjectStatus;
import com.sirius.DevMate.domain.common.project.RequestMethod;
import com.sirius.DevMate.domain.project.Project;
import com.sirius.DevMate.service.project.ProjectService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectApiInventoryTest {
    private static final long PROJECT_ID = 7L;
    private static final String INVENTORY_QUESTION = "전체 api 목록을 보여주세요";
    private static final List<DocDto> SPECS = List.of(
            new DocDto(10L, "시설 지도", "시설 목록 API", RequestMethod.GET, "/api/facilities", "[]", null),
            new DocDto(11L, "시설 지도", "시설 등록 API", RequestMethod.POST, "/api/facilities", "{}", null),
            new DocDto(12L, "시설 지도", "예약 조회 API", RequestMethod.GET, "/api/reservations", "[]", null),
            new DocDto(13L, "시설 지도", "운영시간 수정 API", RequestMethod.PUT, "/api/hours", "{}", null),
            new DocDto(14L, "시설 지도", "즐겨찾기 삭제 API", RequestMethod.DELETE, "/api/favorites/{id}", null, null));

    private final ProjectService projects = mock(ProjectService.class);
    private final KnowledgeDocumentService knowledge = mock(KnowledgeDocumentService.class);
    private final PgVectorProjectRetrieval vectors = mock(PgVectorProjectRetrieval.class);
    private final ChatModel chat = mock(ChatModel.class);
    private final EmbeddingModel embeddings = mock(EmbeddingModel.class);
    private final StaticListableBeanFactory beans = new StaticListableBeanFactory();

    @ParameterizedTest
    @ValueSource(strings = {
            INVENTORY_QUESTION,
            "전체 api 목록을 조회해주세요",
            "전체 API 명세 목록을 조회해 주세요.",
            "API 리스트 전부 조회 부탁드립니다",
            "등록된 모든 API를 확인해 주실 수 있나요?",
            "현재 프로젝트의 등록된 전체 API 명세 목록을 알려 주세요.",
            "프로젝트 API 목록",
            "이 프로젝트에 등록된 모든 API를 보여줘",
            "ＡＰＩ 리스트 전부 보여주세요!",
            "List all APIs",
            "List the APIs in this project",
            "Please show me the full API inventory for this project."
    })
    void classifiesProjectWideInventory(String question) {
        assertThat(ProjectQueryIntent.classify(question))
                .isIn(ProjectQueryIntent.API_INVENTORY_KOREAN, ProjectQueryIntent.API_INVENTORY_ENGLISH);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "시설 목록 API 경로를 보여주세요",
            "시설 목록 API를 조회해주세요",
            "전체 API 목록 중 POST만 조회해 주세요",
            "전체 API 목록 중 POST만 보여주세요",
            "전체 API 목록과 오늘 할 일을 알려주세요",
            "결제 API가 있나요?",
            "List all API parameters for /api/facilities",
            "Show GET endpoints only",
            "What is the deployment deadline?",
            "근거에 '전체 API 목록'이라는 문구가 있나요?"
    })
    void specificFilteredOrNonApiQuestionsStayOnExistingRoute(String question) {
        assertThat(ProjectQueryIntent.classify(question)).isEqualTo(ProjectQueryIntent.DOCUMENT_QUESTION);
    }

    @ParameterizedTest
    @ValueSource(strings = {INVENTORY_QUESTION, "전체 api 목록을 조회해주세요"})
    void fixedCorpusComparesTopThreeEvidenceToCompleteInventoryAndCitations(String question) {
        when(projects.getDoc(PROJECT_ID)).thenReturn(new PageList<>(SPECS, (long) SPECS.size()));
        when(projects.getTodoList(PROJECT_ID)).thenReturn(new PageList<>(List.of(), 0L));
        when(projects.getProjectById(PROJECT_ID)).thenReturn(Project.builder()
                .title("시설 지도").projectStatus(ProjectStatus.IN_PROGRESS).currentSize(2).recruitSize(3).build());
        when(knowledge.list(PROJECT_ID)).thenReturn(List.of());

        var legacyEvidence = new ProjectRetrieval().bm25(question, sourceService().collect(PROJECT_ID), 3);
        assertThat(legacyEvidence).hasSize(3).allMatch(source -> source.id().startsWith("api:"));

        beans.addBean("chat", chat);
        beans.addBean("embeddings", embeddings);
        var result = answerService().answer(PROJECT_ID, question);

        assertThat(result.mode()).isEqualTo(ProjectAnswerService.Mode.INVENTORY);
        assertThat(result.text()).contains("등록된 API 5개");
        assertThat(result.sources()).containsExactlyElementsOf(SPECS.stream()
                .map(spec -> new ProjectAnswerService.SourceReference("api:" + spec.docId(), spec.name())).toList());
        for (DocDto spec : SPECS) {
            assertThat(result.text()).contains("[api:%d] %s %s %s"
                    .formatted(spec.docId(), spec.name(), spec.method(), spec.path()));
        }
        verifyNoInteractions(chat, embeddings, vectors);
        System.out.printf("API_INVENTORY evidence=%d/%d full=%d/%d chatCalls=0 embeddingCalls=0%n",
                legacyEvidence.size(), SPECS.size(), result.sources().size(), SPECS.size());
    }

    @Test
    void missingProjectPermissionPropagatesBeforeProducingInventory() {
        when(projects.getDoc(PROJECT_ID)).thenThrow(new AccessDeniedException("Project member required"));
        beans.addBean("chat", chat);
        beans.addBean("embeddings", embeddings);

        assertThatThrownBy(() -> answerService().answer(PROJECT_ID, INVENTORY_QUESTION))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(chat, embeddings, vectors);
    }

    @Test
    void emptyProjectInventoryIsReportedWithoutInventingSources() {
        when(projects.getDoc(PROJECT_ID)).thenReturn(new PageList<>(List.of(), 0L));
        beans.addBean("chat", chat);

        var result = answerService().answer(PROJECT_ID, "List all APIs in this project");

        assertThat(result.mode()).isEqualTo(ProjectAnswerService.Mode.INVENTORY);
        assertThat(result.text()).isEqualTo("No API specifications are registered for this project.");
        assertThat(result.sources()).isEmpty();
        verifyNoInteractions(chat, vectors);
    }

    private ProjectSourceService sourceService() {
        return new ProjectSourceService(projects, new ProjectRetrieval(), knowledge, new ProjectChunking(1200, 120),
                vectors, beans.getBeanProvider(EmbeddingModel.class));
    }

    private ProjectAnswerService answerService() {
        return new ProjectAnswerService(sourceService(), beans.getBeanProvider(ChatModel.class));
    }
}
