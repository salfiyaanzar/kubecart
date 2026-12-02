package com.kubecart.order.service;

import com.kubecart.order.api.CreateOrderRequest;
import com.kubecart.order.api.OrderLineRequest;
import com.kubecart.order.api.OrderResponse;
import com.kubecart.order.client.ProductClient;
import com.kubecart.order.client.ProductResponse;
import com.kubecart.order.client.StockRequest;
import com.kubecart.order.client.UserClient;
import com.kubecart.order.domain.Order;
import com.kubecart.order.domain.OrderItem;
import com.kubecart.order.domain.OrderRepository;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orders;
    private final UserClient userClient;
    private final ProductClient productClient;

    public OrderService(OrderRepository orders, UserClient userClient, ProductClient productClient) {
        this.orders = orders;
        this.userClient = userClient;
        this.productClient = productClient;
    }

    // Deliberately not transactional: a transaction here would hold a database connection across remote calls.
    public OrderResponse create(CreateOrderRequest request) {
        requireUser(request.userId());
        List<OrderItem> reserved = new ArrayList<>();
        try {
            for (OrderLineRequest line : request.items()) {
                reserved.add(reserve(line.productId(), line.quantity()));
            }
            Order order = orders.save(new Order(request.userId(), reserved));
            log.info("Created order {} for user {} with {} items", order.getId(), order.getUserId(), reserved.size());
            return OrderResponse.from(order);
        } catch (RuntimeException ex) {
            reserved.forEach(this::release);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public OrderResponse get(long id) {
        return orders.findWithItemsById(id)
                .map(OrderResponse::from)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> list(Long userId) {
        Sort byId = Sort.by("id");
        List<Order> result = userId == null ? orders.findAll(byId) : orders.findByUserId(userId, byId);
        return result.stream().map(OrderResponse::from).toList();
    }

    private void requireUser(long userId) {
        try {
            userClient.getUser(userId);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new UnknownUserException(userId);
        } catch (RestClientException ex) {
            throw new DownstreamUnavailableException("user-service", ex);
        }
    }

    private OrderItem reserve(long productId, int quantity) {
        try {
            ProductResponse product = productClient.reserveStock(productId, new StockRequest(quantity));
            return new OrderItem(product.id(), product.name(), product.price(), quantity);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new UnknownProductException(productId);
        } catch (HttpClientErrorException.Conflict ex) {
            throw new InsufficientStockException(productId, quantity);
        } catch (RestClientException ex) {
            throw new DownstreamUnavailableException("product-service", ex);
        }
    }

    private void release(OrderItem item) {
        try {
            productClient.releaseStock(item.getProductId(), new StockRequest(item.getQuantity()));
        } catch (RestClientException ex) {
            log.warn("Could not release {} units of product {}", item.getQuantity(), item.getProductId(), ex);
        }
    }
}
