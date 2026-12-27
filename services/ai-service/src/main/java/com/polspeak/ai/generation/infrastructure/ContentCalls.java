package com.polspeak.ai.generation.infrastructure;

import com.polspeak.ai.client.content.InternalApi;
import com.polspeak.ai.generation.domain.ContentUnavailableException;
import com.polspeak.common.web.ServiceCalls;
import com.polspeak.common.web.ServiceUnavailableException;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

/** Calls content-service with the client generated from its API description. */
@Component
class ContentCalls {

  private final ServiceCalls calls;

  ContentCalls(ServiceCalls calls) {
    this.calls = calls;
  }

  /** The answer, or nothing if content-service says that it does not exist. */
  <T> Optional<T> ask(Function<InternalApi, ResponseEntity<T>> question) {
    try {
      return Optional.of(
          calls.callRepeatably(
              "content-service",
              client -> {
                var named = client.mutate().baseUrl("http://content-service").build();
                var api =
                    HttpServiceProxyFactory.builderFor(RestClientAdapter.create(named))
                        .build()
                        .createClient(InternalApi.class);
                return Objects.requireNonNull(question.apply(api).getBody());
              }));
    } catch (HttpClientErrorException.NotFound e) {
      return Optional.empty();
    } catch (HttpClientErrorException | ServiceUnavailableException e) {
      throw new ContentUnavailableException(e);
    }
  }
}
