package com.sirius.DevMate.service.rag;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectAnswerServiceTest {
    private final ProjectSourceService sources = mock(ProjectSourceService.class);
    private final ChatModel model = mock(ChatModel.class);
    private final StaticListableBeanFactory beans = new StaticListableBeanFactory();
    private final ProjectSource api = new ProjectSource("api:10", "시설 목록", "GET /api/facilities");

    @Test
    void missingEvidenceReturnsIntentSpecificGuidanceWithoutCallingModel() {
        beans.addBean("model", model);
        when(sources.retrieve(1, "결제 API")).thenReturn(List.of());

        var result = service().answer(1, "결제 API");

        assertThat(result.mode()).isEqualTo(ProjectAnswerService.Mode.GUIDANCE);
        assertThat(result.text()).contains("HTTP 메서드와 경로");
        assertThat(result.sources()).isEmpty();
        verifyNoInteractions(model);
    }

    @Test
    void onlyKnownCitationIdsAreAccepted() {
        beans.addBean("model", model);
        when(sources.retrieve(1, "시설 목록")).thenReturn(List.of(api));
        when(model.call(any(Prompt.class)))
                .thenReturn(response("GET /api/facilities를 사용합니다. [api:10]"),
                        response("가상의 출처입니다. [api:999]"),
                        response("INSUFFICIENT"));

        var service = service();
        assertThat(service.answer(1, "시설 목록").sources())
                .containsExactly(new ProjectAnswerService.SourceReference("api:10", "시설 목록"));
        assertThat(service.answer(1, "시설 목록").mode()).isEqualTo(ProjectAnswerService.Mode.EXCERPTS);
        assertThat(service.answer(1, "시설 목록").mode()).isEqualTo(ProjectAnswerService.Mode.GUIDANCE);
    }

    @Test
    void usableEvidenceIsReturnedWhenGenerationIsDisabled() {
        when(sources.retrieve(1, "시설 목록")).thenReturn(List.of(api));
        assertThat(service().answer(1, "시설 목록").text()).contains("[api:10]", "GET /api/facilities");
    }

    @Test
    void followsConversationWithoutUsingItAsSearchEvidence() {
        beans.addBean("model", model);
        String question = "그 API의 경로는?";
        when(sources.retrieve(1, question)).thenReturn(List.of(api));
        when(model.call(any(Prompt.class))).thenReturn(response("GET /api/facilities [api:10]"));
        var prompt = org.mockito.ArgumentCaptor.forClass(Prompt.class);

        var result = service().answer(1, question,
                new ProjectAnswerService.PreviousTurn("시설 목록이 있나요?", "시설 목록 API가 있습니다. [api:999]"));

        verify(sources).retrieve(1, question);
        verify(model).call(prompt.capture());
        assertThat(prompt.getValue().getUserMessage().getText()).contains(
                "PRIOR CONVERSATION", "시설 목록이 있나요?", "QUESTION\n" + question, "SOURCES\n[api:10]");
        assertThat(result.sources()).containsExactly(new ProjectAnswerService.SourceReference("api:10", "시설 목록"));
    }

    private ProjectAnswerService service() {
        return new ProjectAnswerService(sources, beans.getBeanProvider(ChatModel.class));
    }

    private ChatResponse response(String content) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(content))));
    }
}
