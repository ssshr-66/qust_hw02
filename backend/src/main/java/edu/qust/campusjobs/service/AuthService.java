package edu.qust.campusjobs.service;

import edu.qust.campusjobs.AppPrincipal;
import edu.qust.campusjobs.TokenService;
import edu.qust.campusjobs.dto.Requests.AuthResponse;
import edu.qust.campusjobs.dto.Requests.UserResponse;
import edu.qust.campusjobs.model.Models.User;
import edu.qust.campusjobs.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokens) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
    }

    public AuthResponse registerStudent(String usernameValue, String passwordValue, String displayNameValue) {
        String username = clean(usernameValue);
        String password = passwordValue == null ? "" : passwordValue;
        String displayName = clean(displayNameValue);
        if (username.length() < 3 || username.length() > 80 || password.length() < 8 || password.length() > 100) {
            throw badRequest("用户名需为 3–80 个字符，密码需为 8–100 个字符");
        }
        if (displayName.isBlank()) displayName = username;
        if (displayName.length() > 100) throw badRequest("昵称不能超过 100 个字符");
        if (users.existsByUsername(username)) throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已存在");
        users.createStudent(username, passwordEncoder.encode(password), displayName);
        return issue(users.findByUsername(username).orElseThrow());
    }

    public AuthResponse login(String usernameValue, String passwordValue) {
        String username = clean(usernameValue);
        String password = passwordValue == null ? "" : passwordValue;
        User user = users.findByUsername(username)
                .filter(account -> passwordEncoder.matches(password, account.passwordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户名或密码错误"));
        return issue(user);
    }

    public UserResponse currentUser(AppPrincipal principal) {
        return toResponse(users.findById(principal.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "账号不存在，请重新登录")));
    }

    public void ensureAdmin(String username, String password) {
        users.createAdminIfMissing(username, passwordEncoder.encode(password));
    }

    private AuthResponse issue(User user) {
        AppPrincipal principal = new AppPrincipal(user.id(), user.username(), user.role());
        return new AuthResponse(tokens.issue(principal), toResponse(user));
    }

    private static UserResponse toResponse(User user) {
        return new UserResponse(user.id(), user.username(), user.role(), user.displayName());
    }

    private static String clean(String value) { return value == null ? "" : value.trim(); }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
