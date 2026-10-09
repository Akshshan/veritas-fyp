package com.veritas.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "statements")
public class Statement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "case_id", nullable = false)
    private Long caseId;

    @NotBlank(message = "Speaker name is required")
    @Column(name = "speaker_name", nullable = false)
    private String speakerName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SpeakerRole role;

    @Column(name = "statement_date")
    private LocalDate statementDate;

    @Column(name = "statement_time")
    private LocalTime statementTime;

    @Column(nullable = false)
    private String language = "en"; // "en" or "ta"

    @Column(name = "original_text", columnDefinition = "TEXT", nullable = false)
    private String originalText;

    @Column(name = "translated_text", columnDefinition = "TEXT")
    private String translatedText;

    @Column(name = "translation_confidence")
    private Double translationConfidence;

    @Column(name = "word_count")
    private Integer wordCount;

    @Column(name = "created_by_id")
    private Long createdById;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public Statement() {
    }

    public Statement(Long caseId, String speakerName, SpeakerRole role, LocalDate statementDate, LocalTime statementTime, String language, String originalText, String translatedText, Double translationConfidence, Integer wordCount, Long createdById) {
        this.caseId = caseId;
        this.speakerName = speakerName;
        this.role = role;
        this.statementDate = statementDate;
        this.statementTime = statementTime;
        this.language = language != null ? language : "en";
        this.originalText = originalText;
        this.translatedText = translatedText;
        this.translationConfidence = translationConfidence;
        this.wordCount = wordCount != null ? wordCount : 0;
        this.createdById = createdById;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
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

    public SpeakerRole getRole() {
        return role;
    }

    public void setRole(SpeakerRole role) {
        this.role = role;
    }

    public LocalDate getStatementDate() {
        return statementDate;
    }

    public void setStatementDate(LocalDate statementDate) {
        this.statementDate = statementDate;
    }

    public LocalTime getStatementTime() {
        return statementTime;
    }

    public void setStatementTime(LocalTime statementTime) {
        this.statementTime = statementTime;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getOriginalText() {
        return originalText;
    }

    public void setOriginalText(String originalText) {
        this.originalText = originalText;
    }

    public String getTranslatedText() {
        return translatedText;
    }

    public void setTranslatedText(String translatedText) {
        this.translatedText = translatedText;
    }

    public Double getTranslationConfidence() {
        return translationConfidence;
    }

    public void setTranslationConfidence(Double translationConfidence) {
        this.translationConfidence = translationConfidence;
    }

    public Integer getWordCount() {
        return wordCount;
    }

    public void setWordCount(Integer wordCount) {
        this.wordCount = wordCount;
    }

    public Long getCreatedById() {
        return createdById;
    }

    public void setCreatedById(Long createdById) {
        this.createdById = createdById;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
