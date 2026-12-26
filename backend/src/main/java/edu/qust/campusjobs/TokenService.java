package edu.qust.campusjobs;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TokenService {
    private final Map<String, AppPrincipal> tokens = new ConcurrentHashMap<>();

    public String issue(AppPrincipal principal) {
        String token = UUID.randomUUID().toString();
        tokens.put(token, principal);
        return token;
    }

    public AppPrincipal find(String token) {
        return tokens.get(token);
    }
}
