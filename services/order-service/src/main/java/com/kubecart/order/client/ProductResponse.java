package com.kubecart.order.client;

import java.math.BigDecimal;

public record ProductResponse(long id, String name, BigDecimal price, int stock) {
}
