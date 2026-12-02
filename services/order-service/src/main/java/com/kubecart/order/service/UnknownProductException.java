package com.kubecart.order.service;

public class UnknownProductException extends RuntimeException {

    public UnknownProductException(long productId) {
        super("Product %d does not exist".formatted(productId));
    }
}
