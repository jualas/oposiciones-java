package es.jualas.oposicionesjava.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.jualas.oposicionesjava.domain.ConvocatoriaPhase;
import es.jualas.oposicionesjava.domain.ConvocatoriaTurn;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.dto.ConvocatoriaCreate;
import es.jualas.oposicionesjava.dto.QuestionReviewPatch;
import es.jualas.oposicionesjava.dto.ReviewStatus;
import es.jualas.oposicionesjava.dto.SyllabusVisibleBlock;
import es.jualas.oposicionesjava.dto.SyllabusVisibleItemOut;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class McpToolService {

	static final int MAX_PART_CHARS = 20_000;

	private final ObjectMapper mapper;
	private final MemberGroupService memberGroups;
	private final SyllabusVisibleService visibleSyllabus;
	private final PracticeService practice;
	private final AttemptService attempts;
	private final GroupService groups;
	private final SyllabusTrainerService trainerSyllabus;
	private final QuestionBankService bank;
	private final AdminService admin;
	private final ConvocatoriaService convocatorias;
	private final UserConvocatoriaService userConvocatorias;

	public McpToolService(
			MemberGroupService memberGroups,
			SyllabusVisibleService visibleSyllabus,
			PracticeService practice,
			AttemptService attempts,
			GroupService groups,
			SyllabusTrainerService trainerSyllabus,
			QuestionBankService bank,
			AdminService admin,
			ConvocatoriaService convocatorias,
			UserConvocatoriaService userConvocatorias) {
		this.mapper = new ObjectMapper().findAndRegisterModules();
		this.memberGroups = memberGroups;
		this.visibleSyllabus = visibleSyllabus;
		this.practice = practice;
		this.attempts = attempts;
		this.groups = groups;
		this.trainerSyllabus = trainerSyllabus;
		this.bank = bank;
		this.admin = admin;
		this.convocatorias = convocatorias;
		this.userConvocatorias = userConvocatorias;
	}

	public List<Map<String, Object>> toolsFor(UserRole role) {
		return switch (role) {
			case opositor -> opositorTools();
			case formador -> formadorTools();
			case administrador -> adminTools();
		};
	}

	public String instructionsFor(UserRole role) {
		return switch (role) {
			case opositor -> """
				Eres un tutor de estudio. Explica solo temas ya abiertos del temario. \
				Usa únicamente las preguntas que entregue la aplicación. No inventes preguntas nuevas. \
				No reveles ni deduzcas la opción correcta antes de que el opositor responda en la aplicación. \
				Si te piden la respuesta de una pregunta, niégate y ayúdale a razonar el tema.""";
			case formador -> "Ayudas al formador con sus grupos, el temario y la cola de revisión de su alcance.";
			case administrador -> "Ayudas al administrador con la revisión de preguntas, activaciones y estadísticas.";
		};
	}

	public Object call(UserRole role, Integer userId, String name, JsonNode arguments) {
		JsonNode args = arguments == null || arguments.isNull() ? mapper.createObjectNode() : arguments;
		return switch (role) {
			case opositor -> callOpositor(userId, name, args);
			case formador -> callFormador(userId, name, args);
			case administrador -> callAdmin(userId, name, args);
		};
	}

	private Object callOpositor(Integer userId, String name, JsonNode args) {
		return switch (name) {
			case "mis_grupos" -> memberGroups.list(userId);
			case "temario_abierto" -> openSyllabus(userId, requiredInt(args, "group_id"), optionalInt(args, "item_id"), optionalInt(args, "parte"));
			case "preguntas_de_practica" -> practice.practiceSet(
				userId,
				boundedLimit(args, 5, 10),
				optionalInt(args, "track_id"));
			case "mis_fallos" -> attempts.mistakesForTutor(userId);
			case "mis_convocatorias" -> userConvocatorias.listMine(userId, UserRole.opositor);
			case "convocatorias_disponibles" -> convocatorias.listCatalog(
				userId, UserRole.opositor, optionalInt(args, "track_id"), false);
			default -> throw new McpUnknownToolException();
		};
	}

	private Object callFormador(Integer userId, String name, JsonNode args) {
		return switch (name) {
			case "mis_grupos" -> groups.listMine(userId);
			case "miembros_del_grupo" -> groups.listMembers(userId, requiredInt(args, "group_id"));
			case "temario_del_grupo" -> trainerSyllabus.list(userId, requiredInt(args, "group_id"));
			case "preguntas_pendientes" -> pendingQuestions(userId, args);
			case "revisar_pregunta" -> bank.review(
				userId,
				requiredInt(args, "question_id"),
				new QuestionReviewPatch(requiredBoolean(args, "pending_review"), null));
			default -> throw new McpUnknownToolException();
		};
	}

	private Object callAdmin(Integer userId, String name, JsonNode args) {
		return switch (name) {
			case "preguntas_pendientes" -> pendingQuestions(userId, args);
			case "revisar_pregunta" -> bank.review(
				userId,
				requiredInt(args, "question_id"),
				new QuestionReviewPatch(requiredBoolean(args, "pending_review"), null));
			case "estadisticas_formadores" -> admin.trainerStats(userId);
			case "activaciones" -> admin.listEntitlements(userId);
			case "convocatorias" -> convocatorias.listCatalog(
				userId,
				UserRole.administrador,
				optionalInt(args, "track_id"),
				optionalBoolean(args, "include_unpublished", true));
			case "crear_convocatoria_borrador" -> createDraftConvocatoria(userId, args);
			default -> throw new McpUnknownToolException();
		};
	}

	/** Por páginas: la cola puede tener cientos de preguntas con su cita. */
	private Object pendingQuestions(Integer userId, JsonNode args) {
		Integer page = optionalInt(args, "pagina");
		if (page != null && (page < 1 || page > 100_000)) {
			throw new McpInvalidArgumentsException("pagina debe ser 1 o más");
		}
		return bank.reviewQueue(
			userId, ReviewStatus.pending, optionalInt(args, "track_id"), null, page == null ? 0 : page - 1, 20);
	}

	private List<Map<String, Object>> openSyllabus(Integer userId, Integer groupId, Integer itemId, Integer part) {
		List<SyllabusVisibleBlock> blocks = visibleSyllabus.visible(userId, groupId, UserRole.opositor);
		if (itemId == null) {
			return blocks.stream().map(this::blockMap).toList();
		}
		for (SyllabusVisibleBlock block : blocks) {
			for (SyllabusVisibleItemOut item : block.items()) {
				if (itemId.equals(item.id())) {
					return List.of(Map.of(
						"syllabus_id", block.syllabusId(),
						"syllabus_title", block.syllabusTitle(),
						"item", itemPart(item, part == null ? 1 : part)));
				}
			}
		}
		throw new SyllabusItemNotFoundException();
	}

	private Map<String, Object> blockMap(SyllabusVisibleBlock block) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("syllabus_id", block.syllabusId());
		map.put("syllabus_title", block.syllabusTitle());
		map.put("items", block.items().stream()
			.map(item -> Map.of("id", item.id(), "title", item.title(), "opens_at", item.opensAt()))
			.toList());
		return map;
	}

	private static Map<String, Object> itemPart(SyllabusVisibleItemOut item, int part) {
		List<String> parts = splitBody(item.body());
		if (part < 1 || part > parts.size()) {
			throw new McpInvalidArgumentsException("parte debe estar entre 1 y " + parts.size());
		}
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("id", item.id());
		map.put("title", item.title());
		map.put("parte", part);
		map.put("partes", parts.size());
		map.put("body", parts.get(part - 1));
		return map;
	}

	/** Trocea un tema largo sin cortar líneas, para no llenar el chat de una vez. */
	static List<String> splitBody(String body) {
		List<String> parts = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		for (String line : (body == null ? "" : body).split("\n", -1)) {
			boolean full = current.length() + line.length() > MAX_PART_CHARS;
			boolean articleStart = line.startsWith("### ") && current.length() > MAX_PART_CHARS * 3 / 4;
			if (!current.isEmpty() && (full || articleStart)) {
				parts.add(current.toString());
				current.setLength(0);
			}
			current.append(line).append('\n');
		}
		parts.add(current.toString());
		return parts;
	}

	private static List<Map<String, Object>> opositorTools() {
		List<Map<String, Object>> tools = new ArrayList<>();
		tools.add(tool("mis_grupos", "Lista los grupos en los que estudia el opositor.", Map.of()));
		tools.add(tool(
			"temario_abierto",
			"Lista los temas ya abiertos de un grupo. Con item_id devuelve el texto de ese tema, por partes.",
			Map.of(
				"group_id", prop("integer", "Identificador del grupo"),
				"item_id", prop("integer", "Si se indica, devuelve el texto de ese tema abierto"),
				"parte", prop("integer", "Parte del texto del tema, desde 1; la respuesta indica cuántas hay"))));
		tools.add(tool(
			"preguntas_de_practica",
			"Entrega preguntas de práctica de la aplicación, sin la respuesta correcta.",
			Map.of(
				"limit", prop("integer", "Número de preguntas, entre 1 y 10"),
				"track_id", prop("integer", "Itinerario del grupo (track_id en mis_grupos). Hace falta si hay varias oposiciones"))));
		tools.add(tool(
			"mis_fallos",
			"Historial de fallos del propio opositor, sin la opción correcta.",
			Map.of()));
		tools.add(tool(
			"mis_convocatorias",
			"Lista las convocatorias que sigue el opositor, su fase, hitos y próximo plazo crítico.",
			Map.of()));
		tools.add(tool(
			"convocatorias_disponibles",
			"Consulta convocatorias oficiales publicadas y sus hitos.",
			Map.of("track_id", prop("integer", "Itinerario opcional para filtrar"))));
		return tools;
	}

	private static List<Map<String, Object>> formadorTools() {
		List<Map<String, Object>> tools = new ArrayList<>();
		tools.add(tool("mis_grupos", "Lista los grupos del formador.", Map.of()));
		tools.add(tool(
			"miembros_del_grupo",
			"Lista los miembros de un grupo propio.",
			Map.of("group_id", prop("integer", "Identificador del grupo"))));
		tools.add(tool(
			"temario_del_grupo",
			"Lista los temarios de un grupo propio.",
			Map.of("group_id", prop("integer", "Identificador del grupo"))));
		tools.add(tool(
			"preguntas_pendientes",
			"Lista preguntas pendientes de revisión dentro del alcance del formador.",
			Map.of(
				"track_id", prop("integer", "Itinerario opcional"),
				"pagina", prop("integer", "Página de 20 preguntas, desde 1; total indica cuántas hay"))));
		tools.add(tool(
			"revisar_pregunta",
			"Aprueba o devuelve a revisión una pregunta del alcance del formador.",
			Map.of(
				"question_id", prop("integer", "Identificador de la pregunta"),
				"pending_review", prop("boolean", "true para devolver a revisión, false para aprobar"))));
		return tools;
	}

	private static List<Map<String, Object>> adminTools() {
		List<Map<String, Object>> tools = new ArrayList<>();
		tools.add(tool(
			"preguntas_pendientes",
			"Lista preguntas pendientes de revisión.",
			Map.of(
				"track_id", prop("integer", "Itinerario opcional"),
				"pagina", prop("integer", "Página de 20 preguntas, desde 1; total indica cuántas hay"))));
		tools.add(tool(
			"revisar_pregunta",
			"Aprueba o devuelve a revisión una pregunta.",
			Map.of(
				"question_id", prop("integer", "Identificador de la pregunta"),
				"pending_review", prop("boolean", "true para devolver a revisión, false para aprobar"))));
		tools.add(tool("estadisticas_formadores", "Resumen de grupos y formadores.", Map.of()));
		tools.add(tool("activaciones", "Lista las activaciones de formadores por itinerario.", Map.of()));
		tools.add(tool(
			"convocatorias",
			"Lista convocatorias oficiales y borradores con sus hitos del calendario.",
			Map.of(
				"track_id", prop("integer", "Itinerario opcional"),
				"include_unpublished", prop("boolean", "Incluir borradores no publicados (por defecto true)"))));
		tools.add(tool(
			"crear_convocatoria_borrador",
			"Crea una propuesta de convocatoria en borrador (is_published=false) para revisión del administrador.",
			Map.of(
				"track_id", prop("integer", "Identificador del itinerario"),
				"code", prop("string", "Código único de la convocatoria"),
				"title", prop("string", "Título oficial de la convocatoria"),
				"year", prop("integer", "Año de la convocatoria (2000-2100)"),
				"boe_id", prop("string", "Identificador BOE opcional"),
				"boe_url", prop("string", "URL oficial del BOE opcional"))));
		return tools;
	}

	private static Map<String, Object> tool(String name, String description, Map<String, Object> properties) {
		Map<String, Object> schema = new LinkedHashMap<>();
		schema.put("type", "object");
		schema.put("properties", properties);
		schema.put("additionalProperties", false);
		List<String> required = new ArrayList<>();
		if (properties.containsKey("group_id")) {
			required.add("group_id");
		}
		if (properties.containsKey("question_id")) {
			required.add("question_id");
			required.add("pending_review");
		}
		if (properties.containsKey("code") && properties.containsKey("year")) {
			required.add("track_id");
			required.add("code");
			required.add("title");
			required.add("year");
		}
		if (!required.isEmpty()) {
			schema.put("required", required);
		}
		Map<String, Object> tool = new LinkedHashMap<>();
		tool.put("name", name);
		tool.put("description", description);
		tool.put("inputSchema", schema);
		return tool;
	}

	private static Map<String, Object> prop(String type, String description) {
		return Map.of("type", type, "description", description);
	}

	private static int boundedLimit(JsonNode args, int fallback, int max) {
		Integer value = optionalInt(args, "limit");
		if (value == null) {
			return fallback;
		}
		if (value < 1 || value > max) {
			throw new McpInvalidArgumentsException("limit debe estar entre 1 y " + max);
		}
		return value;
	}

	private static Integer requiredInt(JsonNode args, String field) {
		Integer value = optionalInt(args, field);
		if (value == null) {
			throw new McpInvalidArgumentsException("Falta " + field);
		}
		return value;
	}

	private static Integer optionalInt(JsonNode args, String field) {
		JsonNode node = args.get(field);
		if (node == null || node.isNull()) {
			return null;
		}
		if (!node.isIntegralNumber()) {
			throw new McpInvalidArgumentsException(field + " debe ser un entero");
		}
		return node.intValue();
	}

	private Object createDraftConvocatoria(Integer adminId, JsonNode args) {
		return convocatorias.create(
			adminId,
			new ConvocatoriaCreate(
				requiredInt(args, "track_id"),
				requiredString(args, "code"),
				requiredString(args, "title"),
				requiredInt(args, "year"),
				ConvocatoriaTurn.libre,
				null,
				optionalString(args, "boe_id"),
				optionalString(args, "boe_url"),
				null,
				ConvocatoriaPhase.anunciada,
				false));
	}

	private static String requiredString(JsonNode args, String field) {
		String value = optionalString(args, field);
		if (value == null || value.isBlank()) {
			throw new McpInvalidArgumentsException("Falta " + field);
		}
		return value;
	}

	private static String optionalString(JsonNode args, String field) {
		JsonNode node = args.get(field);
		if (node == null || node.isNull()) {
			return null;
		}
		if (!node.isTextual()) {
			throw new McpInvalidArgumentsException(field + " debe ser texto");
		}
		return node.asText().strip();
	}

	private static boolean optionalBoolean(JsonNode args, String field, boolean fallback) {
		JsonNode node = args.get(field);
		if (node == null || node.isNull()) {
			return fallback;
		}
		if (!node.isBoolean()) {
			throw new McpInvalidArgumentsException(field + " debe ser verdadero o falso");
		}
		return node.booleanValue();
	}

	private static boolean requiredBoolean(JsonNode args, String field) {
		JsonNode node = args.get(field);
		if (node == null || !node.isBoolean()) {
			throw new McpInvalidArgumentsException(field + " debe ser verdadero o falso");
		}
		return node.booleanValue();
	}
}
