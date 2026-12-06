package com.sirius.DevMate.service.rag;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

@Component
public class ProjectEmbeddingCache {
    static final String MODEL = "text-embedding-3-small";

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public ProjectEmbeddingCache(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = new NamedParameterJdbcTemplate(jdbc);
    }

    List<String> resolve(long projectId, EmbeddingModel model, List<ProjectSource> sources, List<String> inputs) {
        List<String> ids = sources.stream().map(ProjectSource::id).toList();
        List<String> hashes = inputs.stream().map(this::hash).toList();
        Map<String, Cached> existing = new HashMap<>();
        namedJdbc.query("""
                SELECT source_id, content_hash, embedding FROM rag_source_embedding
                WHERE project_id = :project AND embedding_model = :model AND source_id IN (:ids)
                """, Map.of("project", projectId, "model", MODEL, "ids", ids),
                row -> { existing.put(row.getString(1), new Cached(row.getString(2), row.getString(3))); });

        List<Integer> missing = new ArrayList<>();
        List<String> vectors = new ArrayList<>(java.util.Collections.nCopies(inputs.size(), null));
        for (int index = 0; index < ids.size(); index++) {
            Cached cached = existing.get(ids.get(index));
            if (cached != null && cached.hash().equals(hashes.get(index))) {
                vectors.set(index, cached.vector());
            } else {
                missing.add(index);
            }
        }
        if (missing.isEmpty()) {
            return vectors;
        }

        List<float[]> result = model.embed(missing.stream().map(inputs::get).toList());
        if (result.size() != missing.size()) {
            throw new IllegalStateException("Unexpected number of source embeddings");
        }
        List<Object[]> writes = new ArrayList<>();
        for (int outputIndex = 0; outputIndex < result.size(); outputIndex++) {
            int inputIndex = missing.get(outputIndex);
            String vector = Arrays.toString(result.get(outputIndex));
            vectors.set(inputIndex, vector);
            writes.add(new Object[]{projectId, ids.get(inputIndex), MODEL, hashes.get(inputIndex), vector});
        }
        jdbc.batchUpdate("""
                INSERT INTO rag_source_embedding (project_id, source_id, embedding_model, content_hash, embedding)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (project_id, source_id, embedding_model)
                DO UPDATE SET content_hash = EXCLUDED.content_hash, embedding = EXCLUDED.embedding
                """, writes);
        return vectors;
    }

    private String hash(String input) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private record Cached(String hash, String vector) {}
}
