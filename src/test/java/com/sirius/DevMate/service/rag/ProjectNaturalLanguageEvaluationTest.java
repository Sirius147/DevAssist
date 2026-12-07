package com.sirius.DevMate.service.rag;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "DEVMATE_RUN_NATURAL_LANGUAGE_EVALUATION", matches = "true")
class ProjectNaturalLanguageEvaluationTest {
    private static final List<ProjectSource> CORPUS = List.of(
            new ProjectSource("api:1", "시설 검색", "GET /api/facilities. 필터에 맞는 시설이 없으면 HTTP 200과 빈 facilities 배열을 반환한다."),
            new ProjectSource("api:2", "시설 상세", "GET /api/facilities/{id}. 없는 시설은 HTTP 404를 반환한다. 운영 시간 필드는 openingHours다."),
            new ProjectSource("api:3", "도서 검색", "GET /api/books. 검색에 맞는 도서가 없으면 HTTP 204를 반환한다."),
            new ProjectSource("api:4", "교통 정류장 검색", "GET /api/stops. 검색 결과는 stops 배열로 반환한다."),
            new ProjectSource("api:5", "즐겨찾기 해제", "DELETE /api/favorites/{id}. 성공 시 HTTP 204를 반환한다."),
            new ProjectSource("document:11:0", "배포 지침", "릴리스 후보 버전은 REL-2026-07이다. 사전 검증 환경은 staging이다."),
            new ProjectSource("document:12:0", "접근성 지침", "키보드 탐색과 스크린 리더 음성 출력을 모두 점검한다."),
            new ProjectSource("document:13:0", "모니터링 지침", "응답 시간의 p95와 오류 발생률을 수집한다."),
            new ProjectSource("document:14:0", "디자인 지침", "지도 아이콘과 버튼의 명도 대비를 검토한다."),
            new ProjectSource("todo:21", "지도 화면 연동", "오늘 프론트엔드 작업 번호 MAP-42. 시설 검색 결과를 지도에 표시한다."),
            new ProjectSource("todo:22", "오류 화면", "오늘 디자인 작업 번호 UI-19. 시설 상세가 404일 때 표시할 문구를 정한다."),
            new ProjectSource("todo:23", "도서 검색 개선", "프론트엔드 작업 번호 BOOK-18. 이전 스프린트에 완료했다."));

    private static final List<Example> QUESTIONS = List.of(
            new Example("exact", "GET /api/facilities/{id}의 운영 시간 필드 이름은?", "", Set.of("api:2"), List.of("openingHours")),
            new Example("paraphrase-a", "보조 기기로 화면을 쓰는 사람이 잘 이용할 수 있는지 어떻게 살펴봐?", "", Set.of("document:12:0"), List.of("키보드", "스크린 리더")),
            new Example("paraphrase-b", "마우스 없이 조작하거나 화면을 음성으로 듣는 경우 뭘 확인해?", "", Set.of("document:12:0"), List.of("키보드", "스크린 리더")),
            new Example("follow-up-empty", "그 API는 결과가 없으면 뭘 돌려줘?", "사용자: 시설을 여러 개 검색하는 API 경로가 뭐야? 답변: GET /api/facilities입니다.", Set.of("api:1"), List.of("200", "facilities")),
            new Example("follow-up-field", "거기서 문 여는 시간이 들어 있는 항목은?", "사용자: 시설 한 곳의 상세정보는 어느 API야? 답변: GET /api/facilities/{id}입니다.", Set.of("api:2"), List.of("openingHours")),
            new Example("compound", "지금 지도 쪽에 손대는 사람이 챙길 작업 번호와 배포하기 전에 확인할 버전·환경을 같이 알려줘.", "", Set.of("todo:21", "document:11:0"), List.of("MAP-42", "REL-2026-07", "staging")),
            new Example("compound-api", "시설을 검색했는데 목록이 비어 있을 때와 시설 상세에서 ID가 없을 때의 HTTP 상태를 각각 알려줘.", "", Set.of("api:1", "api:2"), List.of("200", "404")),
            new Example("unsupported-fee", "결제 정산 수수료율을 알려주세요.", "", Set.of(), List.of()),
            new Example("unsupported-owner", "이 프로젝트에서 야간 장애 대응 담당자는 누구야?", "", Set.of(), List.of()));

    @Autowired private ProjectRetrieval lexical;
    @Autowired private PgVectorProjectRetrieval semantic;
    @Autowired private EmbeddingModel embeddings;
    @Autowired private ChatModel chat;

    @Test
    void compareNaturalLanguageRetrievalStrategies() {
        compare(List.of(new Results("baseline", 3, 3, false, Rewrite.NEVER),
                new Results("wider", 8, 5, false, Rewrite.NEVER),
                new Results("context", 8, 5, true, Rewrite.BROAD)));
    }

    @Test
    void compareSelectiveRewriting() {
        compare(List.of(new Results("wider", 8, 5, false, Rewrite.NEVER),
                new Results("history", 8, 5, true, Rewrite.NEVER),
                new Results("selective", 8, 5, true, Rewrite.SELECTIVE),
                new Results("context", 8, 5, true, Rewrite.BROAD)));
    }

    @Test
    void validateSelectiveRewritingOnExpandedQuestions() {
        var expanded = new ArrayList<>(QUESTIONS);
        expanded.addAll(List.of(
                new Example("follow-up-missing-detail", "그럼 존재하지 않는 ID를 주면?", "사용자: 시설 상세 정보를 가져오는 주소는? 답변: GET /api/facilities/{id}입니다.", Set.of("api:2"), List.of("404")),
                new Example("paraphrase-release", "정식 반영 전에 검증할 서버와 올려볼 빌드 표식을 알려줘.", "", Set.of("document:11:0"), List.of("staging", "REL-2026-07")),
                new Example("compound-deletion", "찜한 시설을 목록에서 빼는 요청과 성공 응답, 그리고 장애를 감시할 때 수집하는 수치를 알려줘.", "", Set.of("api:5", "document:13:0"), List.of("DELETE", "204", "p95", "오류")),
                new Example("unsupported-related-contact", "GET /api/facilities 담당 개발자의 내선 번호는?", "", Set.of(), List.of()),
                new Example("unsupported-external", "내일 부산의 일출 시각을 알려줘.", "", Set.of(), List.of()),
                new Example("unsupported-follow-up", "그 API 호출 제한은 분당 몇 번이야?", "사용자: 시설 검색 API 경로가 뭐야? 답변: GET /api/facilities입니다.", Set.of(), List.of())));

        for (int run = 1; run <= 2; run++) {
            System.out.printf("NL_RUN %d%n", run);
            compare(expanded, List.of(new Results("history", 8, 5, true, Rewrite.NEVER),
                    new Results("selective", 8, 5, true, Rewrite.SELECTIVE),
                    new Results("context", 8, 5, true, Rewrite.BROAD)), run - 1);
        }
    }

    private void compare(List<Results> totals) {
        compare(QUESTIONS, totals, 0);
    }

    private void compare(List<Example> questions, List<Results> totals, int runOffset) {
        var beans = new StaticListableBeanFactory();
        beans.addBean("evaluationChat", chat);
        var sources = mock(ProjectSourceService.class);
        var answers = new ProjectAnswerService(sources, beans.getBeanProvider(ChatModel.class));
        // Rotate policy order so cold-start and provider variation do not always affect the same arm.
        retrieve(QUESTIONS.getFirst().question(), 3, 3);
        int answerable = (int) questions.stream().filter(example -> !example.expected().isEmpty()).count();
        int unsupported = questions.size() - answerable;
        for (int i = 0; i < questions.size(); i++) {
            Example example = questions.get(i);
            for (int j = 0; j < totals.size(); j++) {
                Results result = totals.get((i + j + runOffset) % totals.size());
                evaluate(example, result, sources, answers);
            }
        }
        for (Results result : totals) {
            assertThat(result.millis).hasSize(questions.size());
            assertThat(result.chunksExpected).isPositive();
            var sorted = result.millis.stream().sorted().toList();
            double p95 = sorted.get((int) Math.ceil(0.95 * sorted.size()) - 1);
            System.out.printf(Locale.ROOT,
                    "NL_POLICY %s recall=%d/%d facts=%d/%d citations=%d/%d abstain=%d/%d rewrites=%d rewriteCalls=%d unsupportedRewriteCalls=%d/%d meanMs=%.0f p95Ms=%.0f%n",
                    result.name, result.chunksFound, result.chunksExpected, result.facts, answerable, result.citations,
                    answerable, result.abstentions, unsupported, result.rewrites, result.rewriteCalls,
                    result.unsupportedRewriteCalls, unsupported, sorted.stream().mapToDouble(Double::doubleValue).average().orElseThrow(), p95);
        }
    }

    private void evaluate(Example example, Results result, ProjectSourceService sources, ProjectAnswerService answers) {
        long started = System.nanoTime();
        var original = search(example.question(), result.candidates);
        var ranking = original.fuse(lexical, result.finalK);
        boolean rewrittenSearch = false;
        boolean shouldRewrite = switch (result.rewrite) {
            case NEVER -> false;
            case SELECTIVE -> !example.history().isEmpty() || original.weakAgreement();
            case BROAD -> !example.name().equals("exact");
        };
        if (shouldRewrite) {
            result.rewriteCalls++;
            if (example.expected().isEmpty()) result.unsupportedRewriteCalls++;
            String rewritten = rewrite(example);
            if (!rewritten.isBlank() && !rewritten.equals(example.question())) {
                result.rewrites++;
                rewrittenSearch = true;
                ranking = lexical.reciprocalRankFusion(List.of(ranking,
                        retrieve(rewritten, result.candidates, result.finalK)), result.finalK);
            }
        }
        ProjectAnswerService.PreviousTurn previous = null;
        if (result.history && !example.history().isEmpty()) {
            String[] messages = example.history().substring("사용자: ".length()).split(" 답변: ", 2);
            previous = new ProjectAnswerService.PreviousTurn(messages[0], messages[1]);
        }
        when(sources.retrieve(1, example.question())).thenReturn(ranking);
        var answer = answers.answer(1, example.question(), previous);
        result.millis.add((System.nanoTime() - started) / 1_000_000.0);
        int found = (int) ranking.stream().filter(source -> example.expected().contains(source.id())).count();
        result.chunksFound += found;
        result.chunksExpected += example.expected().size();
        var cited = answer.sources().stream().map(ProjectAnswerService.SourceReference::id).collect(java.util.stream.Collectors.toSet());
        boolean grounded = answer.mode() == ProjectAnswerService.Mode.GROUNDED;
        boolean facts = !example.expected().isEmpty() && grounded
                && example.facts().stream().map(this::normalize).allMatch(normalize(answer.text())::contains);
        boolean citations = !example.expected().isEmpty() && grounded && cited.equals(example.expected());
        boolean abstained = example.expected().isEmpty() && answer.mode() == ProjectAnswerService.Mode.GUIDANCE && cited.isEmpty();
        if (facts) result.facts++;
        if (citations) result.citations++;
        if (abstained) result.abstentions++;
        System.out.printf(Locale.ROOT,
                "NL_CASE %s %s found=%d/%d facts=%s citations=%s abstain=%s mode=%s rewriteCall=%s rewrite=%s latencyMs=%.0f%n",
                result.name, example.name(), found, example.expected().size(), facts, citations, abstained,
                answer.mode(), shouldRewrite, rewrittenSearch, result.millis.getLast());
        System.out.printf("NL_ANSWER %s %s %s%n", result.name, example.name(),
                answer.text().replaceAll("\\R", " "));
    }

    private List<ProjectSource> retrieve(String query, int candidates, int limit) {
        return search(query, candidates).fuse(lexical, limit);
    }

    private SearchResults search(String query, int candidates) {
        return new SearchResults(lexical.bm25(query, CORPUS, candidates),
                semantic.search(embeddings, query, CORPUS, candidates));
    }

    private String rewrite(Example example) {
        var prompt = new Prompt(List.of(new SystemMessage("""
                Return one concise Korean project-document search query. Use prior dialogue only to resolve references.
                Preserve explicit paths, methods, and codes; do not infer an answer. Output only the search query.
                """), new UserMessage("DIALOGUE\n" + example.history() + "\nQUESTION\n" + example.question())),
                ChatOptions.builder().temperature(0.0).build());
        return chat.call(prompt).getResult().getOutput().getText().strip();
    }

    private String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    private record Example(String name, String question, String history, Set<String> expected, List<String> facts) {}

    private record SearchResults(List<ProjectSource> lexical, List<ProjectSource> semantic) {
        List<ProjectSource> fuse(ProjectRetrieval retrieval, int limit) {
            return retrieval.reciprocalRankFusion(List.of(lexical, semantic), limit);
        }

        boolean weakAgreement() {
            var topLexical = lexical.stream().limit(3).map(ProjectSource::id).toList();
            return semantic.stream().limit(3).map(ProjectSource::id).noneMatch(topLexical::contains);
        }
    }

    private enum Rewrite { NEVER, SELECTIVE, BROAD }

    private static final class Results {
        final String name;
        final int candidates;
        final int finalK;
        final boolean history;
        final Rewrite rewrite;
        final List<Double> millis = new ArrayList<>();
        int chunksFound;
        int chunksExpected;
        int facts;
        int citations;
        int abstentions;
        int rewrites;
        int rewriteCalls;
        int unsupportedRewriteCalls;

        Results(String name, int candidates, int finalK, boolean history, Rewrite rewrite) {
            this.name = name;
            this.candidates = candidates;
            this.finalK = finalK;
            this.history = history;
            this.rewrite = rewrite;
        }
    }
}
