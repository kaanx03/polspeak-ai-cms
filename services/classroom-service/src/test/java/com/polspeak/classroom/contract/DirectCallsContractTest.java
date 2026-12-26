package com.polspeak.classroom.contract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.polspeak.classroom.assignment.domain.LessonContent;
import com.polspeak.classroom.student.domain.LearnerAccounts;
import com.polspeak.common.web.ServiceAccountAutoConfiguration;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.cloud.loadbalancer.config.BlockingLoadBalancerClientAutoConfiguration;
import org.springframework.cloud.loadbalancer.config.LoadBalancerAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import sh.stubborn.contract.stubrunner.StubFinder;
import sh.stubborn.contract.stubrunner.StubsMode;
import sh.stubborn.contract.stubrunner.spring.AutoConfigureStubRunner;

/** Calls user-service and content-service as their published contracts describe them. */
@SpringBootTest(
    classes = DirectCallsContractTest.Calls.class,
    webEnvironment = SpringBootTest.WebEnvironment.NONE,
    properties = {"polspeak.service-account.secret=contract-secret", "eureka.client.enabled=false"})
@AutoConfigureStubRunner(
    ids = {"com.polspeak:user-service", "com.polspeak:content-service"},
    stubsMode = StubsMode.LOCAL)
class DirectCallsContractTest {

  private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-000000000001");
  private static final UUID LESSON = UUID.fromString("7a0f5a3e-2f0b-4c43-8a0e-5b6c7d8e9f01");
  private static final UUID UNKNOWN = UUID.fromString("ffffffff-ffff-4fff-8fff-ffffffffffff");
  private static final UUID LEARNER = UUID.fromString("6f1d1c52-6b7e-4a3a-9a55-0c5c8f1a2b11");
  private static final UUID OTHER = UUID.fromString("2b9e4f60-1c3d-4e5f-8a7b-9c0d1e2f3a4b");
  private static final String PASSWORD = "an invented password";

  @Autowired private LearnerAccounts accounts;
  @Autowired private LessonContent lessons;

  @Test
  void createsALogin() {
    var account = accounts.create(LEARNER, "ada@example.org", PASSWORD, "Ada Example");

    assertThat(account.email()).isEqualTo("ada@example.org");
    assertThat(account.userId()).isNotNull();
  }

  @Test
  void anEmailAddressCanBeInUse() {
    assertThatThrownBy(() -> accounts.create(OTHER, "used@example.org", PASSWORD, "Ada Example"))
        .isInstanceOf(LearnerAccounts.EmailInUseException.class);
  }

  @Test
  void readsTheFactsOfALesson() {
    assertThat(lessons.find(LESSON, OWNER))
        .contains(new LessonContent.Summary(LESSON, OWNER, "Past simple", true));
  }

  @Test
  void aLessonCanBeUnknown() {
    assertThat(lessons.find(UNKNOWN, OWNER)).isEmpty();
  }

  /** Only the two adapters and what they need; the stubs take the place of the registry. */
  @Configuration(proxyBeanMethods = false)
  @ComponentScan(
      basePackages = "com.polspeak.classroom",
      useDefaultFilters = false,
      includeFilters =
          @Filter(
              type = FilterType.ASSIGNABLE_TYPE,
              classes = {LearnerAccounts.class, LessonContent.class}))
  @ImportAutoConfiguration({
    ServiceAccountAutoConfiguration.class,
    LoadBalancerAutoConfiguration.class,
    BlockingLoadBalancerClientAutoConfiguration.class
  })
  static class Calls {

    @Bean
    Clock clock() {
      return Clock.systemUTC();
    }

    @Bean
    DiscoveryClient stubsAsRegistry(StubFinder stubs) {
      return new DiscoveryClient() {
        @Override
        public String description() {
          return "The started stubs";
        }

        @Override
        public List<ServiceInstance> getInstances(String service) {
          var address = stubs.findStubUrl(service);
          return address == null
              ? List.of()
              : List.of(
                  new DefaultServiceInstance(
                      service, service, address.getHost(), address.getPort(), false));
        }

        @Override
        public List<String> getServices() {
          return List.of("user-service", "content-service");
        }
      };
    }
  }
}
