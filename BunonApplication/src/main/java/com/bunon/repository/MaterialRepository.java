package com.bunon.repository;

import com.bunon.model.Material;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MaterialRepository extends JpaRepository<Material, Long> {
    List<Material> findAllByOrderByNameAsc();
    boolean existsByNameIgnoreCase(String name);
}
