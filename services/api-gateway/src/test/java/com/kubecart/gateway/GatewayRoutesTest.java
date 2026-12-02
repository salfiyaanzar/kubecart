package com.kubecart.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;

@SpringBootTest(properties = {
        "USER_SERVICE_URL=http://user-service",
        "PRODUCT_SERVICE_URL=http://product-service",
        "ORDER_SERVICE_URL=http://order-service"
})
class GatewayRoutesTest {

    @Autowired
    private RouteLocator routeLocator;

    @Test
    void routesEachApiToItsService() {
        List<Route> routes = routeLocator.getRoutes().collectList().block();

        Map<String, String> targetHosts = routes.stream()
                .collect(Collectors.toMap(Route::getId, route -> route.getUri().getHost()));

        assertThat(targetHosts).containsExactlyInAnyOrderEntriesOf(Map.of(
                "users", "user-service",
                "products", "product-service",
                "orders", "order-service"));
    }
}
