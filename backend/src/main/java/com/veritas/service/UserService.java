package com.veritas.service;

import com.veritas.dto.AdminStatsDto;
import com.veritas.dto.CreateUserRequest;
import com.veritas.dto.CreateUserResponse;
import com.veritas.dto.UserProfileDto;
import com.veritas.entity.Role;
import com.veritas.entity.User;
import com.veritas.exception.BadRequestException;
import com.veritas.exception.ResourceNotFoundException;
import com.veritas.repository.AuditLogRepository;
import com.veritas.repository.CaseRepository;
import com.veritas.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    private static final String TEMP_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!@#$%";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final CaseRepository caseRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public UserService(UserRepository userRepository,
                       CaseRepository caseRepository,
                       AuditLogRepository auditLogRepository,
                       PasswordEncoder passwordEncoder,
                       AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.caseRepository = caseRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    public List<UserProfileDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(user -> new UserProfileDto(
                        user.getId(),
                        user.getEmail(),
                        user.getFullName(),
                        user.getRole(),
                        user.getDepartment(),
                        user.isRequiresPasswordChange(),
                        user.getCreatedAt(),
                        user.isActive()
                ))
                .collect(Collectors.toList());
    }

    @Transactional
    public CreateUserResponse createInvestigator(CreateUserRequest request, String adminEmail, HttpServletRequest httpRequest) {
        String email = request.getEmail().trim().toLowerCase();
        if (!email.endsWith("@gmail.com")) {
            throw new BadRequestException("Email address must be a valid Gmail address (ending in @gmail.com)");
        }

        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("An account with this email address already exists");
        }

        String tempPassword = generateTemporaryPassword(10);

        User investigator = new User(
                request.getFullName().trim(),
                email,
                passwordEncoder.encode(tempPassword),
                request.getDepartment().trim(),
                Role.ROLE_INVESTIGATOR,
                true // requiresPasswordChange is true
        );

        User saved = userRepository.save(investigator);

        auditLogService.log(saved.getId(), adminEmail, "INVESTIGATOR_CREATED",
                "Administrator created investigator account for: " + email + " (" + request.getDepartment() + ")", httpRequest);

        return new CreateUserResponse(
                saved.getId(),
                saved.getFullName(),
                saved.getEmail(),
                saved.getDepartment(),
                tempPassword
        );
    }

    @Transactional
    public UserProfileDto toggleUserStatus(Long userId, String adminEmail, HttpServletRequest httpRequest) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        if (user.getRole() == Role.ROLE_ADMIN && user.getEmail().equalsIgnoreCase(adminEmail)) {
            throw new BadRequestException("Administrator cannot deactivate their own active administrative account");
        }

        boolean newStatus = !user.isActive();
        user.setActive(newStatus);
        User updated = userRepository.save(user);

        String action = newStatus ? "INVESTIGATOR_REACTIVATED" : "INVESTIGATOR_DEACTIVATED";
        String details = "Administrator " + (newStatus ? "reactivated" : "deactivated") + " account for " + user.getFullName() + " (" + user.getEmail() + ")";
        auditLogService.log(user.getId(), adminEmail, action, details, httpRequest);

        return new UserProfileDto(
                updated.getId(),
                updated.getEmail(),
                updated.getFullName(),
                updated.getRole(),
                updated.getDepartment(),
                updated.isRequiresPasswordChange(),
                updated.getCreatedAt(),
                updated.isActive()
        );
    }

    public AdminStatsDto getAdminStats() {
        long totalUsers = userRepository.count();
        long activeInvestigators = userRepository.findByRole(Role.ROLE_INVESTIGATOR).stream()
                .filter(User::isActive)
                .count();
        long totalCases = caseRepository.count();
        long totalLogs = auditLogRepository.count();

        return new AdminStatsDto(totalUsers, activeInvestigators, totalCases, totalLogs);
    }

    private String generateTemporaryPassword(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(TEMP_CHARS.charAt(RANDOM.nextInt(TEMP_CHARS.length())));
        }
        return sb.toString();
    }
}
