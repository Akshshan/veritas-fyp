package com.veritas.repository;

import com.veritas.entity.ConsistencyResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConsistencyResultRepository extends JpaRepository<ConsistencyResult, Long> {
    List<ConsistencyResult> findByCaseId(Long caseId);
    Optional<ConsistencyResult> findByCaseIdAndSpeakerName(Long caseId, String speakerName);
    void deleteByCaseId(Long caseId);
}
