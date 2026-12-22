package com.scholarshipfinder.config;

import com.scholarshipfinder.entity.User;
import com.scholarshipfinder.repository.UserRepository;
import com.scholarshipfinder.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Optional local admin bootstrap/reset controlled strictly by environment variables.
 * Never logs passwords and never exposes an HTTP endpoint.
 */
@Component
public class AdminInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminInitializer(UserRepository users, PasswordEncoder encoder,
                            @Value("${APP_ADMIN_EMAIL:}") String adminEmail,
                            @Value("${APP_ADMIN_PASSWORD:}") String adminPassword) {
        this.users = users;
        this.encoder = encoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            return;
        }
        String email = AuthService.normalise(adminEmail);
        User admin = users.findByEmail(email).orElseGet(() -> {
            User created = new User();
            created.setFullName("Administrator");
            created.setEmail(email);
            return created;
        });
        admin.setRole("ADMIN");
        admin.setPasswordHash(encoder.encode(adminPassword));
        users.save(admin);
        log.info("Admin account initialized/updated for {}", email);
    }
}
