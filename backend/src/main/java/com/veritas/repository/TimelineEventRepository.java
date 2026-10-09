package com.veritas.repository;

import com.veritas.entity.TimelineEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TimelineEventRepository extends JpaRepository<TimelineEvent, Long> {
    List<TimelineEvent> findByCaseIdOrderByNormalizedTimeAscCreatedAtAsc(Long caseId);
    void deleteByCaseId(Long caseId);
}
