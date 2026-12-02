package com.kubecart.user.service;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(long id) {
        super("User %d does not exist".formatted(id));
    }
}
