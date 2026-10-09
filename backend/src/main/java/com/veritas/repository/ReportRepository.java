package com.veritas.repository;

import com.veritas.entity.Report;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReportRepository extends JpaRepository<Report, Long> {
    List<Report> findByCaseIdOrderByCreatedAtDesc(Long caseId);
    List<Report> findAllByOrderByCreatedAtDesc();
}
