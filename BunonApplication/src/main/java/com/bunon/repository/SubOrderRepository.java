package com.bunon.repository;

import com.bunon.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

/**
 * JpaRepository gives us save(), findById(), findAll(), delete()... for free.
 * Method names like findByWeaverId are turned into SQL automatically by Spring.
 */
public interface SubOrderRepository extends JpaRepository<SubOrder, Long> {
    List<SubOrder> findByWeaverIdOrderByIdDesc(Long weaverId);
    long countByWeaverIdAndStatusNot(Long weaverId, String status);
    
    // F18 / F19: customer orders (not manual loom jobs) in a given status
    List<SubOrder> findByStatusAndOrderIsNotNull(String status);
}
