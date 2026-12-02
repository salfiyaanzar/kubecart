package com.kubecart.product.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kubecart.product.api.CreateProductRequest;
import com.kubecart.product.api.ProductResponse;
import com.kubecart.product.service.InsufficientStockException;
import com.kubecart.product.service.ProductNotFoundException;
import com.kubecart.product.service.ProductService;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    private static final ProductResponse KEYBOARD = new ProductResponse(
            1L, "Keyboard", "Mechanical", new BigDecimal("49.90"), 10, Instant.parse("2026-01-01T00:00:00Z"));

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private ProductService productService;

    @Test
    void createReturnsCreatedWithLocation() {
        when(productService.create(any(CreateProductRequest.class))).thenReturn(KEYBOARD);

        assertThat(mvc.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "Keyboard", "description": "Mechanical", "price": 49.90, "stock": 10}
                        """))
                .hasStatus(HttpStatus.CREATED)
                .hasHeader("Location", "http://localhost/api/products/1")
                .bodyJson().extractingPath("$.stock").isEqualTo(10);
    }

    @Test
    void createRejectsNonPositivePrice() {
        assertThat(mvc.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "Keyboard", "price": 0, "stock": 10}
                        """))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.errors.price").isNotNull();
        verify(productService, never()).create(any());
    }

    @Test
    void getReturnsNotFoundForUnknownProduct() {
        when(productService.get(9L)).thenThrow(new ProductNotFoundException(9L));

        assertThat(mvc.get().uri("/api/products/9"))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.detail").isEqualTo("Product 9 does not exist");
    }

    @Test
    void reserveStockReturnsConflictWhenStockIsInsufficient() {
        when(productService.reserveStock(1L, 5)).thenThrow(new InsufficientStockException(1L, 5, 2));

        assertThat(mvc.post().uri("/api/products/1/stock/reserve")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"quantity": 5}
                        """))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson().extractingPath("$.available").isEqualTo(2);
    }

    @Test
    void reserveStockRejectsZeroQuantity() {
        assertThat(mvc.post().uri("/api/products/1/stock/reserve")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"quantity": 0}
                        """))
                .hasStatus(HttpStatus.BAD_REQUEST);
        verify(productService, never()).reserveStock(anyLong(), anyInt());
    }

    @Test
    void deleteReturnsNoContent() {
        assertThat(mvc.delete().uri("/api/products/1")).hasStatus(HttpStatus.NO_CONTENT);
        verify(productService).delete(1L);
    }
}
