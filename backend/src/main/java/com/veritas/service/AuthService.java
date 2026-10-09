package com.veritas.service;

import com.veritas.dto.*;
import com.veritas.entity.PasswordResetToken;
import com.veritas.entity.User;
import com.veritas.exception.BadRequestException;
import com.veritas.exception.ResourceNotFoundException;
import com.veritas.repository.PasswordResetTokenRepository;
import com.veritas.repository.UserRepository;
import com.veritas.security.JwtTokenProvider;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final AuditLogService auditLogService;
    private final EmailService emailService;

    @Value("${veritas.frontend.base-url:http://localhost:5173}")
    private String frontendBaseUrl;

    public AuthService(UserRepository userRepository,
                       PasswordResetTokenRepository passwordResetTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider tokenProvider,
                       AuditLogService auditLogService,
                       EmailService emailService) {
        this.userRepository = userRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.auditLogService = auditLogService;
        this.emailService = emailService;
    }

    @Transactional
    public LoginResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String email = request.getEmail().trim().toLowerCase();
        if (!email.endsWith("@gmail.com")) {
            throw new BadRequestException("Email address must be a valid Gmail address (ending in @gmail.com)");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!user.isActive()) {
            auditLogService.log(user.getId(), user.getEmail(), "LOGIN_FAILED", "Deactivated account attempted authentication", httpRequest);
            throw new BadRequestException("This account has been deactivated. Contact your administrator.");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            auditLogService.log(user.getId(), user.getEmail(), "LOGIN_FAILED", "Failed authentication attempt", httpRequest);
            throw new BadCredentialsException("Invalid email or password");
        }

        String token = tokenProvider.generateToken(user);

        auditLogService.log(user.getId(), user.getEmail(), "USER_LOGIN",
                "Authenticated with role: " + user.getRole().name(), httpRequest);

        return new LoginResponse(
                token,
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getDepartment(),
                user.isRequiresPasswordChange()
        );
    }

    public UserProfileDto getCurrentUserProfile(String email) {
        User user = userRepository.findByEmail(email.toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));

        return new UserProfileDto(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getDepartment(),
                user.isRequiresPasswordChange(),
                user.getCreatedAt()
        );
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequest request, HttpServletRequest httpRequest) {
        User user = userRepository.findByEmail(email.toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }

        if (request.getNewPassword().length() < 6) {
            throw new BadRequestException("New password must be at least 6 characters long");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setRequiresPasswordChange(false);
        userRepository.save(user);

        auditLogService.log(user.getId(), user.getEmail(), "PASSWORD_CHANGED",
                "User changed security credentials", httpRequest);
    }

    @Transactional
    public ForgotPasswordResponse forgotPassword(ForgotPasswordRequest request, HttpServletRequest httpRequest) {
        String email = request.getEmail().trim().toLowerCase();
        if (!email.endsWith("@gmail.com")) {
            throw new BadRequestException("Email address must be a valid Gmail address (ending in @gmail.com)");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("No account registered with email: " + email));

        if (!user.isActive()) {
            throw new BadRequestException("Account has been deactivated. Please contact the administrator.");
        }

        passwordResetTokenRepository.deleteByUserEmail(email);

        String token = UUID.randomUUID().toString();
        LocalDateTime expiry = LocalDateTime.now().plusMinutes(15);
        PasswordResetToken resetToken = new PasswordResetToken(token, email, expiry);
        passwordResetTokenRepository.save(resetToken);

        String resetLink = frontendBaseUrl + "/reset-password?token=" + token;
        boolean sent = emailService.sendPasswordResetEmail(email, resetLink);

        auditLogService.log(user.getId(), email, "PASSWORD_RESET_REQUESTED",
                "Initiated password reset. Dispatched via SMTP: " + sent, httpRequest);

        if (sent) {
            return new ForgotPasswordResponse(
                    "Password reset instructions have been successfully dispatched via Gmail SMTP to your inbox.",
                    true,
                    null,
                    null
            );
        } else {
            return new ForgotPasswordResponse(
                    "Email delivery is not configured in this environment. Use this link to reset your password:",
                    false,
                    resetLink,
                    token
            );
        }
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request, HttpServletRequest httpRequest) {
        PasswordResetToken token = passwordResetTokenRepository.findByTokenAndUsedFalse(request.getToken().trim())
                .orElseThrow(() -> new BadRequestException("Invalid or already used password reset link"));

        if (token.isExpired()) {
            throw new BadRequestException("Password reset link has expired. Please request a new link.");
        }

        if (request.getNewPassword().length() < 6) {
            throw new BadRequestException("New password must be at least 6 characters long");
        }

        User user = userRepository.findByEmail(token.getUserEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User associated with token not found"));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setRequiresPasswordChange(false);
        userRepository.save(user);

        token.setUsed(true);
        passwordResetTokenRepository.save(token);

        auditLogService.log(user.getId(), user.getEmail(), "PASSWORD_RESET_COMPLETED",
                "User successfully reset password using expiring security token", httpRequest);
    }
}
