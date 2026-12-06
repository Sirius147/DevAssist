package com.sirius.DevMate.service.rag;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "DEVMATE_RUN_RAG_EVALUATION", matches = "true")
class ProjectRetrievalEvaluationTest {
    private static final List<ProjectSource> SOURCES = List.of(
            new ProjectSource("overview", "공공시설 지도", "시설 검색 개발 중. 백엔드와 프론트엔드 개발자 두 명이 참여."),
            new ProjectSource("facility-list", "시설 목록 조회", "GET /api/facilities. page 및 district로 필터링."),
            new ProjectSource("facility-detail", "시설 상세 조회", "GET /api/facilities/{id}. openingHours로 운영 시간을 반환."),
            new ProjectSource("frontend-todo", "지도 화면 연동", "오늘의 프론트엔드 작업. 시설 목록 API를 지도에 연결."),
            new ProjectSource("backend-todo", "운영 시간 형식 검증", "완료된 백엔드 작업. 운영 시간이 없는 시설의 응답 확인."));
    private static final List<Example> EXAMPLES = List.of(
            new Example("GET /api/facilities 목록", "facility-list"),
            new Example("개별 시설이 문을 여는 시각을 어디서 알 수 있나요?", "facility-detail"),
            new Example("오늘 프론트엔드 작업", "frontend-todo"),
            new Example("팀원은 몇 명인가요?", "overview"),
            new Example("이미 끝낸 백엔드 할 일", "backend-todo"));

    @Autowired
    private ProjectRetrieval lexical;

    @Autowired
    private PgVectorProjectRetrieval semantic;

    @Autowired
    private EmbeddingModel embeddings;

    @Test
    void compareBm25PgvectorAndRrfOnTheSameQueries() {
        int[][] ranks = new int[3][EXAMPLES.size()];
        for (int i = 0; i < EXAMPLES.size(); i++) {
            Example example = EXAMPLES.get(i);
            var bm25 = lexical.bm25(example.question(), SOURCES, 3);
            var vector = semantic.search(embeddings, example.question(), SOURCES, 3);
            var hybrid = lexical.reciprocalRankFusion(List.of(bm25, vector), 3);
            assertThat(vector).hasSize(3);
            ranks[0][i] = rank(bm25, example.expected());
            ranks[1][i] = rank(vector, example.expected());
            ranks[2][i] = rank(hybrid, example.expected());
        }
        for (int i = 0; i < ranks.length; i++) {
            String method = List.of("BM25", "pgvector", "RRF").get(i);
            double hits = java.util.Arrays.stream(ranks[i]).filter(rank -> rank > 0).count();
            double reciprocalRank = java.util.Arrays.stream(ranks[i])
                    .mapToDouble(rank -> rank == 0 ? 0 : 1.0 / rank).average().orElseThrow();
            System.out.printf(java.util.Locale.ROOT, "%s hit@3=%.2f mrr@3=%.2f ranks=%s%n",
                    method, hits / EXAMPLES.size(), reciprocalRank, java.util.Arrays.toString(ranks[i]));
        }
    }

    private int rank(List<ProjectSource> ranking, String expected) {
        for (int index = 0; index < ranking.size(); index++) {
            if (ranking.get(index).id().equals(expected)) {
                return index + 1;
            }
        }
        return 0;
    }

    private record Example(String question, String expected) {}
}
