package com.kubecart.order.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateOrderRequest(
        @NotNull @Positive Long userId,
        @NotEmpty @Size(max = 50) List<@Valid @NotNull OrderLineRequest> items) {
}
