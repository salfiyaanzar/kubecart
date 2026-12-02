package com.kubecart.product.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ProductRepository extends JpaRepository<Product, Long> {

    // A single conditional UPDATE keeps concurrent reservations from overselling.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Product p
            set p.stock = p.stock - :quantity, p.version = p.version + 1
            where p.id = :id and p.stock >= :quantity
            """)
    int reserveStock(long id, int quantity);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Product p
            set p.stock = p.stock + :quantity, p.version = p.version + 1
            where p.id = :id
            """)
    int releaseStock(long id, int quantity);
}
