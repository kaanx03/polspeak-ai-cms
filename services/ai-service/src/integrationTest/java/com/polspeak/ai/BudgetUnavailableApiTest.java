package com.polspeak.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import com.polspeak.ai.budget.domain.BudgetUnavailableException;
import com.polspeak.ai.budget.domain.TokenBuckets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class BudgetUnavailableApiTest extends AbstractApiTest {

  @MockitoBean private TokenBuckets buckets;

  @Test
  void withoutRedisNothingIsGenerated() {
    when(buckets.waitFor(any(), anyLong(), any()))
        .thenThrow(new BudgetUnavailableException(new IllegalStateException()));
    var request =
        Map.of(
            "level",
            "B1",
            "topic_id",
            UUID.randomUUID(),
            "length",
            "SHORT",
            "module_types",
            List.of("text"));

    assertThat(send(HttpMethod.POST, "/api/v1/ai/generations", teacher(), request)).hasStatus(503);
    assertThat(publisher.events).isEmpty();
  }
}
