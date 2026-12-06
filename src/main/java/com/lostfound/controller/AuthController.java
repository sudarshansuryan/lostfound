package com.lostfound.controller;

import com.lostfound.model.User;
import com.lostfound.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record RegisterRequest(
            @NotBlank(message = "Please enter your name") @Size(max = 100) String name,
            @NotBlank(message = "Please enter your email") @Email(message = "Please enter a valid email") @Size(max = 150) String email,
            @NotBlank(message = "Please enter a password")
            @Size(min = 6, max = 72, message = "Password must be 6 to 72 characters long") String password) {
    }

    public record LoginRequest(
            @NotBlank(message = "Please enter your email") String email,
            @NotBlank(message = "Please enter your password") String password) {
    }

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> register(@Valid @RequestBody RegisterRequest req) {
        User user = auth.register(req.name(), req.email(), req.password());
        return session(user);
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest req) {
        User user = auth.verify(req.email(), req.password());
        return session(user);
    }

    @GetMapping("/me")
    public Map<String, Object> me(@RequestHeader(value = "Authorization", required = false) String header) {
        return userJson(auth.require(header));
    }

    @PostMapping("/logout")
    public Map<String, String> logout(@RequestHeader(value = "Authorization", required = false) String header) {
        auth.logout(header);
        return Map.of("status", "ok");
    }

    private Map<String, Object> session(User user) {
        return Map.of("token", auth.issueToken(user), "user", userJson(user));
    }

    /** The password hash never leaves the server. */
    static Map<String, Object> userJson(User user) {
        return Map.of("id", user.getId(), "name", user.getName(), "email", user.getEmail());
    }
}
