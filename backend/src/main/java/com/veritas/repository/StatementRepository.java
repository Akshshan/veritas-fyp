package com.veritas.repository;

import com.veritas.entity.Statement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StatementRepository extends JpaRepository<Statement, Long> {
    List<Statement> findByCaseIdOrderByCreatedAtAsc(Long caseId);
    List<Statement> findByCaseIdAndSpeakerName(Long caseId, String speakerName);
    long countByCaseId(Long caseId);
    void deleteByCaseId(Long caseId);
}
