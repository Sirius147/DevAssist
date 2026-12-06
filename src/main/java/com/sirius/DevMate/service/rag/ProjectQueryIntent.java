package com.sirius.DevMate.service.rag;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

enum ProjectQueryIntent {
    API_INVENTORY_KOREAN,
    API_INVENTORY_ENGLISH,
    DOCUMENT_QUESTION;

    private static final String KOREAN_SCOPE =
            "(?:(?:(?:이|해당|현재|내|우리)\\s*)?프로젝트(?:의|에서|에)?\\s*)?(?:등록(?:된|한|되어 있는)\\s*)?";
    private static final String KOREAN_API = "(?:api(?:\\s*(?:명세|스펙|엔드포인트))?|엔드포인트)";
    private static final String KOREAN_LIST = "(?:목록|리스트)(?:을|를|은|는)?";
    private static final String KOREAN_ALL = "(?:전체|모든|전부|모두)";
    private static final String KOREAN_REQUEST =
            "(?:보여\\s*주(?:세요|실래요|실 수 있나요)|보여\\s*줘|알려\\s*주(?:세요|실래요)|알려\\s*줘"
                    + "|정리해\\s*주(?:세요|실래요)|정리해\\s*줘|나열해\\s*주(?:세요|실래요)|나열해\\s*줘"
                    + "|(?:조회|확인)해\\s*(?:주(?:세요|실래요|실 수 있나요)|줘)"
                    + "|조회\\s*부탁(?:드려요|드립니다)"
                    + "|있나요|뭐가 있나요|뭐야|무엇인가요)";
    private static final Pattern KOREAN_INVENTORY = Pattern.compile(
            KOREAN_SCOPE + "(?:(?:" + KOREAN_ALL + "\\s*)?" + KOREAN_API
                    + "\\s*" + KOREAN_LIST + "(?:\\s*" + KOREAN_ALL + ")?"
                    + "|" + KOREAN_ALL + "\\s*" + KOREAN_API + "(?:을|를|은|는)?"
                    + "|" + KOREAN_API + "(?:을|를|은|는)?\\s*" + KOREAN_ALL + ")"
                    + "(?:\\s*" + KOREAN_REQUEST + ")?");

    private static final String ENGLISH_SCOPE = "(?:\\s+(?:in|for|of)\\s+(?:this|the|my|our|current)\\s+project)?";
    private static final String ENGLISH_API = "(?:apis?|(?:api\\s+)?endpoints?|api\\s+(?:specs?|specifications?))";
    private static final Pattern ENGLISH_INVENTORY = Pattern.compile(
            "(?:please\\s+)?(?:"
                    + "list\\s+(?:the\\s+)?(?:registered\\s+)?" + ENGLISH_API
                    + "|(?:list|show(?:\\s+me)?|give\\s+me|display)\\s+"
                    + "(?:(?:all\\s+(?:the\\s+)?|(?:the\\s+)?(?:full|complete)\\s+)"
                    + "(?:registered\\s+)?" + ENGLISH_API
                    + "|(?:the\\s+)?(?:full\\s+|complete\\s+)?" + ENGLISH_API + "\\s+(?:list|inventory))"
                    + "|(?:the\\s+)?(?:full\\s+|complete\\s+)?" + ENGLISH_API + "\\s+(?:list|inventory))"
                    + ENGLISH_SCOPE + "(?:\\s+please)?");

    static ProjectQueryIntent classify(String question) {
        String normalized = Normalizer.normalize(question, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT).strip()
                .replaceAll("[\\s\\p{Z}]+", " ")
                .replaceFirst("[?.!。]+$", "").strip();
        if (KOREAN_INVENTORY.matcher(normalized).matches()) {
            return API_INVENTORY_KOREAN;
        }
        if (ENGLISH_INVENTORY.matcher(normalized).matches()) {
            return API_INVENTORY_ENGLISH;
        }
        return DOCUMENT_QUESTION;
    }
}
