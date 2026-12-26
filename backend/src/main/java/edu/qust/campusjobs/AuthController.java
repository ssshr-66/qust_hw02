package edu.qust.campusjobs;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthController(JdbcTemplate jdbc, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    @PostMapping("/register")
    public AuthResponse register(@RequestBody RegisterRequest request) {
        String username = clean(request.username());
        String password = request.password() == null ? "" : request.password();
        String displayName = clean(request.displayName());
        if (username.length() < 3 || username.length() > 80 || password.length() < 8 || password.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "用户名需为 3–80 个字符，密码需为 8–100 个字符");
        }
        if (displayName.isBlank()) displayName = username;
        if (displayName.length() > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "昵称不能超过 100 个字符");
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM app_user WHERE username = ?", Integer.class, username);
        if (count != null && count > 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已存在");

        jdbc.update("INSERT INTO app_user(username, password_hash, role, display_name) VALUES (?, ?, 'STUDENT', ?)",
                username, passwordEncoder.encode(password), displayName);
        return issueUser(username);
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest request) {
        String username = clean(request.username());
        String password = request.password() == null ? "" : request.password();
        var users = jdbc.query("SELECT id, username, password_hash, role, display_name FROM app_user WHERE username = ?",
                (rs, row) -> new UserRow(rs.getLong("id"), rs.getString("username"), rs.getString("password_hash"),
                        rs.getString("role"), rs.getString("display_name")), username);
        if (users.isEmpty() || !passwordEncoder.matches(password, users.get(0).passwordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        return issue(users.get(0));
    }

    @GetMapping("/me")
    public UserResponse me() {
        AppPrincipal principal = ApiController.currentPrincipal();
        String displayName = jdbc.queryForObject("SELECT display_name FROM app_user WHERE id = ?", String.class, principal.id());
        return new UserResponse(principal.id(), principal.username(), principal.role(), displayName);
    }

    private AuthResponse issueUser(String username) {
        UserRow user = jdbc.queryForObject("SELECT id, username, password_hash, role, display_name FROM app_user WHERE username = ?",
                (rs, row) -> new UserRow(rs.getLong("id"), rs.getString("username"), rs.getString("password_hash"),
                        rs.getString("role"), rs.getString("display_name")), username);
        return issue(user);
    }

    private AuthResponse issue(UserRow user) {
        AppPrincipal principal = new AppPrincipal(user.id(), user.username(), user.role());
        return new AuthResponse(tokenService.issue(principal),
                new UserResponse(user.id(), user.username(), user.role(), user.displayName()));
    }

    private static String clean(String value) { return value == null ? "" : value.trim(); }

    public record RegisterRequest(String username, String password, String displayName) {}
    public record LoginRequest(String username, String password) {}
    public record UserResponse(long id, String username, String role, String displayName) {}
    public record AuthResponse(String token, UserResponse user) {}
    private record UserRow(long id, String username, String passwordHash, String role, String displayName) {}
}
