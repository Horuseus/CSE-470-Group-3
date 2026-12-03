package com.bunon.repository;

import com.bunon.model.CustomRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CustomRequestRepository extends JpaRepository<CustomRequest, Long> {
    List<CustomRequest> findByCustomerIdOrderByCreatedOnDesc(Long customerId);
    List<CustomRequest> findByStatusOrderByRequiredByAsc(String status);
    long countByCustomerId(Long customerId);
}
