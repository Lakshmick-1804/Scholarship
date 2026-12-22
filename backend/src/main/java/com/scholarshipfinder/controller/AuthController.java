package com.scholarshipfinder.controller;

import com.scholarshipfinder.config.AppUser;
import com.scholarshipfinder.config.SecurityConfig;
import com.scholarshipfinder.dto.AuthDtos.*;
import com.scholarshipfinder.service.AuditLogService;
import com.scholarshipfinder.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    private final AuthenticationManager manager;
    private final SecurityContextRepository contexts;
    private final SecurityConfig security;
    private final AuditLogService audit;

    public AuthController(AuthService auth, AuthenticationManager manager,
                          SecurityContextRepository contexts, SecurityConfig security,
                          AuditLogService audit) {
        this.auth = auth;
        this.manager = manager;
        this.contexts = contexts;
        this.security = security;
        this.audit = audit;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> register(@Valid @RequestBody RegisterRequest body) {
        auth.register(body);
        return Map.of("message", "Account created. You can now log in.");
    }

    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest body,
                              HttpServletRequest request, HttpServletResponse response) {
        Authentication result = manager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(body.email(), body.password()));
        request.getSession(true);
        request.changeSessionId(); // stops session fixation
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(result);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        AppUser loggedIn = (AppUser) result.getPrincipal();
        audit.log("users", loggedIn.id(), "LOGIN", loggedIn.id(), "Logged in as " + loggedIn.role());
        return toResponse(loggedIn);
    }

    /** 204 when nobody is logged in. Calling it also delivers the CSRF cookie. */
    @GetMapping("/me")
    public org.springframework.http.ResponseEntity<UserResponse> me(@AuthenticationPrincipal AppUser user) {
        return user == null ? org.springframework.http.ResponseEntity.noContent().build()
                : org.springframework.http.ResponseEntity.ok(toResponse(user));
    }

    @GetMapping("/providers")
    public Map<String, Boolean> providers() {
        return Map.of("google", security.googleEnabled());
    }

    @PostMapping("/forgot-password")
    public Map<String, String> forgot(@Valid @RequestBody ForgotRequest body) {
        auth.forgotPassword(body.email());
        return Map.of("message", "If that email is registered, a reset link has been sent. "
                + "(Email must be configured on the server.)");
    }

    @PostMapping("/reset-password")
    public Map<String, String> reset(@Valid @RequestBody ResetRequest body) {
        auth.resetPassword(body);
        return Map.of("message", "Password changed. You can now log in.");
    }

    private static UserResponse toResponse(AppUser u) {
        return new UserResponse(u.id(), u.fullName(), u.email(), u.role());
    }
}
