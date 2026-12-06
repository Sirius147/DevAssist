package com.sirius.DevMate.service.rag;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Component
public class ProjectRetrieval {
    private static final Pattern WORD_SEPARATOR = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final double K1 = 1.2;
    private static final double B = 0.75;
    private static final int RRF_CONSTANT = 60;

    public List<ProjectSource> bm25(String query, Collection<ProjectSource> sources, int limit) {
        if (sources.isEmpty() || limit <= 0) {
            return List.of();
        }
        List<String> terms = tokens(query).stream().distinct().toList();
        var documents = sources.stream()
                .map(source -> new IndexedSource(source, tokens(source.title() + " " + source.content())))
                .toList();
        double averageLength = documents.stream().mapToInt(IndexedSource::length).average().orElse(0);
        if (terms.isEmpty() || averageLength == 0) {
            return List.of();
        }

        Map<String, Long> documentFrequency = new HashMap<>();
        for (String term : terms) {
            documentFrequency.put(term, documents.stream()
                    .filter(document -> document.frequencies().containsKey(term))
                    .count());
        }

        return documents.stream()
                .map(document -> new ScoredSource(document.source(),
                        score(document, terms, documentFrequency, documents.size(), averageLength)))
                .filter(result -> result.score() > 0)
                .sorted(Comparator.comparingDouble(ScoredSource::score).reversed()
                        .thenComparing(result -> result.source().id()))
                .limit(limit)
                .map(ScoredSource::source)
                .toList();
    }

    public List<ProjectSource> reciprocalRankFusion(List<List<ProjectSource>> rankings, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        Map<String, ProjectSource> unique = new LinkedHashMap<>();
        Map<String, Double> scores = new HashMap<>();
        for (List<ProjectSource> ranking : rankings) {
            var seen = new java.util.HashSet<String>();
            for (int index = 0; index < ranking.size(); index++) {
                ProjectSource source = ranking.get(index);
                if (seen.add(source.id())) {
                    unique.putIfAbsent(source.id(), source);
                    scores.merge(source.id(), 1.0 / (RRF_CONSTANT + index + 1), Double::sum);
                }
            }
        }
        return unique.values().stream()
                .sorted(Comparator.<ProjectSource>comparingDouble(source -> scores.get(source.id())).reversed()
                        .thenComparing(ProjectSource::id))
                .limit(limit)
                .toList();
    }

    private double score(IndexedSource document, List<String> terms, Map<String, Long> documentFrequency,
                         int count, double averageLength) {
        double normalization = K1 * (1 - B + B * document.length() / averageLength);
        double score = 0;
        for (String term : terms) {
            int frequency = document.frequencies().getOrDefault(term, 0);
            long matchingDocuments = documentFrequency.get(term);
            double idf = Math.log1p((count - matchingDocuments + 0.5) / (matchingDocuments + 0.5));
            score += idf * frequency * (K1 + 1) / (frequency + normalization);
        }
        return score;
    }

    private List<String> tokens(String text) {
        return Arrays.stream(WORD_SEPARATOR.split(text.toLowerCase(Locale.ROOT)))
                .filter(token -> !token.isBlank())
                .toList();
    }

    private record IndexedSource(ProjectSource source, int length, Map<String, Integer> frequencies) {
        IndexedSource(ProjectSource source, List<String> tokens) {
            this(source, tokens.size(), count(tokens));
        }

        private static Map<String, Integer> count(List<String> tokens) {
            Map<String, Integer> frequencies = new HashMap<>();
            tokens.forEach(token -> frequencies.merge(token, 1, Integer::sum));
            return frequencies;
        }
    }

    private record ScoredSource(ProjectSource source, double score) {}
}
