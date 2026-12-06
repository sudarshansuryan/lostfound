package com.lostfound.service;

import com.lostfound.model.AuthToken;
import com.lostfound.model.User;
import com.lostfound.repository.AuthTokenRepository;
import com.lostfound.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;

/**
 * Simple login system: BCrypt password + random token.
 * (Only the password-hashing part of Spring Security is used, not the full framework.)
 */
@Service
public class AuthService {

    private static final int TOKEN_DAYS = 7;

    private final UserRepository users;
    private final AuthTokenRepository tokens;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecureRandom random = new SecureRandom();

    public AuthService(UserRepository users, AuthTokenRepository tokens) {
        this.users = users;
        this.tokens = tokens;
    }

    public User register(String name, String email, String password) {
        String normalized = normalize(email);
        if (users.existsByEmail(normalized)) {
            throw new IllegalArgumentException("This email is already registered. Please log in.");
        }
        User user = new User();
        user.setName(name.trim());
        user.setEmail(normalized);
        user.setPasswordHash(encoder.encode(password));
        return users.save(user);
    }

    /** Checks email + password. Wrong credentials give a 401. */
    public User verify(String email, String password) {
        User user = users.findByEmail(normalize(email)).orElse(null);
        if (user == null || !encoder.matches(password, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Incorrect email or password.");
        }
        return user;
    }

    public String issueToken(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.save(new AuthToken(token, user.getId(), LocalDateTime.now().plusDays(TOKEN_DAYS)));
        return token;
    }

    /** Finds the user from an "Authorization: Bearer xxx" header. */
    public Optional<User> authenticate(String authHeader) {
        String token = extractToken(authHeader);
        if (token == null) return Optional.empty();
        AuthToken stored = tokens.findById(token).orElse(null);
        if (stored == null) return Optional.empty();
        if (stored.getExpiresAt().isBefore(LocalDateTime.now())) {
            tokens.deleteById(token);
            return Optional.empty();
        }
        return users.findById(stored.getUserId());
    }

    /** Login is required: responds with 401 if there is none. */
    public User require(String authHeader) {
        return authenticate(authHeader)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Please log in first (your session may have expired)."));
    }

    public void logout(String authHeader) {
        String token = extractToken(authHeader);
        if (token != null && tokens.existsById(token)) {
            tokens.deleteById(token);
        }
    }

    private static String extractToken(String header) {
        if (header == null || !header.startsWith("Bearer ")) return null;
        String token = header.substring(7).trim();
        return token.isEmpty() ? null : token;
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
