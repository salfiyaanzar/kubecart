package com.kubecart.product.service;

import com.kubecart.product.api.CreateProductRequest;
import com.kubecart.product.api.ProductResponse;
import com.kubecart.product.api.UpdateProductRequest;
import com.kubecart.product.domain.Product;
import com.kubecart.product.domain.ProductRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        Product product = new Product(request.name().trim(), request.description(), request.price(), request.stock());
        return ProductResponse.from(products.save(product));
    }

    public ProductResponse get(long id) {
        return ProductResponse.from(find(id));
    }

    public List<ProductResponse> list() {
        return products.findAll(Sort.by("id")).stream()
                .map(ProductResponse::from)
                .toList();
    }

    @Transactional
    public ProductResponse update(long id, UpdateProductRequest request) {
        Product product = find(id);
        product.update(request.name().trim(), request.description(), request.price());
        return ProductResponse.from(product);
    }

    @Transactional
    public void delete(long id) {
        products.delete(find(id));
    }

    @Transactional
    public ProductResponse setStock(long id, int quantity) {
        Product product = find(id);
        product.setStock(quantity);
        return ProductResponse.from(product);
    }

    @Transactional
    public ProductResponse reserveStock(long id, int quantity) {
        if (products.reserveStock(id, quantity) == 0) {
            throw new InsufficientStockException(id, quantity, find(id).getStock());
        }
        return get(id);
    }

    @Transactional
    public ProductResponse releaseStock(long id, int quantity) {
        if (products.releaseStock(id, quantity) == 0) {
            throw new ProductNotFoundException(id);
        }
        return get(id);
    }

    private Product find(long id) {
        return products.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }
}
