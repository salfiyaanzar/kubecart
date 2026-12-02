package com.kubecart.order.client;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.ImportHttpServices;

// Base URLs and timeouts for each group live under spring.http.serviceclient in application.yaml.
@Configuration(proxyBeanMethods = false)
@ImportHttpServices(group = "users", types = UserClient.class)
@ImportHttpServices(group = "products", types = ProductClient.class)
public class HttpClientConfig {
}
