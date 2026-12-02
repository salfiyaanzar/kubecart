package com.kubecart.order.service;

public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(long productId, int requested) {
        super("Not enough stock for product %d, %d requested".formatted(productId, requested));
    }
}
