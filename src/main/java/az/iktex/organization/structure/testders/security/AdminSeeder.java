package az.iktex.organization.structure.testders.security;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.repository.AccountRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
public class AdminSeeder implements CommandLineRunner {

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminEmail;
    private final String adminPassword;

    public AdminSeeder(
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.security.admin.username}") String adminUsername,
            @Value("${app.security.admin.email}") String adminEmail,
            @Value("${app.security.admin.password}") String adminPassword
    ) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (accountRepository.existsByRole(Role.ADMIN)) {
            log.debug("Admin account already exists, skipping seed");
            return;
        }

        if (accountRepository.existsByUsername(adminUsername) || accountRepository.existsByEmail(adminEmail)) {
            log.warn("Default admin username or email is already taken; skipping initial admin creation");
            return;
        }

        Account admin = Account.builder()
                .username(adminUsername)
                .email(adminEmail)
                .password(passwordEncoder.encode(adminPassword))
                .role(Role.ADMIN)
                .enabled(true)
                .build();

        accountRepository.save(admin);
        log.info("Initial ADMIN account seeded for username={}", adminUsername);
    }
}