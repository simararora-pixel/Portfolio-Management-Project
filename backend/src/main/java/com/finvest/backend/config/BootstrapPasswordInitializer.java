package com.finvest.backend.config;

import com.finvest.backend.domain.User;
import com.finvest.backend.repository.UserRepository;
import com.finvest.backend.service.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * The original users table had no passwords. On start-up, users whose password_hash is still
 * NULL get FINVEST_BOOTSTRAP_PASSWORD (BCrypt-hashed). Users that already have a password are
 * never touched. If the variable is not set, nothing happens and a warning explains what to do.
 * Everyone should change the bootstrap password from their Profile page after first sign-in.
 */
@Component
@Order(1)
public class BootstrapPasswordInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(BootstrapPasswordInitializer.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuditService audit;
    private final String bootstrapPassword;

    public BootstrapPasswordInitializer(UserRepository users, PasswordEncoder encoder, AuditService audit,
                                        @Value("${finvest.bootstrap-password}") String bootstrapPassword) {
        this.users = users;
        this.encoder = encoder;
        this.audit = audit;
        this.bootstrapPassword = bootstrapPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<User> missing = users.findByPasswordHashIsNull();
        if (missing.isEmpty()) return;
        if (bootstrapPassword == null || bootstrapPassword.isBlank()) {
            log.warn("{} user(s) have no password and cannot sign in: {}. Set FINVEST_BOOTSTRAP_PASSWORD and restart once.",
                    missing.size(), missing.stream().map(User::getEmail).toList());
            return;
        }
        if (bootstrapPassword.length() < 8) {
            log.warn("FINVEST_BOOTSTRAP_PASSWORD must be at least 8 characters; ignoring it.");
            return;
        }
        String hash = encoder.encode(bootstrapPassword);
        for (User u : missing) {
            u.setPasswordHash(hash);
            audit.log(null, "BOOTSTRAP_PASSWORD_SET", "user", u.getId(), u.getEmail());
            log.info("Initial password set for {} ({}). Ask them to change it after signing in.", u.getEmail(), u.getRole().dbValue());
        }
    }
}
