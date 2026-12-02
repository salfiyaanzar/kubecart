package com.kubecart.product.api;

import jakarta.validation.constraints.PositiveOrZero;

public record StockLevelRequest(@PositiveOrZero int quantity) {
}
