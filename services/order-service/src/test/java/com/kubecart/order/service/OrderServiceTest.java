package com.kubecart.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kubecart.order.api.CreateOrderRequest;
import com.kubecart.order.api.OrderLineRequest;
import com.kubecart.order.api.OrderResponse;
import com.kubecart.order.client.ProductClient;
import com.kubecart.order.client.ProductResponse;
import com.kubecart.order.client.StockRequest;
import com.kubecart.order.client.UserClient;
import com.kubecart.order.client.UserResponse;
import com.kubecart.order.domain.Order;
import com.kubecart.order.domain.OrderRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final UserResponse ADA = new UserResponse(1L, "ada@example.com", "Ada");

    @Mock
    private OrderRepository orders;

    @Mock
    private UserClient userClient;

    @Mock
    private ProductClient productClient;

    @InjectMocks
    private OrderService orderService;

    @Test
    void createReservesStockAndSavesOrderWithSnapshotPrices() {
        when(userClient.getUser(1L)).thenReturn(ADA);
        when(productClient.reserveStock(10L, new StockRequest(2)))
                .thenReturn(new ProductResponse(10L, "Keyboard", new BigDecimal("49.90"), 8));
        when(productClient.reserveStock(11L, new StockRequest(1)))
                .thenReturn(new ProductResponse(11L, "Mouse", new BigDecimal("19.90"), 4));
        when(orders.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse order = orderService.create(request(1L, line(10L, 2), line(11L, 1)));

        assertThat(order.userId()).isEqualTo(1L);
        assertThat(order.items()).extracting("productName").containsExactly("Keyboard", "Mouse");
        assertThat(order.total()).isEqualByComparingTo("119.70");
    }

    @Test
    void createRejectsUnknownUserWithoutTouchingStock() {
        when(userClient.getUser(7L)).thenThrow(clientError(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> orderService.create(request(7L, line(10L, 1))))
                .isInstanceOf(UnknownUserException.class)
                .hasMessage("User 7 does not exist");
        verifyNoInteractions(productClient, orders);
    }

    @Test
    void createReleasesEarlierReservationsWhenStockRunsOut() {
        when(userClient.getUser(1L)).thenReturn(ADA);
        when(productClient.reserveStock(10L, new StockRequest(2)))
                .thenReturn(new ProductResponse(10L, "Keyboard", new BigDecimal("49.90"), 8));
        when(productClient.reserveStock(11L, new StockRequest(5))).thenThrow(clientError(HttpStatus.CONFLICT));

        assertThatThrownBy(() -> orderService.create(request(1L, line(10L, 2), line(11L, 5))))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("product 11");
        verify(productClient).releaseStock(10L, new StockRequest(2));
        verify(orders, never()).save(any());
    }

    @Test
    void createRejectsUnknownProduct() {
        when(userClient.getUser(1L)).thenReturn(ADA);
        when(productClient.reserveStock(99L, new StockRequest(1))).thenThrow(clientError(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> orderService.create(request(1L, line(99L, 1))))
                .isInstanceOf(UnknownProductException.class);
    }

    @Test
    void createReportsUnavailableUserService() {
        when(userClient.getUser(1L)).thenThrow(new ResourceAccessException("Read timed out"));

        assertThatThrownBy(() -> orderService.create(request(1L, line(10L, 1))))
                .isInstanceOf(DownstreamUnavailableException.class)
                .hasMessageStartingWith("user-service");
    }

    @Test
    void getThrowsWhenOrderIsMissing() {
        when(orders.findWithItemsById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.get(5L)).isInstanceOf(OrderNotFoundException.class);
    }

    private static CreateOrderRequest request(long userId, OrderLineRequest... lines) {
        return new CreateOrderRequest(userId, List.of(lines));
    }

    private static OrderLineRequest line(long productId, int quantity) {
        return new OrderLineRequest(productId, quantity);
    }

    private static HttpClientErrorException clientError(HttpStatus status) {
        return HttpClientErrorException.create(status, status.getReasonPhrase(), HttpHeaders.EMPTY, new byte[0], null);
    }
}
