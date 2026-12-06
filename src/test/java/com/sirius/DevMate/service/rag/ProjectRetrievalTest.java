package com.sirius.DevMate.service.rag;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectRetrievalTest {
    private final ProjectRetrieval retrieval = new ProjectRetrieval();

    private final ProjectSource overview = new ProjectSource("overview", "공공시설 지도", "현재 프로젝트 상태 진행");
    private final ProjectSource spec = new ProjectSource("api:1", "시설 목록 조회", "GET /api/facilities");
    private final ProjectSource task = new ProjectSource("todo:1", "운영 시간 확인", "마감 오늘 응답 형식 검증");
    private final List<ProjectSource> sources = List.of(overview, spec, task);

    @Test
    void bm25FindsApiPathsAndKoreanTermsAndReturnsNoUnrelatedSources() {
        assertThat(retrieval.bm25("GET /api/facilities", sources, 2)).containsExactly(spec);
        assertThat(retrieval.bm25("오늘 운영 시간", sources, 2)).containsExactly(task);
        assertThat(retrieval.bm25("결제 보안", sources, 2)).isEmpty();
    }

    @Test
    void fusionPromotesSourcesPresentInBothRankingsWithoutCountingDuplicates() {
        assertThat(retrieval.reciprocalRankFusion(
                List.of(List.of(spec, task, spec), List.of(overview, task)), 3))
                .containsExactly(task, spec, overview);
    }
}
