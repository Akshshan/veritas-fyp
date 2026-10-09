package com.veritas.dto;

import com.veritas.entity.SpeakerRole;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class StatementDto {
    private Long id;
    private Long caseId;
    private String speakerName;
    private SpeakerRole role;
    private LocalDate statementDate;
    private LocalTime statementTime;
    private String language;
    private String originalText;
    private String translatedText;
    private Double translationConfidence;
    private Integer wordCount;
    private Long createdById;
    private LocalDateTime createdAt;

    public StatementDto() {
    }

    public StatementDto(Long id, Long caseId, String speakerName, SpeakerRole role, LocalDate statementDate, LocalTime statementTime, String language, String originalText, String translatedText, Double translationConfidence, Integer wordCount, Long createdById, LocalDateTime createdAt) {
        this.id = id;
        this.caseId = caseId;
        this.speakerName = speakerName;
        this.role = role;
        this.statementDate = statementDate;
        this.statementTime = statementTime;
        this.language = language;
        this.originalText = originalText;
        this.translatedText = translatedText;
        this.translationConfidence = translationConfidence;
        this.wordCount = wordCount;
        this.createdById = createdById;
        this.createdAt = createdAt;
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
}
