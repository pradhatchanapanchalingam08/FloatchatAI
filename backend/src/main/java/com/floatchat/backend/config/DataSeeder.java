package com.floatchat.backend.config;

import com.floatchat.backend.model.Role;
import com.floatchat.backend.model.User;
import com.floatchat.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Account bootstrap.
 *  - ADMIN_EMAIL / ADMIN_PASSWORD  -> creates the first administrator if no admin exists (use in production).
 *  - SEED_DEMO_USERS=true          -> creates admin/researcher/student demo accounts (dev & demo ONLY).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private static final String DEMO_PASSWORD = "Password@123";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed-demo-users:false}")
    private boolean seedDemoUsers;
    @Value("${app.bootstrap-admin.email:}")
    private String adminEmail;
    @Value("${app.bootstrap-admin.password:}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        if (!adminEmail.isBlank() && !adminPassword.isBlank() && userRepository.findByRole(Role.ADMIN).isEmpty()) {
            create("Administrator", adminEmail.trim().toLowerCase(), adminPassword, Role.ADMIN);
            log.info("Bootstrap administrator created: {}", adminEmail);
        }
        if (seedDemoUsers) {
            log.warn("SEED_DEMO_USERS is enabled - demo accounts with a publicly known password exist. Do NOT use in production.");
            create("Admin User", "admin@floatchat.in", DEMO_PASSWORD, Role.ADMIN);
            create("Dr. Researcher", "researcher@floatchat.in", DEMO_PASSWORD, Role.RESEARCHER);
            create("Student Explorer", "student@floatchat.in", DEMO_PASSWORD, Role.STUDENT);
        }
    }

    private void create(String name, String email, String password, Role role) {
        if (userRepository.existsByEmail(email)) return;
        userRepository.save(User.builder().fullName(name).email(email).passwordHash(passwordEncoder.encode(password))
                .role(role).preferredLang("en").active(true).build());
    }
}
