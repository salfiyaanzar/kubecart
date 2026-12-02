package com.kubecart.order.service;

public class DownstreamUnavailableException extends RuntimeException {

    public DownstreamUnavailableException(String service, Throwable cause) {
        super("%s is unavailable, try again later".formatted(service), cause);
    }
}
