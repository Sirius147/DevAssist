package com.sirius.DevMate.service.rag;

import java.util.ArrayList;
import java.util.List;

public record ProjectChunking(int size, int overlap) {
    public ProjectChunking {
        if (size < 16 || overlap < 0 || overlap > size - 4) {
            throw new IllegalArgumentException("Chunk length must be at least 16, with overlap at most length minus 4");
        }
    }

    public List<ProjectSource> split(long documentId, String title, String body) {
        List<ProjectSource> chunks = new ArrayList<>();
        int offset = 0;
        int part = 1;
        while (offset < body.length()) {
            int end = Math.min(offset + size, body.length());
            if (end < body.length() && Character.isHighSurrogate(body.charAt(end - 1))) {
                end--;
            }
            chunks.add(new ProjectSource("document:" + documentId + ":" + part,
                    title + " (" + part + ")", body.substring(offset, end)));
            if (end == body.length()) {
                break;
            }
            offset = end - overlap;
            if (Character.isLowSurrogate(body.charAt(offset))) {
                offset--;
            }
            part++;
        }
        return chunks;
    }
}
