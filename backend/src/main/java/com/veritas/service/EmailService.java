package com.veritas.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String smtpUsername;

    @Value("${spring.mail.password:}")
    private String smtpPassword;

    public EmailService(@Autowired(required = false) JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public boolean isConfigured() {
        return mailSender != null &&
                smtpUsername != null && !smtpUsername.isBlank() &&
                smtpPassword != null && !smtpPassword.isBlank();
    }

    public boolean sendPasswordResetEmail(String toEmail, String resetLink) {
        if (!isConfigured()) {
            log.warn("Gmail SMTP is not configured. Password reset link for {}: {}", toEmail, resetLink);
            return false;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(smtpUsername);
            message.setTo(toEmail);
            message.setSubject("Veritas Investigation Platform - Password Reset Request");
            message.setText("Greetings Investigator,\n\n" +
                    "A password reset request was received for your Veritas account.\n\n" +
                    "Please click the secure link below to reset your password. This link is valid for 15 minutes:\n" +
                    resetLink + "\n\n" +
                    "If you did not initiate this request, please contact your Lead Administrator immediately.\n\n" +
                    "— Veritas Automated Security System");

            mailSender.send(message);
            log.info("Sent password reset email successfully to {}", toEmail);
            return true;
        } catch (Exception e) {
            log.error("Failed to send password reset email to {}: {}", toEmail, e.getMessage());
            return false;
        }
    }
}
