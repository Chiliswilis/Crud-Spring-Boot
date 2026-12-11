package edu.tecmm.ksllg.crudspringboot.config;

import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import edu.tecmm.ksllg.crudspringboot.model.Role;
import edu.tecmm.ksllg.crudspringboot.model.RoleName;
import edu.tecmm.ksllg.crudspringboot.model.User;
import edu.tecmm.ksllg.crudspringboot.repository.RoleRepository;
import edu.tecmm.ksllg.crudspringboot.repository.UserRepository;
import edu.tecmm.ksllg.crudspringboot.util.TextNormalizer;
import lombok.RequiredArgsConstructor;

/**
 * Al arrancar la aplicación:
 *  - crea los roles ROLE_USER y ROLE_ADMIN si no existen;
 *  - crea el usuario administrador definido en app.admin.* si no existe.
 * Es idempotente: se puede ejecutar en cada arranque sin duplicar datos.
 */
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String DEFAULT_ADMIN_PASSWORD = "Admin12345";

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminProperties adminProperties;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (RoleName roleName : RoleName.values()) {
            if (roleRepository.findByName(roleName).isEmpty()) {
                roleRepository.save(new Role(roleName));
                log.info("Rol creado: {}", roleName);
            }
        }
        createAdminIfMissing();
    }

    private void createAdminIfMissing() {
        if (TextNormalizer.isBlank(adminProperties.username()) || TextNormalizer.isBlank(adminProperties.password())) {
            log.warn("app.admin.username/password no definidos (ADMIN_PASSWORD): no se crea el administrador inicial");
            return;
        }
        if (adminProperties.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("app.admin.password no puede superar 72 bytes (límite de BCrypt)");
        }

        String username = TextNormalizer.normalize(adminProperties.username());
        if (userRepository.existsByUsername(username)) {
            return;
        }

        User admin = new User();
        admin.setUsername(username);
        admin.setEmail(TextNormalizer.isBlank(adminProperties.email())
                ? username + "@crudspringboot.local"
                : TextNormalizer.normalize(adminProperties.email()));
        admin.setPassword(passwordEncoder.encode(adminProperties.password()));
        admin.setEnabled(true);
        admin.getRoles().add(roleRepository.findByName(RoleName.ROLE_ADMIN).orElseThrow());
        admin.getRoles().add(roleRepository.findByName(RoleName.ROLE_USER).orElseThrow());
        userRepository.save(admin);

        log.info("Usuario administrador '{}' creado", username);
        if (DEFAULT_ADMIN_PASSWORD.equals(adminProperties.password())) {
            log.warn("El administrador usa la contraseña por defecto: cámbiala con la variable ADMIN_PASSWORD");
        }
    }
}
