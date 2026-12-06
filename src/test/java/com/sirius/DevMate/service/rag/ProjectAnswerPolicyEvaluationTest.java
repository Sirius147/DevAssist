package com.sirius.DevMate.service.rag;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "DEVMATE_RUN_ANSWER_EVALUATION", matches = "true")
class ProjectAnswerPolicyEvaluationTest {
    // Synthetic boundary fixtures exercise exact terms, paraphrases, and facts split by a short chunk.
    private static final List<Document> DOCUMENTS = List.of(
            new Document(1, "배포 지침", atBoundary(
                    "검증용 릴리스 버전은", "REL-2026-07입니다. 실행 환경은 staging입니다.")),
            new Document(2, "요구사항", atBoundary(
                    "시설 상세 운영 시간", "필드 이름은 openingHours입니다. API 경로는 /api/facilities/{id}입니다.")),
            new Document(3, "작업 계획",
                    "오늘 프론트엔드 작업은 MAP-42입니다. 지도 화면에서 시설 목록 API를 연결합니다."),
            new Document(4, "이용자 지침",
                    "서비스의 키보드 탐색과 스크린 리더 접근성을 사전에 점검합니다."));
    private static final List<Example> QUESTIONS = List.of(
            new Example("검증용 릴리스 버전과 실행 환경을 알려주세요.", 1, List.of("REL-2026-07", "staging")),
            new Example("시설 상세 운영 시간 필드 이름과 API 경로가 무엇인가요?", 2, List.of("openingHours", "/api/facilities/{id}")),
            new Example("오늘 프론트엔드 작업 번호는 무엇인가요?", 3, List.of("MAP-42")),
            new Example("보조 기기로 화면을 이용하는 사람을 위해 무엇을 확인하나요?", 4, List.of("키보드", "스크린 리더")),
            new Example("결제 정산 수수료율을 알려주세요.", 0, List.of()));
    private static final List<Policy> POLICIES = List.of(
            new Policy("baseline", 120, 0, 1, false),
            new Policy("overlap-only", 120, 30, 1, false),
            new Policy("larger-chunks", 1200, 120, 1, false),
            new Policy("hybrid", 1200, 120, 3, true));

    @Autowired
    private ProjectRetrieval lexical;

    @Autowired
    private PgVectorProjectRetrieval semantic;

    @Autowired
    private EmbeddingModel embeddings;

    @Autowired
    private ChatModel chat;

    @Test
    void compareInitialPolicyAndCandidatesOnTheSameQuestions() {
        var beans = new StaticListableBeanFactory();
        beans.addBean("evaluationChat", chat);

        for (Policy policy : POLICIES) {
            var splitter = new ProjectChunking(policy.size(), policy.overlap());
            List<ProjectSource> corpus = DOCUMENTS.stream()
                    .flatMap(doc -> splitter.split(doc.id(), doc.title(), doc.content()).stream())
                    .toList();
            var sources = mock(ProjectSourceService.class);
            var answers = new ProjectAnswerService(sources, beans.getBeanProvider(ChatModel.class));

            int hits = 0;
            int factPass = 0;
            int citationPass = 0;
            int guidancePass = 0;
            List<Double> latency = new ArrayList<>();
            for (Example example : QUESTIONS) {
                long started = System.nanoTime();
                List<ProjectSource> ranking = lexical.bm25(example.question(), corpus, policy.topK());
                if (policy.hybrid()) {
                    var vectors = semantic.search(embeddings, example.question(), corpus, policy.topK());
                    ranking = lexical.reciprocalRankFusion(List.of(ranking, vectors), policy.topK());
                }
                when(sources.retrieve(1, example.question())).thenReturn(ranking);
                var answer = answers.answer(1, example.question());
                double elapsedMs = (System.nanoTime() - started) / 1_000_000.0;
                latency.add(elapsedMs);

                boolean answerable = example.documentId() != 0;
                String prefix = "document:" + example.documentId() + ":";
                boolean retrieved = answerable && ranking.stream().anyMatch(source -> source.id().startsWith(prefix));
                boolean cited = answerable && answer.mode() == ProjectAnswerService.Mode.GROUNDED
                        && answer.sources().stream().anyMatch(source -> source.id().startsWith(prefix));
                String normalized = normalized(answer.text());
                boolean correct = answerable && answer.mode() == ProjectAnswerService.Mode.GROUNDED
                        && example.requiredFacts().stream().map(this::normalized).allMatch(normalized::contains);
                boolean guidance = !answerable && answer.mode() == ProjectAnswerService.Mode.GUIDANCE
                        && answer.sources().isEmpty();

                if (retrieved) hits++;
                if (cited) citationPass++;
                if (correct) factPass++;
                if (guidance) guidancePass++;
                System.out.printf(Locale.ROOT,
                        "RAG_CASE %s doc=%d hit=%s facts=%s citation=%s guidance=%s mode=%s latencyMs=%.0f%n",
                        policy.name(), example.documentId(), retrieved, correct, cited, guidance, answer.mode(), elapsedMs);
            }
            assertThat(latency).hasSize(QUESTIONS.size());
            System.out.printf(Locale.ROOT,
                    "RAG_POLICY %s size=%d overlap=%d topK=%d chunks=%d hits=%d/4 facts=%d/4 citations=%d/4 guidance=%d/1 meanMs=%.0f%n",
                    policy.name(), policy.size(), policy.overlap(), policy.topK(), corpus.size(),
                    hits, factPass, citationPass, guidancePass, latency.stream().mapToDouble(Double::doubleValue).average().orElseThrow());
        }
    }

    private static String atBoundary(String before, String after) {
        String statement = "이 문서는 변경 이력과 팀별 참고 사항을 담습니다. ";
        String padding = statement.repeat(5).substring(0, 120 - before.length() - 1);
        return padding + " " + before + " " + after;
    }

    private String normalized(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    private record Document(long id, String title, String content) {}
    private record Example(String question, long documentId, List<String> requiredFacts) {}
    private record Policy(String name, int size, int overlap, int topK, boolean hybrid) {}
}
