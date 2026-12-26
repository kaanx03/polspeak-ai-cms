package com.polspeak.content;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** The layers point inwards: api to application to domain, infrastructure never to api. */
@AnalyzeClasses(
    packages = "com.polspeak.content",
    importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  // The generated package com.polspeak.content.api is not a layer of an area.
  private static final String API = "com.polspeak.content.(*).api..";
  private static final String APPLICATION = "com.polspeak.content.(*).application..";
  private static final String DOMAIN = "com.polspeak.content.(*).domain..";
  private static final String INFRASTRUCTURE = "com.polspeak.content.(*).infrastructure..";

  @ArchTest
  static final ArchRule domainDependsOnNoOtherLayer =
      noClasses()
          .that()
          .resideInAPackage(DOMAIN)
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(API, APPLICATION, INFRASTRUCTURE);

  @ArchTest
  static final ArchRule domainKnowsNoTransport =
      noClasses()
          .that()
          .resideInAPackage(DOMAIN)
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "org.springframework.web..",
              "org.springframework.http..",
              "org.springframework.kafka..",
              "org.springframework.data.redis..",
              "com.polspeak.content.api..");

  @ArchTest
  static final ArchRule applicationStaysInside =
      noClasses()
          .that()
          .resideInAPackage(APPLICATION)
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(API, INFRASTRUCTURE);

  @ArchTest
  static final ArchRule apiAndInfrastructureDoNotMeet =
      noClasses()
          .that()
          .resideInAPackage(API)
          .should()
          .dependOnClassesThat()
          .resideInAPackage(INFRASTRUCTURE);

  @ArchTest
  static final ArchRule infrastructureKnowsNoControllers =
      noClasses()
          .that()
          .resideInAPackage(INFRASTRUCTURE)
          .should()
          .dependOnClassesThat()
          .resideInAPackage(API);
}
