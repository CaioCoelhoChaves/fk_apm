package {{PACKAGE_NAME}};

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.library.Architectures.onionArchitecture;

public class ApplicationArchUnitTest {

    private static JavaClasses importedClasses;

    @BeforeAll
    public static void setup() {
        importedClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("{{PACKAGE_NAME}}");
    }

    @Test
    @DisplayName("Garantir isolamento estrito da Onion Architecture")
    public void ensureOnionArchitecture() {
        onionArchitecture()
                .domainModels("..domain.model..", "..domain.event..", "..domain.exception..")
                .domainServices("..domain.service..", "..domain.factory..", "..domain.repository..")
                .applicationServices("..application..")
                .adapter("persistence", "..infrastructure.persistence..")
                .adapter("web", "..infrastructure.controller..", "..infrastructure.mapper..")
                .adapter("external", "..infrastructure.adapters..")
                .withOptionalLayers(true)
                .check(importedClasses);
    }

    @Test
    @DisplayName("Controllers não devem acessar Repositories diretamente")
    public void controllersMustNotAccessRepositoriesDirectly() {
        noClasses().that().resideInAPackage("..controller..")
                .should().dependOnClassesThat().resideInAnyPackage("..domain.repository..", "..infrastructure.persistence..")
                .because("A camada de controle deve sempre interagir exclusivamente com Application Services")
                .check(importedClasses);
    }

    @Test
    @DisplayName("Proibir injeção de campo (@Autowired em atributos)")
    public void forbidFieldInjection() {
        noFields().should().beAnnotatedWith(Autowired.class)
                .because("Dependências devem ser declaradas como private final e injetadas via construtor")
                .check(importedClasses);
    }

    @Test
    @DisplayName("Proibir parseamento de Throwable.getMessage() para fluxo de controle")
    public void forbidExceptionMessageParsing() {
        noClasses().that().resideInAnyPackage("..application..", "..controller..")
                .should().callMethod(Throwable.class, "getMessage")
                .because("Falhas devem ser tratadas por tipos explícitos de exceção, nunca parseando mensagens")
                .check(importedClasses);
    }

    @Test
    @DisplayName("Garantir convenção de nomenclatura")
    public void namingConventionsMustBeRespected() {
        classes().that().resideInAPackage("..controller..")
                .and().areAnnotatedWith(org.springframework.web.bind.annotation.RestController.class)
                .should().haveSimpleNameEndingWith("Controller")
                .check(importedClasses);
    }

    /*
     * Habilite quando spring-modulith-starter-test e jmolecules-archunit estiverem no pom.xml:
     *
     * @Test
     * void verifySpringModulithAndJMolecules() {
     *     org.springframework.modulith.core.ApplicationModules.of(Application.class).verify();
     *     org.jmolecules.archunit.JMoleculesDddRules.all().check(importedClasses);
     * }
     */
}
