package com.veritas.dto;

public class AdminStatsDto {
    private long totalUsers;
    private long activeInvestigators;
    private long totalCases;
    private long totalAuditLogs;

    public AdminStatsDto() {
    }

    public AdminStatsDto(long totalUsers, long activeInvestigators, long totalCases, long totalAuditLogs) {
        this.totalUsers = totalUsers;
        this.activeInvestigators = activeInvestigators;
        this.totalCases = totalCases;
        this.totalAuditLogs = totalAuditLogs;
    }

    public long getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(long totalUsers) {
        this.totalUsers = totalUsers;
    }

    public long getActiveInvestigators() {
        return activeInvestigators;
    }

    public void setActiveInvestigators(long activeInvestigators) {
        this.activeInvestigators = activeInvestigators;
    }

    public long getTotalCases() {
        return totalCases;
    }

    public void setTotalCases(long totalCases) {
        this.totalCases = totalCases;
    }

    public long getTotalAuditLogs() {
        return totalAuditLogs;
    }

    public void setTotalAuditLogs(long totalAuditLogs) {
        this.totalAuditLogs = totalAuditLogs;
    }
}
