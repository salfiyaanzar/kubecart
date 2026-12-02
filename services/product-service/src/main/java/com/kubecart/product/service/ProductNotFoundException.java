package com.kubecart.product.service;

public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(long id) {
        super("Product %d does not exist".formatted(id));
    }
}
