package com.veritas.repository;

import com.veritas.entity.Case;
import com.veritas.entity.CaseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CaseRepository extends JpaRepository<Case, Long> {
    Optional<Case> findByCaseNumber(String caseNumber);
    boolean existsByCaseNumber(String caseNumber);
    List<Case> findByLeadInvestigatorId(Long leadInvestigatorId);
    Page<Case> findByStatus(CaseStatus status, Pageable pageable);
    Page<Case> findByTitleContainingIgnoreCaseOrCaseNumberContainingIgnoreCase(String title, String caseNumber, Pageable pageable);
    long countByStatus(CaseStatus status);
}
