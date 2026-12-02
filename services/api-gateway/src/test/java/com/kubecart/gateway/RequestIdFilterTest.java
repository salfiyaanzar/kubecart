package com.kubecart.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

class RequestIdFilterTest {

    private final RequestIdFilter filter = new RequestIdFilter();
    private final AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
    private final GatewayFilterChain chain = exchange -> {
        forwarded.set(exchange);
        return Mono.empty();
    };

    @Test
    void generatesRequestIdWhenMissing() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/users").build());

        filter.filter(exchange, chain).block();

        String forwardedId = forwardedHeader();
        assertThat(forwardedId).hasSize(36);
        assertThat(exchange.getResponse().getHeaders().getFirst(RequestIdFilter.HEADER)).isEqualTo(forwardedId);
    }

    @Test
    void keepsValidIncomingRequestId() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/users").header(RequestIdFilter.HEADER, "abc-123").build());

        filter.filter(exchange, chain).block();

        assertThat(forwardedHeader()).isEqualTo("abc-123");
    }

    @Test
    void replacesMalformedIncomingRequestId() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/users").header(RequestIdFilter.HEADER, "bad id\r\ninjected").build());

        filter.filter(exchange, chain).block();

        assertThat(forwardedHeader()).isNotEqualTo("bad id\r\ninjected").hasSize(36);
    }

    private String forwardedHeader() {
        return forwarded.get().getRequest().getHeaders().getFirst(RequestIdFilter.HEADER);
    }
}
