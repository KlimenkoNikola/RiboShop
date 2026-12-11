package ba.riboshop.config;

import ba.riboshop.domain.Role;
import ba.riboshop.domain.UserAccount;
import ba.riboshop.repo.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminSeeder {

    @Bean
    ApplicationRunner seedAdmin(
            UserAccountRepository users,
            PasswordEncoder encoder,
            @Value("${app.admin.username}") String username,
            @Value("${app.admin.password}") String password,
            @Value("${app.admin.email}") String email
    ) {
        return args -> {
            if (users.findByUsername(username).isPresent()) {
                return;
            }
            UserAccount admin = new UserAccount();
            admin.setUsername(username);
            admin.setEmail(email);
            admin.setPasswordHash(encoder.encode(password));
            admin.setFirstName("Admin");
            admin.setLastName("RiboShop");
            admin.setRole(Role.ADMIN);
            admin.setPreferredLanguage("bs");
            admin.setActive(true);
            users.save(admin);
        };
    }
}
