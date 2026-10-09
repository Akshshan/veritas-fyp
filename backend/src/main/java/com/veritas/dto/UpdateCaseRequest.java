package com.veritas.dto;

import com.veritas.entity.CaseStatus;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public class UpdateCaseRequest {

    @NotBlank(message = "Case title is required")
    private String title;

    private String description;

    private LocalDate incidentDate;

    private CaseStatus status;

    public UpdateCaseRequest() {
    }

    public UpdateCaseRequest(String title, String description, LocalDate incidentDate, CaseStatus status) {
        this.title = title;
        this.description = description;
        this.incidentDate = incidentDate;
        this.status = status;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getIncidentDate() {
        return incidentDate;
    }

    public void setIncidentDate(LocalDate incidentDate) {
        this.incidentDate = incidentDate;
    }

    public CaseStatus getStatus() {
        return status;
    }

    public void setStatus(CaseStatus status) {
        this.status = status;
    }
}
