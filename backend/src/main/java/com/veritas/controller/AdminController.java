package com.veritas.controller;

import com.veritas.dto.AdminStatsDto;
import com.veritas.dto.ApiResponse;
import com.veritas.dto.CreateUserRequest;
import com.veritas.dto.CreateUserResponse;
import com.veritas.dto.UserProfileDto;
import com.veritas.entity.AuditLog;
import com.veritas.repository.AuditLogRepository;
import com.veritas.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
public class AdminController {

    private final UserService userService;
    private final AuditLogRepository auditLogRepository;

    public AdminController(UserService userService, AuditLogRepository auditLogRepository) {
        this.userService = userService;
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<AdminStatsDto>> getStats() {
        AdminStatsDto stats = userService.getAdminStats();
        return ResponseEntity.ok(ApiResponse.ok("Organization statistics retrieved", stats));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<UserProfileDto>>> getUsers() {
        List<UserProfileDto> users = userService.getAllUsers();
        return ResponseEntity.ok(ApiResponse.ok("Users retrieved", users));
    }

    @PostMapping("/users")
    public ResponseEntity<ApiResponse<CreateUserResponse>> createInvestigator(
            @Valid @RequestBody CreateUserRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {
        CreateUserResponse response = userService.createInvestigator(request, authentication.getName(), httpRequest);
        return ResponseEntity.ok(ApiResponse.ok("Investigator account created successfully", response));
    }

    @RequestMapping(value = "/users/{id}/status", method = {RequestMethod.PATCH, RequestMethod.POST, RequestMethod.PUT})
    public ResponseEntity<ApiResponse<UserProfileDto>> toggleUserStatus(
            @PathVariable Long id,
            Authentication authentication,
            HttpServletRequest httpRequest) {
        UserProfileDto updated = userService.toggleUserStatus(id, authentication.getName(), httpRequest);
        return ResponseEntity.ok(ApiResponse.ok("User status updated successfully", updated));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<List<AuditLog>>> getAuditLogs() {
        List<AuditLog> logs = auditLogRepository.findTop15ByOrderByTimestampDesc();
        return ResponseEntity.ok(ApiResponse.ok("Audit ledger retrieved", logs));
    }
}
