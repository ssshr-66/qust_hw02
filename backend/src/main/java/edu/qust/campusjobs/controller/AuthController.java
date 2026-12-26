package edu.qust.campusjobs.controller;

import edu.qust.campusjobs.dto.Requests;
import edu.qust.campusjobs.security.CurrentPrincipal;
import edu.qust.campusjobs.service.AuthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) { this.authService = authService; }

    @PostMapping("/register")
    public Requests.AuthResponse register(@RequestBody Requests.Register request) {
        return authService.registerStudent(request.username(), request.password(), request.displayName());
    }

    @PostMapping("/login")
    public Requests.AuthResponse login(@RequestBody Requests.Login request) {
        return authService.login(request.username(), request.password());
    }

    @GetMapping("/me")
    public Requests.UserResponse me() { return authService.currentUser(CurrentPrincipal.get()); }
}
