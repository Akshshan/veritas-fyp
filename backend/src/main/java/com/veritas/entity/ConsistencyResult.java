package com.veritas.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "consistency_results")
public class ConsistencyResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "case_id", nullable = false)
    private Long caseId;

    @Column(name = "speaker_name", nullable = false)
    private String speakerName;

    @Column(name = "consistency_score", nullable = false)
    private Double consistencyScore; // 0 - 100

    @Column(name = "statement_count")
    private Integer statementCount;

    @Column(name = "changed_details_json", columnDefinition = "TEXT")
    private String changedDetailsJson;

    @Column(name = "new_facts_json", columnDefinition = "TEXT")
    private String newFactsJson;

    @Column(name = "omitted_facts_json", columnDefinition = "TEXT")
    private String omittedFactsJson;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public ConsistencyResult() {
    }

    public ConsistencyResult(Long caseId, String speakerName, Double consistencyScore, Integer statementCount, String changedDetailsJson, String newFactsJson, String omittedFactsJson) {
        this.caseId = caseId;
        this.speakerName = speakerName;
        this.consistencyScore = consistencyScore;
        this.statementCount = statementCount;
        this.changedDetailsJson = changedDetailsJson;
        this.newFactsJson = newFactsJson;
        this.omittedFactsJson = omittedFactsJson;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCaseId() {
        return caseId;
    }

    public void setCaseId(Long caseId) {
        this.caseId = caseId;
    }

    public String getSpeakerName() {
        return speakerName;
    }

    public void setSpeakerName(String speakerName) {
        this.speakerName = speakerName;
    }

    public Double getConsistencyScore() {
        return consistencyScore;
    }

    public void setConsistencyScore(Double consistencyScore) {
        this.consistencyScore = consistencyScore;
    }

    public Integer getStatementCount() {
        return statementCount;
    }

    public void setStatementCount(Integer statementCount) {
        this.statementCount = statementCount;
    }

    public String getChangedDetailsJson() {
        return changedDetailsJson;
    }

    public void setChangedDetailsJson(String changedDetailsJson) {
        this.changedDetailsJson = changedDetailsJson;
    }

    public String getNewFactsJson() {
        return newFactsJson;
    }

    public void setNewFactsJson(String newFactsJson) {
        this.newFactsJson = newFactsJson;
    }

    public String getOmittedFactsJson() {
        return omittedFactsJson;
    }

    public void setOmittedFactsJson(String omittedFactsJson) {
        this.omittedFactsJson = omittedFactsJson;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
