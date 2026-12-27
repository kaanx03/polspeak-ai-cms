package com.polspeak.common.telemetry;

import io.micrometer.observation.ObservationPredicate;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** What Spring Boot does not set up for traces and logs by itself. */
@AutoConfiguration
public class TelemetryAutoConfiguration {

  private static final String ACTUATOR = "/actuator";

  /** Sends the log lines too, each with the trace and the request id it belongs to. */
  @Bean
  @ConditionalOnProperty(name = "management.logging.export.enabled", havingValue = "true")
  InitializingBean logExport(OpenTelemetry openTelemetry) {
    return () -> {
      var root = (ch.qos.logback.classic.Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
      var appender = new OpenTelemetryAppender();
      appender.setContext(root.getLoggerContext());
      appender.setMdcAttributesIncluded("*"); // the request id
      appender.setOpenTelemetry(openTelemetry);
      appender.start();
      root.addAppender(appender);
    };
  }

  /** Health checks arrive every few seconds and would fill the traces. */
  @Configuration(proxyBeanMethods = false)
  @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
  static class ServletHealthChecks {

    @Bean
    ObservationPredicate noHealthCheckObservations() {
      return (_, context) ->
          !(context
                  instanceof
                  org.springframework.http.server.observation.ServerRequestObservationContext
                      request
              && request.getCarrier().getRequestURI().startsWith(ACTUATOR));
    }
  }

  @Configuration(proxyBeanMethods = false)
  @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
  static class ReactiveHealthChecks {

    @Bean
    ObservationPredicate noHealthCheckObservations() {
      return (_, context) ->
          !(context
                  instanceof
                  org.springframework.http.server.reactive.observation
                          .ServerRequestObservationContext
                      request
              && request.getCarrier().getURI().getPath().startsWith(ACTUATOR));
    }
  }
}
