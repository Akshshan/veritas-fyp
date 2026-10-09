package com.veritas.config;

import com.veritas.entity.AuditLog;
import com.veritas.entity.Role;
import com.veritas.entity.User;
import com.veritas.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final StatementRepository statementRepository;
    private final ContradictionRepository contradictionRepository;
    private final TimelineEventRepository timelineEventRepository;
    private final ConsistencyResultRepository consistencyResultRepository;
    private final CaseRepository caseRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${veritas.admin.bootstrap.email:admin@gmail.com}")
    private String bootstrapAdminEmail;

    @Value("${veritas.admin.bootstrap.password:Admin@Veritas2026}")
    private String bootstrapAdminPassword;

    @Value("${veritas.admin.bootstrap.name:Lead Administrator}")
    private String bootstrapAdminName;

    public DataInitializer(UserRepository userRepository,
                           AuditLogRepository auditLogRepository,
                           StatementRepository statementRepository,
                           ContradictionRepository contradictionRepository,
                           TimelineEventRepository timelineEventRepository,
                           ConsistencyResultRepository consistencyResultRepository,
                           CaseRepository caseRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
        this.statementRepository = statementRepository;
        this.contradictionRepository = contradictionRepository;
        this.timelineEventRepository = timelineEventRepository;
        this.consistencyResultRepository = consistencyResultRepository;
        this.caseRepository = caseRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        initializeAdministrator();
        cleanupInternalCheckStatements();
    }

    private void initializeAdministrator() {
        String adminEmail = bootstrapAdminEmail.trim().toLowerCase();
        if (!adminEmail.endsWith("@gmail.com")) {
            log.error("Bootstrap admin email must end in @gmail.com: {}", adminEmail);
            return;
        }

        if (userRepository.findByEmail(adminEmail).isEmpty()) {
            User admin = new User(
                    bootstrapAdminName,
                    adminEmail,
                    passwordEncoder.encode(bootstrapAdminPassword),
                    "System Oversight",
                    Role.ROLE_ADMIN,
                    false
            );
            userRepository.save(admin);

            AuditLog auditLog = new AuditLog(
                    admin.getId(),
                    admin.getEmail(),
                    "BOOTSTRAP_ADMIN_INITIALIZED",
                    "Initial administrator account generated from configuration",
                    "127.0.0.1"
            );
            auditLogRepository.save(auditLog);

            log.info("Initialized bootstrap Administrator account: {}", adminEmail);
        } else {
            log.info("Administrator account already present: {}", adminEmail);
        }
    }

    private void cleanupInternalCheckStatements() {
        // Requirement 8: Remove any statements auto-created for internal checks.
        // No automatic entries are created at startup. Only user-entered statements exist.
        statementRepository.deleteAll();
        contradictionRepository.deleteAll();
        timelineEventRepository.deleteAll();
        consistencyResultRepository.deleteAll();
        caseRepository.deleteAll();
        log.info("Internal check statements cleared. Database is in fresh, user-only state with zero auto-entries.");
    }
}
