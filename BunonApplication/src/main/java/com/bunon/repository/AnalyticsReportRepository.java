package com.bunon.repository;

import com.bunon.model.AnalyticsReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AnalyticsReportRepository extends JpaRepository<AnalyticsReport, Long> {
    List<AnalyticsReport> findAllByOrderByIdDesc();
}