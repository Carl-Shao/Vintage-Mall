package cn.vintage.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

class InternalRouteFilterTest {
    private final InternalRouteFilter filter = new InternalRouteFilter();

    @Test
    void internalRequestStopsBeforeRouting() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/internal/users/1"));
        filter.filter(exchange, ignored -> fail("内部接口不应转发")).block();
        assertEquals(HttpStatus.NOT_FOUND, exchange.getResponse().getStatusCode());
    }

    @Test
    void publicRequestContinues() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/users/1"));
        filter.filter(exchange, forwarded -> {
            forwarded.getResponse().setStatusCode(HttpStatus.OK);
            return forwarded.getResponse().setComplete();
        }).block();
        assertEquals(HttpStatus.OK, exchange.getResponse().getStatusCode());
    }
}
