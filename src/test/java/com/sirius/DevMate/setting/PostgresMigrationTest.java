package com.sirius.DevMate.setting;

import org.flywaydb.core.Flyway;
import com.sirius.DevMate.service.rag.PgVectorProjectRetrieval;
import com.sirius.DevMate.service.rag.ProjectEmbeddingCache;
import com.sirius.DevMate.service.rag.ProjectSource;
import org.springframework.ai.embedding.EmbeddingModel;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "DEVMATE_RUN_POSTGRES_MIGRATION_TEST", matches = "true")
class PostgresMigrationTest {
    private final String url = System.getenv().getOrDefault("DEVMATE_TEST_POSTGRES_URL",
            "jdbc:postgresql://localhost:5432/devmate");
    private final String username = System.getenv().getOrDefault("DEVMATE_TEST_POSTGRES_USERNAME", "devmate");
    private final String password = System.getenv().getOrDefault("DEVMATE_TEST_POSTGRES_PASSWORD", "devmate-local");

    @Test
    void migratesAnEmptySchemaAndRunsAgainWithoutChanges() {
        String schema = isolatedSchema();
        try {
            var flyway = flyway(schema, false);
            assertThat(flyway.migrate().migrationsExecuted).isEqualTo(5);
            assertThat(flyway.migrate().migrationsExecuted).isZero();
            assertThat(jdbc(schema).queryForObject("SELECT count(*) FROM project", Long.class)).isZero();
        } finally {
            drop(schema);
        }
    }

    @Test
    void baselinesLegacySchemaAndPreservesKoreanTextAndNulls() throws IOException {
        String schema = isolatedSchema();
        try {
            JdbcTemplate jdbc = jdbc(schema);
            jdbc.execute(new ClassPathResource("db/migration/V1__create_devmate_schema.sql")
                    .getContentAsString(StandardCharsets.UTF_8));
            jdbc.execute("ALTER TABLE doc ALTER COLUMN path TYPE oid USING NULL::oid");
            jdbc.execute("""
                    INSERT INTO doc (doc_id, created_at, updated_at, method, path, parameter)
                    VALUES (1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'GET',
                            lo_from_bytea(0, convert_to('/시설', 'UTF8')), NULL)
                    """);
            long objectId = jdbc.queryForObject("SELECT path::bigint FROM doc WHERE doc_id = 1", Long.class);

            var flyway = flyway(schema, true);
            assertThat(flyway.migrate().migrationsExecuted).isEqualTo(4);
            assertThat(jdbc.queryForObject("SELECT path FROM doc WHERE doc_id = 1", String.class)).isEqualTo("/시설");
            assertThat(jdbc.queryForObject("SELECT parameter IS NULL FROM doc WHERE doc_id = 1", Boolean.class)).isTrue();
            assertThat(jdbc.queryForObject("SELECT lo_unlink(CAST(? AS oid))", Integer.class, objectId)).isEqualTo(1);
        } finally {
            drop(schema);
        }
    }

    @Test
    void vectorRetrievalReusesStoredEmbeddingAndRefreshesOnlyChangedSources() {
        admin().execute("CREATE EXTENSION IF NOT EXISTS vector WITH SCHEMA public");
        String schema = isolatedSchema();
        try {
            flyway(schema, false).migrate();
            JdbcTemplate jdbc = jdbc(schema);
            jdbc.execute("""
                    INSERT INTO project (project_id, title, short_description, project_status,
                        collaborate_style, preferred_region, project_level, recruit_size, current_size,
                        backend_members, current_backend, frontend_members, current_frontend,
                        design_members, current_design, pm_members, current_pm, created_at, updated_at)
                    VALUES (1, 'Fixture', 'Fixture', 'IN_PROGRESS', 'HYBRID', 'SEOUL', 'BEGINNER',
                            1, 1, 1, 1, 0, 0, 0, 0, 0, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                    """);
            var cache = new ProjectEmbeddingCache(jdbc);
            var vectors = new PgVectorProjectRetrieval(jdbc, cache);
            EmbeddingModel model = org.mockito.Mockito.mock(EmbeddingModel.class);
            org.mockito.Mockito.when(model.embed("시설 검색")).thenReturn(new float[]{1, 0});
            org.mockito.Mockito.when(model.embed(List.of("시설\n초안", "운영\n시간")))
                    .thenReturn(List.of(new float[]{1, 0}, new float[]{0, 1}));
            org.mockito.Mockito.when(model.embed(List.of("시설\n개정본")))
                    .thenReturn(List.of(new float[]{0.8f, 0.2f}));

            var first = new ProjectSource("api:1", "시설", "초안");
            var second = new ProjectSource("api:2", "운영", "시간");
            var revised = new ProjectSource("api:1", "시설", "개정본");
            assertThat(vectors.search(1L, model, "시설 검색", List.of(first, second), 2))
                    .containsExactly(first, second);
            assertThat(vectors.search(1L, model, "시설 검색", List.of(first, second), 2))
                    .containsExactly(first, second);
            assertThat(vectors.search(1L, model, "시설 검색", List.of(revised, second), 2))
                    .containsExactly(revised, second);
            org.mockito.Mockito.verify(model).embed(List.of("시설\n초안", "운영\n시간"));
            org.mockito.Mockito.verify(model).embed(List.of("시설\n개정본"));
            assertThat(jdbc.queryForObject("SELECT count(*) FROM rag_source_embedding", Long.class)).isEqualTo(2);
        } finally {
            drop(schema);
        }
    }

    @Test
    void renderDemoMigrationsSeedOnlyOnce() {
        String schema = isolatedSchema();
        try {
            var demo = Flyway.configure().dataSource(url, username, password).schemas(schema)
                    .locations("classpath:db/migration", "classpath:db/demo").load();
            assertThat(demo.migrate().migrationsExecuted).isEqualTo(9);
            assertThat(demo.migrate().migrationsExecuted).isZero();
            JdbcTemplate jdbc = jdbc(schema);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM project WHERE project_id < 0", Long.class))
                    .isEqualTo(7);
            assertThat(jdbc.queryForList("SELECT DISTINCT project_status FROM project", String.class))
                    .containsExactlyInAnyOrder("RECRUITING", "IN_PROGRESS", "COMPLETED");
            assertThat(jdbc.queryForObject("SELECT content FROM knowledge_document WHERE document_id = -814", String.class))
                    .contains("HTTP 409");
            assertThat(jdbc.queryForObject("SELECT count(*) FROM doc WHERE project_id = -213", Long.class))
                    .isEqualTo(7);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM doc WHERE project_id = -202", Long.class))
                    .isEqualTo(6);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM to_do_list WHERE project_id = -213 AND NOT done", Long.class))
                    .isEqualTo(2);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM review WHERE project_id = -214", Long.class))
                    .isEqualTo(2);
            assertThat(jdbc.queryForObject("SELECT '[1,0]'::vector <=> '[1,0]'::vector", Double.class))
                    .isZero();
        } finally {
            drop(schema);
        }
    }

    private Flyway flyway(String schema, boolean baselineExisting) {
        return Flyway.configure().dataSource(url, username, password).schemas(schema)
                .baselineOnMigrate(baselineExisting).load();
    }

    private JdbcTemplate jdbc(String schema) {
        String separator = url.contains("?") ? "&" : "?";
        return new JdbcTemplate(new DriverManagerDataSource(url + separator + "currentSchema=" + schema + ",public",
                username, password));
    }

    private String isolatedSchema() {
        String schema = "devmate_migration_" + UUID.randomUUID().toString().replace("-", "");
        admin().execute("CREATE SCHEMA " + schema);
        return schema;
    }

    private void drop(String schema) {
        admin().execute("DROP SCHEMA " + schema + " CASCADE");
    }

    private JdbcTemplate admin() {
        return new JdbcTemplate(new DriverManagerDataSource(url, username, password));
    }
}
