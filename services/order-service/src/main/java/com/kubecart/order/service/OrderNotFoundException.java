package com.kubecart.order.service;

public class OrderNotFoundException extends RuntimeException {

    public OrderNotFoundException(long id) {
        super("Order %d does not exist".formatted(id));
    }
}
