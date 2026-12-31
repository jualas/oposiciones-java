package es.jualas.oposicionesjava;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

class AlembicBaselineTests {

	@Test
	void baselineSkipsDemoSeedAndAddsPackageSchema() throws Exception {
		try (PostgreSQLContainer postgres = new PostgreSQLContainer(DockerImageName.parse("postgres:16-alpine"))) {
			postgres.start();
			try (Connection connection = DriverManager.getConnection(
					postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
					Statement statement = connection.createStatement()) {
				statement.execute("""
					CREATE TYPE userrole AS ENUM ('formador', 'opositor', 'administrador');
					CREATE TYPE questionsource AS ENUM ('seed', 'dify_generated', 'imported');
					CREATE TYPE administrationlevel AS ENUM ('estatal', 'autonomica', 'local');
					CREATE TABLE exam_tracks (
					    id SERIAL PRIMARY KEY,
					    slug VARCHAR(120) NOT NULL UNIQUE,
					    title VARCHAR(300) NOT NULL,
					    metadata JSONB,
					    administration_level administrationlevel NOT NULL,
					    is_published BOOLEAN NOT NULL,
					    created_at TIMESTAMP
					);
					CREATE TABLE users (
					    id SERIAL PRIMARY KEY,
					    email VARCHAR(320) NOT NULL UNIQUE,
					    hashed_password VARCHAR(255) NOT NULL,
					    role userrole NOT NULL,
					    full_name VARCHAR(200),
					    is_active BOOLEAN,
					    convocatoria_id VARCHAR(160),
					    convocatoria_set_at TIMESTAMP,
					    created_at TIMESTAMP
					);
					CREATE TABLE groups (
					    id SERIAL PRIMARY KEY,
					    name VARCHAR(200) NOT NULL,
					    track_id INTEGER REFERENCES exam_tracks (id)
					);
					INSERT INTO exam_tracks (slug, title, administration_level, is_published)
					VALUES ('constitucion-tronco-comun', 'Constitución', 'estatal', true),
					       ('oposicion-real', 'Oposición real', 'estatal', true);
					CREATE TABLE questions (
					    id SERIAL PRIMARY KEY,
					    text TEXT NOT NULL,
					    options JSONB NOT NULL,
					    correct_index INTEGER NOT NULL,
					    article_ref VARCHAR(120),
					    source questionsource NOT NULL,
					    pending_review BOOLEAN,
					    group_id INTEGER,
					    track_id INTEGER,
					    created_at TIMESTAMP
					);
					CREATE TABLE alembic_version (version_num VARCHAR(32) PRIMARY KEY);
					INSERT INTO alembic_version (version_num) VALUES ('006');
					INSERT INTO users (email, hashed_password, role, full_name, is_active, created_at)
					VALUES ('existente@example.com', 'hash-demo', 'administrador', 'Existente', true, NOW());
					INSERT INTO questions (text, options, correct_index, source, pending_review, created_at)
					VALUES ('Pregunta previa', '["a","b"]'::jsonb, 0, 'seed', false, NOW());
					""");
			}

			Flyway.configure()
				.dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
				.locations("classpath:db/migration")
				.baselineOnMigrate(true)
				.baselineVersion("2")
				.load()
				.migrate();

			try (Connection connection = DriverManager.getConnection(
					postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
					Statement statement = connection.createStatement()) {
				assertThat(scalar(statement, "SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank DESC LIMIT 1"))
					.isEqualTo("9");
				assertThat(scalar(statement, "SELECT string_agg(slug, ',') FROM exam_tracks WHERE is_published"))
					.isEqualTo("oposicion-real");
				assertThat(scalar(statement, "SELECT count(*) FROM exam_tracks")).isEqualTo("2");
				assertThat(scalar(statement, "SELECT count(*) FROM users")).isEqualTo("1");
				assertThat(scalar(statement, "SELECT count(*) FROM users WHERE email = 'formador@example.com'")).isEqualTo("0");
				assertThat(scalar(statement, "SELECT count(*) FROM questions")).isEqualTo("1");
				assertThat(scalar(statement, "SELECT count(*) FROM information_schema.tables WHERE table_name = 'content_packages'"))
					.isEqualTo("1");
				assertThat(scalar(statement, "SELECT count(*) FROM information_schema.tables WHERE table_name = 'api_tokens'"))
					.isEqualTo("1");
				assertThat(scalar(statement, "SELECT count(*) FROM information_schema.tables WHERE table_name = 'refresh_tokens'"))
					.isEqualTo("1");
				assertThat(scalar(statement, "SELECT count(*) FROM information_schema.tables WHERE table_name IN ('convocatorias', 'convocatoria_milestones', 'user_convocatorias')"))
					.isEqualTo("3");
				assertThat(scalar(statement, """
					SELECT count(*) FROM pg_enum e
					JOIN pg_type t ON t.oid = e.enumtypid
					WHERE t.typname = 'questionsource'
					  AND e.enumlabel IN ('generated', 'dify_generated', 'official')
					""")).isEqualTo("3");
				statement.execute("""
					INSERT INTO users (email, hashed_password, role, is_active, created_at)
					VALUES ('nuevo@example.com', 'hash-demo', 'opositor', true, NOW())
					""");
				assertThat(scalar(statement, "SELECT count(*) FROM users")).isEqualTo("2");
			}
		}
	}

	private static String scalar(Statement statement, String sql) throws Exception {
		try (ResultSet rows = statement.executeQuery(sql)) {
			assertThat(rows.next()).isTrue();
			return rows.getString(1);
		}
	}
}
