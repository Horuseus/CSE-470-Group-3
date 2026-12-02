package com.bunon.repository;

import com.bunon.model.MaterialPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MaterialPriceRepository extends JpaRepository<MaterialPrice, Long> {
    List<MaterialPrice> findByMaterialIdOrderByRecordedOnDescIdDesc(Long materialId);   // newest first
}
