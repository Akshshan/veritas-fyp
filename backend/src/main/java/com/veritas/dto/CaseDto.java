package com.veritas.dto;

import com.veritas.entity.CaseStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class CaseDto {
    private Long id;
    private String caseNumber;
    private String title;
    private String description;
    private LocalDate incidentDate;
    private CaseStatus status;
    private Long leadInvestigatorId;
    private String leadInvestigatorName;
    private long statementCount;
    private long contradictionCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public CaseDto() {
    }

    public CaseDto(Long id, String caseNumber, String title, String description, LocalDate incidentDate, CaseStatus status, Long leadInvestigatorId, String leadInvestigatorName, long statementCount, long contradictionCount, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.caseNumber = caseNumber;
        this.title = title;
        this.description = description;
        this.incidentDate = incidentDate;
        this.status = status;
        this.leadInvestigatorId = leadInvestigatorId;
        this.leadInvestigatorName = leadInvestigatorName;
        this.statementCount = statementCount;
        this.contradictionCount = contradictionCount;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCaseNumber() {
        return caseNumber;
    }

    public void setCaseNumber(String caseNumber) {
        this.caseNumber = caseNumber;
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

    public Long getLeadInvestigatorId() {
        return leadInvestigatorId;
    }

    public void setLeadInvestigatorId(Long leadInvestigatorId) {
        this.leadInvestigatorId = leadInvestigatorId;
    }

    public String getLeadInvestigatorName() {
        return leadInvestigatorName;
    }

    public void setLeadInvestigatorName(String leadInvestigatorName) {
        this.leadInvestigatorName = leadInvestigatorName;
    }

    public long getStatementCount() {
        return statementCount;
    }

    public void setStatementCount(long statementCount) {
        this.statementCount = statementCount;
    }

    public long getContradictionCount() {
        return contradictionCount;
    }

    public void setContradictionCount(long contradictionCount) {
        this.contradictionCount = contradictionCount;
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
