package es.jualas.oposicionesjava;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "es.jualas.oposicionesjava", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureRulesTest {

	@ArchTest
	static final ArchRule layers = layeredArchitecture()
		.consideringOnlyDependenciesInLayers()
		.layer("Controller").definedBy("es.jualas.oposicionesjava.controller..")
		.layer("Service").definedBy("es.jualas.oposicionesjava.service..")
		.layer("Repository").definedBy("es.jualas.oposicionesjava.repository..")
		.whereLayer("Controller").mayNotBeAccessedByAnyLayer()
		.whereLayer("Service").mayOnlyBeAccessedByLayers("Controller")
		.whereLayer("Repository").mayOnlyBeAccessedByLayers("Service");
}
