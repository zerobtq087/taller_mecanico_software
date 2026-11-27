package com.taller.security.config;

import com.taller.security.model.Role;
import com.taller.security.model.User;
import com.taller.security.repository.UserRepository;
import java.time.Instant;
import java.util.EnumSet;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class InitialAdminSeeder {
    /**
     * Crea el primer administrador real si el correo configurado aun no existe.
     */
    @Bean
    ApplicationRunner seedInitialAdmin(
            InitialAdminProperties properties,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        return args -> {
            if (!properties.isEnabled()) {
                return;
            }
            if (isBlank(properties.getName()) || isBlank(properties.getEmail()) || isBlank(properties.getPassword())
                    || properties.getPassword().toLowerCase().contains("replace-with")) {
                throw new IllegalStateException("ADMIN_INITIAL_NAME, ADMIN_INITIAL_EMAIL y ADMIN_INITIAL_PASSWORD son obligatorios cuando ADMIN_INITIAL_ENABLED=true");
            }
            if (properties.getPassword().length() < 12) {
                throw new IllegalStateException("ADMIN_INITIAL_PASSWORD debe tener al menos 12 caracteres");
            }
            String email = properties.getEmail().trim().toLowerCase();
            if (userRepository.existsByEmail(email)) {
                return;
            }

            User admin = new User();
            admin.setName(properties.getName().trim());
            admin.setEmail(email);
            admin.setPasswordHash(passwordEncoder.encode(properties.getPassword()));
            admin.setPasswordChangedAt(Instant.now());
            admin.setRoles(EnumSet.of(Role.GERENTE));
            userRepository.save(admin);
        };
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
