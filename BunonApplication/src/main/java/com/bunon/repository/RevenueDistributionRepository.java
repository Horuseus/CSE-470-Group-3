package com.bunon.repository;

import com.bunon.model.RevenueDistribution;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RevenueDistributionRepository extends JpaRepository<RevenueDistribution, Long> {
    List<RevenueDistribution> findAllByOrderByCreatedOnDescIdDesc();
}
