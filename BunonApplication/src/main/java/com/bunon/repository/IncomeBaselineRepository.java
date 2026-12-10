package com.bunon.repository;

import com.bunon.model.IncomeBaseline;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface IncomeBaselineRepository extends JpaRepository<IncomeBaseline, Long> {
    Optional<IncomeBaseline> findByDistrictIgnoreCase(String district);
    List<IncomeBaseline> findAllByOrderByDistrictAsc();
}