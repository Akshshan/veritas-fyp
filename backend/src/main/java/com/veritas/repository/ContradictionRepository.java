package com.veritas.repository;

import com.veritas.entity.Contradiction;
import com.veritas.entity.ContradictionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ContradictionRepository extends JpaRepository<Contradiction, Long> {
    List<Contradiction> findByCaseIdOrderByConfidenceScoreDesc(Long caseId);
    List<Contradiction> findByCaseIdAndClassification(Long caseId, ContradictionType classification);
    long countByCaseIdAndClassification(Long caseId, ContradictionType classification);
    void deleteByCaseId(Long caseId);
}
