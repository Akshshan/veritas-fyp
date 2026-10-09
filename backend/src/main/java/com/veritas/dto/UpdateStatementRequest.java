package com.veritas.dto;

import com.veritas.entity.SpeakerRole;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.time.LocalTime;

public class UpdateStatementRequest {

    @NotBlank(message = "Speaker name is required")
    private String speakerName;

    private SpeakerRole role;

    private LocalDate statementDate;

    private LocalTime statementTime;

    @NotBlank(message = "Statement text is required")
    private String originalText;

    public UpdateStatementRequest() {
    }

    public UpdateStatementRequest(String speakerName, SpeakerRole role, LocalDate statementDate, LocalTime statementTime, String originalText) {
        this.speakerName = speakerName;
        this.role = role;
        this.statementDate = statementDate;
        this.statementTime = statementTime;
        this.originalText = originalText;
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

    public String getOriginalText() {
        return originalText;
    }

    public void setOriginalText(String originalText) {
        this.originalText = originalText;
    }
}
