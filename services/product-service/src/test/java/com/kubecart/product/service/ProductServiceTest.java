package com.kubecart.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kubecart.product.api.CreateProductRequest;
import com.kubecart.product.api.ProductResponse;
import com.kubecart.product.api.UpdateProductRequest;
import com.kubecart.product.domain.Product;
import com.kubecart.product.domain.ProductRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository products;

    @InjectMocks
    private ProductService productService;

    @Test
    void createSavesProduct() {
        when(products.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = productService.create(
                new CreateProductRequest(" Keyboard ", "Mechanical", new BigDecimal("49.90"), 10));

        assertThat(response.name()).isEqualTo("Keyboard");
        assertThat(response.price()).isEqualByComparingTo("49.90");
        assertThat(response.stock()).isEqualTo(10);
    }

    @Test
    void updateChangesProductDetails() {
        Product product = keyboard(10);
        when(products.findById(1L)).thenReturn(Optional.of(product));

        ProductResponse response = productService.update(
                1L, new UpdateProductRequest("Keyboard v2", "Wireless", new BigDecimal("59.90")));

        assertThat(response.name()).isEqualTo("Keyboard v2");
        assertThat(response.price()).isEqualByComparingTo("59.90");
    }

    @Test
    void deleteRemovesExistingProduct() {
        Product product = keyboard(10);
        when(products.findById(1L)).thenReturn(Optional.of(product));

        productService.delete(1L);

        verify(products).delete(product);
    }

    @Test
    void deleteFailsForUnknownProduct() {
        when(products.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.delete(9L)).isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void setStockOverwritesStockLevel() {
        when(products.findById(1L)).thenReturn(Optional.of(keyboard(10)));

        assertThat(productService.setStock(1L, 3).stock()).isEqualTo(3);
    }

    @Test
    void reserveStockReturnsRemainingStock() {
        when(products.reserveStock(1L, 2)).thenReturn(1);
        when(products.findById(1L)).thenReturn(Optional.of(keyboard(8)));

        assertThat(productService.reserveStock(1L, 2).stock()).isEqualTo(8);
    }

    @Test
    void reserveStockFailsWhenStockIsInsufficient() {
        when(products.reserveStock(1L, 5)).thenReturn(0);
        when(products.findById(1L)).thenReturn(Optional.of(keyboard(2)));

        assertThatThrownBy(() -> productService.reserveStock(1L, 5))
                .isInstanceOfSatisfying(InsufficientStockException.class, ex -> {
                    assertThat(ex.getRequested()).isEqualTo(5);
                    assertThat(ex.getAvailable()).isEqualTo(2);
                });
    }

    @Test
    void reserveStockFailsForUnknownProduct() {
        when(products.reserveStock(9L, 1)).thenReturn(0);
        when(products.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.reserveStock(9L, 1)).isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void releaseStockFailsForUnknownProduct() {
        when(products.releaseStock(9L, 1)).thenReturn(0);

        assertThatThrownBy(() -> productService.releaseStock(9L, 1)).isInstanceOf(ProductNotFoundException.class);
    }

    private static Product keyboard(int stock) {
        return new Product("Keyboard", "Mechanical", new BigDecimal("49.90"), stock);
    }
}
