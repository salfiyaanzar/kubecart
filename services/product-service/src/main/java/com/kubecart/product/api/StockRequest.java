package com.kubecart.product.api;

import jakarta.validation.constraints.Positive;

public record StockRequest(@Positive int quantity) {
}
