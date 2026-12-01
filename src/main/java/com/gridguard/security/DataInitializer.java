package com.gridguard.security;

import com.gridguard.model.AppUser;
import com.gridguard.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates demo users on first run. Change these passwords for real use. */
@Component
public class DataInitializer implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public DataInitializer(UserRepository users, PasswordEncoder encoder) {
        this.users = users; this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        create("admin", "admin123", "ADMIN");
        create("analyst", "analyst123", "ANALYST");
        create("operator", "operator123", "OPERATOR");
    }

    private void create(String user, String pass, String role) {
        if (users.findByUsername(user).isEmpty()) {
            users.save(new AppUser(user, encoder.encode(pass), role));
        }
    }
}
