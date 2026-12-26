package edu.qust.campusjobs;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import edu.qust.campusjobs.service.AuthService;
import org.springframework.stereotype.Component;

@Component
public class AdminInitializer implements ApplicationRunner {
    private final AuthService authService;
    private final String username;
    private final String password;

    public AdminInitializer(
            AuthService authService,
            @Value("${app.admin.username}") String username,
            @Value("${app.admin.password}") String password) {
        this.authService = authService;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        authService.ensureAdmin(username, password);
    }
}
