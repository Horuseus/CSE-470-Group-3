package com.bunon.repository;

import com.bunon.model.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {
    List<LedgerEntry> findAllByOrderByEntryDateDescIdDesc();
    List<LedgerEntry> findByDistributionIsNull();
    List<LedgerEntry> findByType(String type);
}
