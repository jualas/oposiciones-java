package es.jualas.oposicionesjava.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import es.jualas.oposicionesjava.domain.AdministrationLevel;
import es.jualas.oposicionesjava.domain.ContentPackage;
import es.jualas.oposicionesjava.domain.ExamTrack;
import es.jualas.oposicionesjava.domain.Question;
import es.jualas.oposicionesjava.domain.QuestionSource;
import es.jualas.oposicionesjava.domain.TrackSyllabus;
import es.jualas.oposicionesjava.domain.TrackSyllabusItem;
import es.jualas.oposicionesjava.dto.ContentPackageImportOut;
import es.jualas.oposicionesjava.repository.ContentPackageRepository;
import es.jualas.oposicionesjava.repository.ExamTrackRepository;
import es.jualas.oposicionesjava.repository.QuestionRepository;
import es.jualas.oposicionesjava.repository.TrackSyllabusItemRepository;
import es.jualas.oposicionesjava.repository.TrackSyllabusRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContentPackageImportService implements ContentPackageImporter {

	private static final int MAX_QUESTIONS = 5000;
	private static final int MAX_BYTES = 8 * 1024 * 1024;

	private final UserRepository users;
	private final ExamTrackRepository tracks;
	private final QuestionRepository questions;
	private final ContentPackageRepository packages;
	private final TrackSyllabusRepository syllabi;
	private final TrackSyllabusItemRepository syllabusItems;
	private final ContentPackageSchema schema;
	private final ObjectMapper mapper = new ObjectMapper();

	public ContentPackageImportService(
			UserRepository users,
			ExamTrackRepository tracks,
			QuestionRepository questions,
			ContentPackageRepository packages,
			TrackSyllabusRepository syllabi,
			TrackSyllabusItemRepository syllabusItems,
			ContentPackageSchema schema) {
		this.users = users;
		this.tracks = tracks;
		this.questions = questions;
		this.packages = packages;
		this.syllabi = syllabi;
		this.syllabusItems = syllabusItems;
		this.schema = schema;
	}

	@Override
	@Transactional
	public ContentPackageImportOut importPackage(Integer adminUserId, byte[] raw) {
		AdminAccess.requireAdmin(users, adminUserId);
		JsonNode body = parse(raw);
		schema.validate(body);
		if (body.path("questions").size() > MAX_QUESTIONS) {
			throw new InvalidContentPackageException("El paquete supera el máximo de preguntas");
		}
		checkQuestionRules(body);

		String packageId = body.path("package_id").asText();
		String hash = sha256(canonical(body));
		var existing = packages.findByPackageId(packageId);
		if (existing.isPresent()) {
			ContentPackage stored = existing.get();
			if (!stored.getContentSha256().equals(hash)) {
				throw new ContentPackageConflictException();
			}
			ExamTrack track = stored.getTrack();
			return new ContentPackageImportOut(
				packageId,
				track.getId(),
				true,
				0,
				syllabusItemCount(track, body.path("syllabus").path("version").asText()));
		}

		ExamTrack track = upsertTrack(body.path("opposition"), body.path("convocatoria").path("id").asText());
		int syllabusCount = upsertSyllabus(track, packageId, body.path("syllabus"));
		int created = insertQuestions(track, packageId, body.path("questions"));
		packages.save(ContentPackage.record(
			packageId,
			body.path("schema_version").asText(),
			OffsetDateTime.parse(body.path("published_at").asText()).toLocalDateTime(),
			body.path("opposition").path("slug").asText(),
			body.path("convocatoria").path("id").asText(),
			hash,
			track));
		return new ContentPackageImportOut(packageId, track.getId(), false, created, syllabusCount);
	}

	private JsonNode parse(byte[] raw) {
		if (raw == null || raw.length == 0) {
			throw new InvalidContentPackageException("El paquete está vacío");
		}
		if (raw.length > MAX_BYTES) {
			throw new InvalidContentPackageException("El paquete es demasiado grande");
		}
		try {
			return mapper.readTree(raw);
		}
		catch (Exception ex) {
			throw new InvalidContentPackageException("El paquete no es JSON válido");
		}
	}

	private void checkQuestionRules(JsonNode body) {
		Set<String> syllabusUids = new HashSet<>();
		for (JsonNode item : body.path("syllabus").path("items")) {
			if (!syllabusUids.add(item.path("uid").asText())) {
				throw new InvalidContentPackageException("El temario repite un uid");
			}
		}
		Set<String> externalIds = new HashSet<>();
		for (JsonNode question : body.path("questions")) {
			String externalId = question.path("external_id").asText();
			if (!externalIds.add(externalId)) {
				throw new InvalidContentPackageException("El paquete repite un external_id");
			}
			int correct = question.path("correct_index").asInt();
			if (correct < 0 || correct >= question.path("options").size()) {
				throw new InvalidContentPackageException("correct_index fuera de options");
			}
			JsonNode syllabusUid = question.get("syllabus_uid");
			if (syllabusUid != null && !syllabusUid.isNull() && !syllabusUids.contains(syllabusUid.asText())) {
				throw new InvalidContentPackageException("syllabus_uid no está en el temario");
			}
		}
	}

	private ExamTrack upsertTrack(JsonNode opposition, String convocatoriaId) {
		String slug = opposition.path("slug").asText();
		AdministrationLevel level = AdministrationLevel.valueOf(opposition.path("administration_level").asText());
		Map<String, Object> metadata = new LinkedHashMap<>();
		metadata.put("opposition_id", opposition.path("id").asText());
		metadata.put("convocatoria_id", convocatoriaId);
		putNullable(metadata, "group", opposition.get("group"));
		putNullable(metadata, "code", opposition.get("code"));
		return tracks.findBySlug(slug).map(existing -> {
			existing.setTitle(opposition.path("name").asText());
			existing.setAdministrationLevel(level);
			existing.setMetadata(metadata);
			return existing;
		}).orElseGet(() -> tracks.save(ExamTrack.create(
			slug,
			opposition.path("name").asText(),
			level,
			false,
			metadata)));
	}

	private int upsertSyllabus(ExamTrack track, String packageId, JsonNode syllabus) {
		String version = syllabus.path("version").asText();
		TrackSyllabus stored = syllabi.findByTrack_IdAndVersion(track.getId(), version).orElseGet(() -> syllabi.save(
			TrackSyllabus.create(track, packageId, version, syllabus.path("title").asText())));
		stored.setTitle(syllabus.path("title").asText());
		stored.setPackageId(packageId);
		for (JsonNode item : syllabus.path("items")) {
			String uid = item.path("uid").asText();
			String block = textOrNull(item.get("block"));
			Integer number = item.get("number") == null || item.get("number").isNull() ? null : item.get("number").intValue();
			String title = item.path("title").asText();
			int sort = item.path("sort_order").asInt();
			syllabusItems.findBySyllabus_IdAndUid(stored.getId(), uid).ifPresentOrElse(
				existing -> existing.replace(block, number, title, sort),
				() -> syllabusItems.save(TrackSyllabusItem.create(stored, uid, block, number, title, sort)));
		}
		return (int) syllabusItems.countBySyllabus_Id(stored.getId());
	}

	private int insertQuestions(ExamTrack track, String packageId, JsonNode rows) {
		int created = 0;
		for (JsonNode row : rows) {
			List<String> options = new ArrayList<>();
			for (JsonNode option : row.path("options")) {
				options.add(option.asText());
			}
			String origin = row.path("origin").asText();
			QuestionSource source = QuestionSource.valueOf(origin);
			boolean pending = pendingReview(origin, row.path("review_status").asText());
			questions.save(Question.imported(
				row.path("text").asText(),
				options,
				row.path("correct_index").asInt(),
				textOrNull(row.get("article_ref")),
				source,
				pending,
				track,
				packageId,
				row.path("external_id").asText(),
				textOrNull(row.get("syllabus_uid")))
				.withContext(
					textOrNull(row.get("exam_label")),
					textOrNull(row.get("source_quote")),
					textOrNull(row.get("explanation")),
					textOrNull(row.get("source_url")),
					textOrNull(row.get("review_note"))));
			created++;
		}
		return created;
	}

	static boolean pendingReview(String origin, String reviewStatus) {
		if ("generated".equals(origin)) {
			return true;
		}
		return !"approved".equals(reviewStatus);
	}

	private int syllabusItemCount(ExamTrack track, String version) {
		return syllabi.findByTrack_IdAndVersion(track.getId(), version)
			.map(syllabus -> (int) syllabusItems.countBySyllabus_Id(syllabus.getId()))
			.orElse(0);
	}

	private String canonical(JsonNode node) {
		try {
			return mapper.writeValueAsString(sort(node));
		}
		catch (Exception ex) {
			throw new InvalidContentPackageException("El paquete no se pudo leer");
		}
	}

	private JsonNode sort(JsonNode node) {
		if (node.isObject()) {
			ObjectNode sorted = mapper.createObjectNode();
			node.propertyStream()
				.sorted(Map.Entry.comparingByKey())
				.forEach(entry -> sorted.set(entry.getKey(), sort(entry.getValue())));
			return sorted;
		}
		if (node.isArray()) {
			ArrayNode array = mapper.createArrayNode();
			for (JsonNode child : node) {
				array.add(sort(child));
			}
			return array;
		}
		return node;
	}

	private static String sha256(String text) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 no disponible");
		}
	}

	private static void putNullable(Map<String, Object> metadata, String key, JsonNode value) {
		if (value != null && !value.isNull()) {
			metadata.put(key, value.asText());
		}
	}

	private static String textOrNull(JsonNode value) {
		if (value == null || value.isNull()) {
			return null;
		}
		return value.asText();
	}
}
