package es.jualas.oposicionesjava.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ContentPackageSchemaTest {

	private final ObjectMapper mapper = new ObjectMapper();
	private final ContentPackageSchema schema = new ContentPackageSchema();

	@Test
	void acceptsTheFictitiousExample() throws Exception {
		var body = mapper.readTree(Files.readString(Path.of("contracts/examples/paquete-contenido.ejemplo.json")));
		assertDoesNotThrow(() -> schema.validate(body));
	}

	@Test
	void rejectsAnUnknownProperty() throws Exception {
		ObjectNode body = (ObjectNode) mapper.readTree(
			Files.readString(Path.of("contracts/examples/paquete-contenido.ejemplo.json")));
		body.put("extra", true);
		InvalidContentPackageException ex = assertThrows(InvalidContentPackageException.class, () -> schema.validate(body));
		assertTrue(ex.getMessage().contains("propiedad no permitida"));
	}

	@Test
	void rejectsAWrongSchemaVersion() throws Exception {
		ObjectNode body = (ObjectNode) mapper.readTree(
			Files.readString(Path.of("contracts/examples/paquete-contenido.ejemplo.json")));
		body.put("schema_version", "9.9.9");
		assertThrows(InvalidContentPackageException.class, () -> schema.validate(body));
	}

	@Test
	void classpathSchemaMatchesTheContractFile() throws Exception {
		String contract = Files.readString(Path.of("contracts/paquete-contenido.schema.json"));
		String classpath = Files.readString(Path.of("src/main/resources/contracts/paquete-contenido.schema.json"));
		org.junit.jupiter.api.Assertions.assertEquals(contract, classpath);
	}
}
