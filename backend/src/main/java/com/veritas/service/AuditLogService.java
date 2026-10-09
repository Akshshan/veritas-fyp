package com.veritas.service;

import com.veritas.entity.AuditLog;
import com.veritas.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void log(Long userId, String userEmail, String action, String details, HttpServletRequest request) {
        String ipAddress = "127.0.0.1";
        if (request != null) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                ipAddress = forwarded.split(",")[0].trim();
            } else {
                ipAddress = request.getRemoteAddr();
            }
        }

        AuditLog log = new AuditLog(userId, userEmail, action, details, ipAddress);
        auditLogRepository.save(log);
    }
}
