package com.veritas.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public class CreateCaseRequest {

    @NotBlank(message = "Case title is required")
    private String title;

    private String description;

    private LocalDate incidentDate;

    public CreateCaseRequest() {
    }

    public CreateCaseRequest(String title, String description, LocalDate incidentDate) {
        this.title = title;
        this.description = description;
        this.incidentDate = incidentDate;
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
}
