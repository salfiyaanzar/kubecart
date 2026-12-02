package com.kubecart.product.web;

import com.kubecart.product.api.CreateProductRequest;
import com.kubecart.product.api.ProductResponse;
import com.kubecart.product.api.StockLevelRequest;
import com.kubecart.product.api.StockRequest;
import com.kubecart.product.api.UpdateProductRequest;
import com.kubecart.product.service.ProductService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
        ProductResponse product = productService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(product.id())
                .toUri();
        return ResponseEntity.created(location).body(product);
    }

    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable long id) {
        return productService.get(id);
    }

    @GetMapping
    public List<ProductResponse> list() {
        return productService.list();
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable long id, @Valid @RequestBody UpdateProductRequest request) {
        return productService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        productService.delete(id);
    }

    @PutMapping("/{id}/stock")
    public ProductResponse setStock(@PathVariable long id, @Valid @RequestBody StockLevelRequest request) {
        return productService.setStock(id, request.quantity());
    }

    @PostMapping("/{id}/stock/reserve")
    public ProductResponse reserveStock(@PathVariable long id, @Valid @RequestBody StockRequest request) {
        return productService.reserveStock(id, request.quantity());
    }

    @PostMapping("/{id}/stock/release")
    public ProductResponse releaseStock(@PathVariable long id, @Valid @RequestBody StockRequest request) {
        return productService.releaseStock(id, request.quantity());
    }
}
