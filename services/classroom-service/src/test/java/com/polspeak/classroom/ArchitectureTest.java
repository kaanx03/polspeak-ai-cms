package com.polspeak.classroom;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

class ArchitectureTest {

  private final JavaClasses classes =
      new ClassFileImporter()
          .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
          .importPackages("com.polspeak.classroom");

  @Test
  void theDomainKnowsNothingAboutTheOtherLayersOrTheTransport() {
    noClasses()
        .that()
        .resideInAPackage("com.polspeak.classroom.*.domain..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(
            "com.polspeak.classroom.*.api..",
            "com.polspeak.classroom.*.application..",
            "com.polspeak.classroom.*.infrastructure..",
            "com.polspeak.classroom.api..",
            "org.springframework.web..",
            "org.springframework.http..",
            "org.springframework.kafka..",
            "org.apache.kafka..")
        .check(classes);
  }

  @Test
  void useCasesKnowNeitherControllersNorAdapters() {
    noClasses()
        .that()
        .resideInAPackage("com.polspeak.classroom.*.application..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(
            "com.polspeak.classroom.*.api..", "com.polspeak.classroom.*.infrastructure..")
        .check(classes);
  }

  @Test
  void controllersDoNotUseAdapters() {
    noClasses()
        .that()
        .resideInAPackage("com.polspeak.classroom.*.api..")
        .should()
        .dependOnClassesThat()
        .resideInAPackage("com.polspeak.classroom.*.infrastructure..")
        .check(classes);
  }
}
