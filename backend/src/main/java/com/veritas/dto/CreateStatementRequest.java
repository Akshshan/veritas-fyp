package com.veritas.dto;

import com.veritas.entity.SpeakerRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

public class CreateStatementRequest {

    @NotBlank(message = "Speaker name is required")
    private String speakerName;

    @NotNull(message = "Speaker role is required")
    private SpeakerRole role;

    private LocalDate statementDate;

    private LocalTime statementTime;

    private String language = "en";

    @NotBlank(message = "Statement text is required")
    private String originalText;

    private String translatedText;

    public CreateStatementRequest() {
    }

    public CreateStatementRequest(String speakerName, SpeakerRole role, LocalDate statementDate, LocalTime statementTime, String language, String originalText, String translatedText) {
        this.speakerName = speakerName;
        this.role = role;
        this.statementDate = statementDate;
        this.statementTime = statementTime;
        this.language = language != null ? language : "en";
        this.originalText = originalText;
        this.translatedText = translatedText;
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
}
