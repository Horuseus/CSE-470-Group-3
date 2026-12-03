package com.bunon.repository;

import com.bunon.model.Quote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuoteRepository extends JpaRepository<Quote, Long> {
    Optional<Quote> findByRequestIdAndWeaverId(Long requestId, Long weaverId);
    List<Quote> findByWeaverIdOrderBySentOnDesc(Long weaverId);
}
