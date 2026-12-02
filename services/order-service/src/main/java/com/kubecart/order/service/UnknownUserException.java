package com.kubecart.order.service;

public class UnknownUserException extends RuntimeException {

    public UnknownUserException(long userId) {
        super("User %d does not exist".formatted(userId));
    }
}
