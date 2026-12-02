package com.bunon.repository;

import com.bunon.model.Dispute;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DisputeRepository extends JpaRepository<Dispute, Long> {
    List<Dispute> findByCustomerIdOrderByFiledOnDesc(Long customerId);
    List<Dispute> findAllByOrderByFiledOnDesc();
    long countByStatusNot(String status);
}