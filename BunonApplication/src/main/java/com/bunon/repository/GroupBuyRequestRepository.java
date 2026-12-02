package com.bunon.repository;

import com.bunon.model.GroupBuyRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface GroupBuyRequestRepository extends JpaRepository<GroupBuyRequest, Long> {
    List<GroupBuyRequest> findAllByOrderByCreatedOnDesc();
    boolean existsByMaterialIdAndStatusAndDeadlineGreaterThanEqual(Long materialId, String status, LocalDate today);
    long countByStatusAndDeadlineGreaterThanEqual(String status, LocalDate today);
}
