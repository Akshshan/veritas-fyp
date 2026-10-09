package com.veritas.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "timeline_events")
public class TimelineEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "case_id", nullable = false)
    private Long caseId;

    @Column(name = "statement_id")
    private Long statementId;

    @Column(name = "speaker_name")
    private String speakerName;

    @Column(name = "event_time")
    private String eventTime;

    @Column(name = "normalized_time")
    private LocalTime normalizedTime;

    private String location;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "has_conflict")
    private Boolean hasConflict = false;

    @Column(name = "is_time_unclear")
    private Boolean isTimeUnclear = false;

    @Column(name = "conflict_notes", columnDefinition = "TEXT")
    private String conflictNotes;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public TimelineEvent() {
    }

    public TimelineEvent(Long caseId, Long statementId, String speakerName, String eventTime, LocalTime normalizedTime, String location, String description, Boolean hasConflict, Boolean isTimeUnclear, String conflictNotes) {
        this.caseId = caseId;
        this.statementId = statementId;
        this.speakerName = speakerName;
        this.eventTime = eventTime;
        this.normalizedTime = normalizedTime;
        this.location = location;
        this.description = description;
        this.hasConflict = hasConflict != null ? hasConflict : false;
        this.isTimeUnclear = isTimeUnclear != null ? isTimeUnclear : false;
        this.conflictNotes = conflictNotes;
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

    public Long getStatementId() {
        return statementId;
    }

    public void setStatementId(Long statementId) {
        this.statementId = statementId;
    }

    public String getSpeakerName() {
        return speakerName;
    }

    public void setSpeakerName(String speakerName) {
        this.speakerName = speakerName;
    }

    public String getEventTime() {
        return eventTime;
    }

    public void setEventTime(String eventTime) {
        this.eventTime = eventTime;
    }

    public LocalTime getNormalizedTime() {
        return normalizedTime;
    }

    public void setNormalizedTime(LocalTime normalizedTime) {
        this.normalizedTime = normalizedTime;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Boolean getHasConflict() {
        return hasConflict;
    }

    public void setHasConflict(Boolean hasConflict) {
        this.hasConflict = hasConflict;
    }

    public Boolean getIsTimeUnclear() {
        return isTimeUnclear;
    }

    public void setIsTimeUnclear(Boolean isTimeUnclear) {
        this.isTimeUnclear = isTimeUnclear;
    }

    public String getConflictNotes() {
        return conflictNotes;
    }

    public void setConflictNotes(String conflictNotes) {
        this.conflictNotes = conflictNotes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
