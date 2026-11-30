package com.vdobrev.registrygateway.config;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestIdFilterTest {

    private final RequestIdFilter filter = new RequestIdFilter();
    private final AtomicReference<String> requestIdSeenByHandler = new AtomicReference<>();

    @Test
    void generatesRequestIdWhenHeaderIsMissing() throws Exception {
        var response = filter(new MockHttpServletRequest());

        assertThat(response.getHeader(RequestId.HEADER))
                .matches("[0-9a-f-]{36}")
                .isEqualTo(requestIdSeenByHandler.get());
    }

    @Test
    void reusesIncomingRequestId() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader(RequestId.HEADER, "client-trace-42");

        var response = filter(request);

        assertThat(response.getHeader(RequestId.HEADER)).isEqualTo("client-trace-42");
        assertThat(requestIdSeenByHandler).hasValue("client-trace-42");
    }

    @Test
    void replacesIncomingRequestIdThatIsUnsafeToLog() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader(RequestId.HEADER, "forged\nlog line");

        var response = filter(request);

        assertThat(response.getHeader(RequestId.HEADER)).matches("[0-9a-f-]{36}");
    }

    @Test
    void removesRequestIdFromMdcAfterRequest() throws Exception {
        filter(new MockHttpServletRequest());

        assertThat(MDC.get(RequestId.MDC_KEY)).isNull();
    }

    private MockHttpServletResponse filter(MockHttpServletRequest request) throws Exception {
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain(new HttpServlet() {
            @Override
            protected void service(HttpServletRequest req, HttpServletResponse resp) {
                requestIdSeenByHandler.set(MDC.get(RequestId.MDC_KEY));
            }
        });
        filter.doFilter(request, response, chain);
        return response;
    }
}
