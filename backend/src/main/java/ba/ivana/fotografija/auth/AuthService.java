package ba.ivana.fotografija.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final Duration TOKEN_LIFETIME = Duration.ofHours(12);

    private final String username;
    private final String password;
    private final ConcurrentHashMap<String, Instant> activeTokens = new ConcurrentHashMap<>();

    public AuthService(
            @Value("${app.gallery-username}") String username,
            @Value("${app.gallery-password}") String password) {
        this.username = username;
        this.password = password;
        if (password.isBlank()) {
            log.warn("GALLERY_PASSWORD nije postavljen; prijava urednika je isključena.");
        }
    }

    public String login(LoginRequest request) {
        if (password.isBlank() || !matches(username, request.username()) || !matches(password, request.password())) {
            return null;
        }
        Instant now = Instant.now();
        activeTokens.values().removeIf(now::isAfter);
        String token = UUID.randomUUID().toString();
        activeTokens.put(token, now.plus(TOKEN_LIFETIME));
        return token;
    }

    public boolean isValid(String token) {
        Instant expiresAt = token == null ? null : activeTokens.get(token);
        return expiresAt != null && Instant.now().isBefore(expiresAt);
    }

    private static boolean matches(String expected, String actual) {
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
    }
}
