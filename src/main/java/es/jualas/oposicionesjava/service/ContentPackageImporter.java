package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.dto.ContentPackageImportOut;

/** Importación de un paquete de contenido. La implementación valida el esquema y escribe el catálogo. */
public interface ContentPackageImporter {

	ContentPackageImportOut importPackage(Integer adminUserId, byte[] body);
}
