package com.polspeak.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestIdFilterTest {

  private final RequestIdFilter filter = new RequestIdFilter();
  private final MockHttpServletRequest request = new MockHttpServletRequest();
  private final MockHttpServletResponse response = new MockHttpServletResponse();

  @Test
  void keepsTheIdOfTheCallerAndLogsIt() throws Exception {
    request.addHeader(RequestIdFilter.HEADER, "abc-12345");
    var logged = new AtomicReference<String>();

    filter.doFilter(request, response, (_, _) -> logged.set(MDC.get(RequestIdFilter.MDC_KEY)));

    assertThat(logged).hasValue("abc-12345");
    assertThat(response.getHeader(RequestIdFilter.HEADER)).isEqualTo("abc-12345");
    assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isNull();
  }

  @Test
  void createsAnIdWhenNoneWasSent() throws Exception {
    filter.doFilter(request, response, (_, _) -> {});

    assertThat(response.getHeader(RequestIdFilter.HEADER)).hasSize(36);
  }

  @ParameterizedTest
  @ValueSource(strings = {"short", "line\nbreak-in-log", "<script>alert(1)</script>"})
  void replacesAnUnsafeId(String unsafe) throws Exception {
    request.addHeader(RequestIdFilter.HEADER, unsafe);

    filter.doFilter(request, response, (_, _) -> {});

    assertThat(response.getHeader(RequestIdFilter.HEADER)).isNotEqualTo(unsafe).hasSize(36);
  }
}
