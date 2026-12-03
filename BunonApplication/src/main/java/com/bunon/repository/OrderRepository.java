package com.bunon.repository;

import com.bunon.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByCustomerIdOrderByPlacedOnDesc(Long customerId);
    long countByCustomerId(Long customerId);
}
