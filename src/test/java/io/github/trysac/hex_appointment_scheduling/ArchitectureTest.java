package io.github.trysac.hex_appointment_scheduling;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Layer rules of the hexagonal architecture, mirroring the u1327 rule set.
 *
 * <p>Only production classes are analysed; test classes are excluded.
 */
@AnalyzeClasses(
    packages = "io.github.trysac.hex_appointment_scheduling",
    importOptions = {ImportOption.DoNotIncludeTests.class, ProductionClassesOnly.class})
class ArchitectureTest {

  @ArchTest
  static final ArchRule domainIsFrameworkFree =
      noClasses()
          .that()
          .resideInAPackage("..domain..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "io.github.resilience4j..", "com.tngtech..", "org.junit..", "org.slf4j..");

  @ArchTest
  static final ArchRule domainDependsOnlyOnItself =
      noClasses()
          .that()
          .resideInAPackage("..domain..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("..application..", "..adapters..", "..bootstrap..");

  @ArchTest
  static final ArchRule applicationDependsOnlyOnDomain =
      noClasses()
          .that()
          .resideInAPackage("..application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("..adapters..", "..bootstrap..", "io.github.resilience4j..");

  @ArchTest
  static final ArchRule adaptersAreNeverCalledByDomainOrApplication =
      noClasses()
          .that()
          .resideInAnyPackage("..domain..", "..application..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..adapters..");

  @ArchTest
  static final ArchRule bootstrapIsNeverCalledByOtherLayers =
      noClasses()
          .that()
          .resideInAnyPackage("..domain..", "..application..", "..adapters..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..bootstrap..");

  @ArchTest
  static final ArchRule portsAreInterfaces =
      classes()
          .that()
          .resideInAPackage("..application..")
          .and()
          .haveSimpleNameEndingWith("Port")
          .should()
          .beInterfaces();

  @ArchTest
  static final ArchRule repositoriesArePorts =
      classes()
          .that()
          .resideInAPackage("..application..")
          .and()
          .haveSimpleNameEndingWith("Repository")
          .should()
          .beInterfaces();

  @ArchTest
  static final ArchRule useCasesAreInboundPorts =
      classes()
          .that()
          .resideInAPackage("..application..")
          .and()
          .haveSimpleNameEndingWith("Appointment")
          .should()
          .beInterfaces();

  @ArchTest
  static final ArchRule eventPublishersArePorts =
      classes()
          .that()
          .resideInAPackage("..application..")
          .and()
          .haveSimpleNameEndingWith("Publisher")
          .should()
          .beInterfaces();
}
