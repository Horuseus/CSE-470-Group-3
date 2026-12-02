package com.bunon.repository;

import com.bunon.model.CraftSeal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;
public interface CraftSealRepository extends JpaRepository<CraftSeal, Long> {
    Optional<CraftSeal> findFirstByProductIdAndStatus(Long productId, String status);
    Optional<CraftSeal> findFirstByWeaverIdAndStatus(Long weaverId, String status);
        // NEW (F17): a seal given to the weaver themself, not to one of their products
    Optional<CraftSeal> findFirstByWeaverIdAndProductIsNullAndStatus(Long weaverId, String status);
    List<CraftSeal> findAllByOrderByIdDesc();
}
