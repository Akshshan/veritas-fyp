package com.veritas.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "contradictions")
public class Contradiction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "case_id", nullable = false)
    private Long caseId;

    @Column(name = "source_statement_id")
    private Long sourceStatementId;

    @Column(name = "target_statement_id")
    private Long targetStatementId;

    @Column(name = "source_sentence", columnDefinition = "TEXT", nullable = false)
    private String sourceSentence;

    @Column(name = "target_sentence", columnDefinition = "TEXT", nullable = false)
    private String targetSentence;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ContradictionType classification;

    @Column(name = "confidence_score", nullable = false)
    private Double confidenceScore;

    @Column(name = "conflicting_terms", columnDefinition = "TEXT")
    private String conflictingTerms;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    @Column(name = "engine_used", nullable = false)
    private String engineUsed; // "mDeBERTa-NLI" or "Deterministic-Rules"

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Contradiction() {
    }

    public Contradiction(Long caseId, Long sourceStatementId, Long targetStatementId, String sourceSentence, String targetSentence, ContradictionType classification, Double confidenceScore, String conflictingTerms, String explanation, String engineUsed) {
        this.caseId = caseId;
        this.sourceStatementId = sourceStatementId;
        this.targetStatementId = targetStatementId;
        this.sourceSentence = sourceSentence;
        this.targetSentence = targetSentence;
        this.classification = classification;
        this.confidenceScore = confidenceScore;
        this.conflictingTerms = conflictingTerms;
        this.explanation = explanation;
        this.engineUsed = engineUsed;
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

    public Long getSourceStatementId() {
        return sourceStatementId;
    }

    public void setSourceStatementId(Long sourceStatementId) {
        this.sourceStatementId = sourceStatementId;
    }

    public Long getTargetStatementId() {
        return targetStatementId;
    }

    public void setTargetStatementId(Long targetStatementId) {
        this.targetStatementId = targetStatementId;
    }

    public String getSourceSentence() {
        return sourceSentence;
    }

    public void setSourceSentence(String sourceSentence) {
        this.sourceSentence = sourceSentence;
    }

    public String getTargetSentence() {
        return targetSentence;
    }

    public void setTargetSentence(String targetSentence) {
        this.targetSentence = targetSentence;
    }

    public ContradictionType getClassification() {
        return classification;
    }

    public void setClassification(ContradictionType classification) {
        this.classification = classification;
    }

    public Double getConfidenceScore() {
        return confidenceScore;
    }

    public void setConfidenceScore(Double confidenceScore) {
        this.confidenceScore = confidenceScore;
    }

    public String getConflictingTerms() {
        return conflictingTerms;
    }

    public void setConflictingTerms(String conflictingTerms) {
        this.conflictingTerms = conflictingTerms;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public String getEngineUsed() {
        return engineUsed;
    }

    public void setEngineUsed(String engineUsed) {
        this.engineUsed = engineUsed;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
