package com.polspeak.ai.contract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.polspeak.ai.generation.domain.Excerpt;
import com.polspeak.ai.generation.domain.SimilarLessons;
import com.polspeak.ai.generation.domain.Topic;
import com.polspeak.ai.generation.domain.TopicSource;
import com.polspeak.ai.quality.domain.ExistingLessons;
import com.polspeak.common.web.ServiceAccountAutoConfiguration;
import com.polspeak.common.web.ServiceTokens;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import sh.stubborn.contract.stubrunner.StubFinder;
import sh.stubborn.contract.stubrunner.StubsMode;
import sh.stubborn.contract.stubrunner.spring.AutoConfigureStubRunner;

/** Calls content-service as its published contract describes it, with the generated client. */
@SpringBootTest(
    classes = ContentContractTest.Calls.class,
    webEnvironment = SpringBootTest.WebEnvironment.NONE,
    properties = {"polspeak.service-account.secret=unused", "eureka.client.enabled=false"})
@AutoConfigureStubRunner(ids = "com.polspeak:content-service", stubsMode = StubsMode.LOCAL)
class ContentContractTest {

  private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-000000000001");
  private static final UUID TOPIC = UUID.fromString("1c2d3e4f-5a6b-4c7d-8e9f-0a1b2c3d4e5f");
  private static final UUID UNKNOWN = UUID.fromString("ffffffff-ffff-4fff-8fff-ffffffffffff");

  @Autowired private TopicSource topics;
  @Autowired private SimilarLessons similar;
  @Autowired private ExistingLessons existing;

  @MockitoBean private ServiceTokens tokens;

  @BeforeEach
  void signIn() {
    when(tokens.bearer()).thenReturn("Bearer service");
  }

  @Test
  void readsATopic() {
    assertThat(topics.find(TOPIC, OWNER))
        .contains(new Topic("Past simple", "GRAMMAR", "Regular and irregular verbs"));
  }

  @Test
  void aTopicCanBeUnknown() {
    assertThat(topics.find(UNKNOWN, OWNER)).isEmpty();
  }

  @Test
  void readsSimilarLessons() {
    assertThat(similar.find(OWNER, "Past simple"))
        .containsExactly(new Excerpt("Past simple", "Last summer we travelled to the sea.", 1.5));
  }

  @Test
  void findsNearDuplicates() {
    assertThat(existing.nearDuplicate(OWNER, "Past simple"))
        .contains(new ExistingLessons.Duplicate("Past simple", 0.75));
  }

  /** Only the adapter and what it needs; the stubs take the place of the registry. */
  @Configuration(proxyBeanMethods = false)
  @ComponentScan(
      basePackages = "com.polspeak.ai",
      useDefaultFilters = false,
      includeFilters = {
        @Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = {TopicSource.class, SimilarLessons.class}),
        @Filter(type = FilterType.REGEX, pattern = ".*\\.ContentCalls")
      })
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
          return List.of("content-service");
        }
      };
    }
  }
}
