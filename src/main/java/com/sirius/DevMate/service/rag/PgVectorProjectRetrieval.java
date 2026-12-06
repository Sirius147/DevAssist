package com.sirius.DevMate.service.rag;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Component
public class PgVectorProjectRetrieval {
    private static final int BATCH_SIZE = 32;
    private static final int MAX_SOURCE_CHARACTERS = 4000;

    private final JdbcTemplate jdbc;
    private final ProjectEmbeddingCache cache;

    public PgVectorProjectRetrieval(JdbcTemplate jdbc, ProjectEmbeddingCache cache) {
        this.jdbc = jdbc;
        this.cache = cache;
    }

    public List<ProjectSource> search(EmbeddingModel model, String query, List<ProjectSource> sources, int limit) {
        return search(null, model, query, sources, limit);
    }

    public List<ProjectSource> search(Long projectId, EmbeddingModel model, String query,
                                      List<ProjectSource> sources, int limit) {
        if (sources.isEmpty() || limit <= 0) {
            return List.of();
        }
        float[] queryVector = model.embed(query);
        List<Match> candidates = new ArrayList<>();
        for (int start = 0; start < sources.size(); start += BATCH_SIZE) {
            List<ProjectSource> batch = sources.subList(start, Math.min(start + BATCH_SIZE, sources.size()));
            List<String> inputs = batch.stream().map(this::embeddingText).toList();
            List<String> embeddings = projectId == null
                    ? model.embed(inputs).stream().map(Arrays::toString).toList()
                    : cache.resolve(projectId, model, batch, inputs);
            candidates.addAll(rankBatch(queryVector, batch, embeddings, limit));
        }
        return candidates.stream()
                .sorted(java.util.Comparator.comparingDouble(Match::distance)
                        .thenComparing(match -> match.source().id()))
                .limit(limit).map(Match::source).toList();
    }

    private List<Match> rankBatch(float[] queryVector, List<ProjectSource> batch,
                                  List<String> embeddings, int limit) {
        if (embeddings.size() != batch.size()) {
            throw new IllegalStateException("Unexpected number of vectors");
        }
        String rows = String.join(", ", java.util.Collections.nCopies(batch.size(), "(CAST(? AS integer), CAST(? AS vector))"));
        // Only the count of placeholder tuples changes. Source vectors are bound parameters.
        String sql = """
                SELECT source_index, embedding <=> CAST(? AS vector) AS distance
                FROM (VALUES %s) AS candidates(source_index, embedding)
                ORDER BY distance, source_index LIMIT ?
                """.formatted(rows);
        List<Object> parameters = new ArrayList<>();
        parameters.add(Arrays.toString(queryVector));
        for (int index = 0; index < embeddings.size(); index++) {
            parameters.add(index);
            parameters.add(embeddings.get(index));
        }
        parameters.add(limit);
        return jdbc.query(sql, (result, row) -> new Match(
                batch.get(result.getInt("source_index")), result.getDouble("distance")), parameters.toArray());
    }

    private String embeddingText(ProjectSource source) {
        String text = source.title() + "\n" + source.content();
        return text.substring(0, Math.min(text.length(), MAX_SOURCE_CHARACTERS));
    }

    private record Match(ProjectSource source, double distance) {}
}
