package com.bunon.repository;

import com.bunon.model.Shipment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ShipmentRepository extends JpaRepository<Shipment, Long> {
    List<Shipment> findAllByOrderByIdDesc();
    Optional<Shipment> findBySubOrderId(Long subOrderId);
    boolean existsBySubOrderId(Long subOrderId);
    boolean existsByTrackingNumber(String trackingNumber);
    List<Shipment> findByStatusNot(String status);
    List<Shipment> findByCourierIdAndStatus(Long courierId, String status);
    long countByCourierIdAndStatusNot(Long courierId, String status);
    long countByStatusNot(String status);
}