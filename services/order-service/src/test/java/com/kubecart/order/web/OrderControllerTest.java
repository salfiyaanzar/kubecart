package com.kubecart.order.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kubecart.order.api.CreateOrderRequest;
import com.kubecart.order.api.OrderItemResponse;
import com.kubecart.order.api.OrderResponse;
import com.kubecart.order.service.DownstreamUnavailableException;
import com.kubecart.order.service.InsufficientStockException;
import com.kubecart.order.service.OrderNotFoundException;
import com.kubecart.order.service.OrderService;
import com.kubecart.order.service.UnknownUserException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.client.ResourceAccessException;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    private static final String ORDER_JSON = """
            {"userId": 1, "items": [{"productId": 10, "quantity": 2}]}
            """;

    private static final OrderResponse ORDER = new OrderResponse(
            5L,
            1L,
            List.of(new OrderItemResponse(10L, "Keyboard", new BigDecimal("49.90"), 2, new BigDecimal("99.80"))),
            new BigDecimal("99.80"),
            Instant.parse("2026-01-01T00:00:00Z"));

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private OrderService orderService;

    @Test
    void createReturnsCreatedWithLocation() {
        when(orderService.create(any(CreateOrderRequest.class))).thenReturn(ORDER);

        assertThat(mvc.post().uri("/api/orders").contentType(MediaType.APPLICATION_JSON).content(ORDER_JSON))
                .hasStatus(HttpStatus.CREATED)
                .hasHeader("Location", "http://localhost/api/orders/5")
                .bodyJson().extractingPath("$.total").isEqualTo(99.80);
    }

    @Test
    void createRejectsOrderWithoutItems() {
        assertThat(mvc.post().uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"userId": 1, "items": []}
                        """))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.errors.items").isNotNull();
        verify(orderService, never()).create(any());
    }

    @Test
    void createReturnsUnprocessableContentForUnknownUser() {
        when(orderService.create(any(CreateOrderRequest.class))).thenThrow(new UnknownUserException(1L));

        assertThat(mvc.post().uri("/api/orders").contentType(MediaType.APPLICATION_JSON).content(ORDER_JSON))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson().extractingPath("$.detail").isEqualTo("User 1 does not exist");
    }

    @Test
    void createReturnsConflictWhenStockIsInsufficient() {
        when(orderService.create(any(CreateOrderRequest.class))).thenThrow(new InsufficientStockException(10L, 2));

        assertThat(mvc.post().uri("/api/orders").contentType(MediaType.APPLICATION_JSON).content(ORDER_JSON))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson().extractingPath("$.title").isEqualTo("Insufficient stock");
    }

    @Test
    void createReturnsServiceUnavailableWhenDependencyIsDown() {
        when(orderService.create(any(CreateOrderRequest.class)))
                .thenThrow(new DownstreamUnavailableException("product-service", new ResourceAccessException("timeout")));

        assertThat(mvc.post().uri("/api/orders").contentType(MediaType.APPLICATION_JSON).content(ORDER_JSON))
                .hasStatus(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void getReturnsNotFoundForUnknownOrder() {
        when(orderService.get(9L)).thenThrow(new OrderNotFoundException(9L));

        assertThat(mvc.get().uri("/api/orders/9")).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void listFiltersByUser() {
        when(orderService.list(1L)).thenReturn(List.of(ORDER));

        assertThat(mvc.get().uri("/api/orders").param("userId", "1"))
                .hasStatusOk()
                .bodyJson().extractingPath("$[0].id").isEqualTo(5);
    }
}
