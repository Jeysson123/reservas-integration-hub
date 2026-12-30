package com.reservas.integration.offers;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.onionArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(
    packages = "com.reservas.integration.offers",
    importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule DEPENDENCIES_POINT_INWARDS =
      onionArchitecture()
          .domainModels("..offers.domain..")
          .domainServices("..offers.domain..")
          .applicationServices("..offers.application..")
          .adapter("provider", "..infrastructure.provider..")
          .adapter("rest", "..infrastructure.rest..", "..infrastructure.security..")
          .adapter("config", "..infrastructure.config..");

  @ArchTest
  static final ArchRule CORE_DOES_NOT_KNOW_THE_FRAMEWORK =
      noClasses()
          .that()
          .resideInAnyPackage("..offers.domain..", "..offers.application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("io.quarkus..", "jakarta..", "org.eclipse.microprofile..");
}
