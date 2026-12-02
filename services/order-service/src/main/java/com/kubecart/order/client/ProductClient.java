package com.kubecart.order.client;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

@HttpExchange("/api/products")
public interface ProductClient {

    @PostExchange("/{id}/stock/reserve")
    ProductResponse reserveStock(@PathVariable long id, @RequestBody StockRequest request);

    @PostExchange("/{id}/stock/release")
    ProductResponse releaseStock(@PathVariable long id, @RequestBody StockRequest request);
}
