package com.kubecart.order.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = "items")
    Optional<Order> findWithItemsById(long id);

    @Override
    @EntityGraph(attributePaths = "items")
    List<Order> findAll(Sort sort);

    @EntityGraph(attributePaths = "items")
    List<Order> findByUserId(long userId, Sort sort);
}
