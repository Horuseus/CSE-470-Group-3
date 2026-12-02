package com.bunon.repository;

import com.bunon.model.VerificationApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface VerificationApplicationRepository extends JpaRepository<VerificationApplication, Long> {
    List<VerificationApplication> findByStatusOrderBySubmittedOnAsc(String status);
    List<VerificationApplication> findAllByOrderBySubmittedOnDesc();
    List<VerificationApplication> findByWeaverIdOrderBySubmittedOnDesc(Long weaverId);
    boolean existsByNidNumberAndStatus(String nidNumber, String status);
    long countByStatus(String status);
}