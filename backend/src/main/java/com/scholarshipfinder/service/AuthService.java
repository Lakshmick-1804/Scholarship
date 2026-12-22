package com.scholarshipfinder.service;

import com.scholarshipfinder.dto.AuthDtos.*;
import com.scholarshipfinder.entity.PasswordReset;
import com.scholarshipfinder.entity.User;
import com.scholarshipfinder.exception.ApiException;
import com.scholarshipfinder.repository.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final PasswordResetRepository resets;
    private final PasswordEncoder encoder;
    private final MailService mail;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();
    private final String baseUrl;
    private final boolean logResetLink;
    private final AuditLogService audit;

    public AuthService(UserRepository users, PasswordResetRepository resets, PasswordEncoder encoder,
                       MailService mail, Clock clock, @Value("${app.base-url}") String baseUrl,
                       @Value("${app.log-reset-link}") boolean logResetLink, AuditLogService audit) {
        this.users = users;
        this.resets = resets;
        this.encoder = encoder;
        this.mail = mail;
        this.clock = clock;
        this.baseUrl = baseUrl;
        this.logResetLink = logResetLink;
        this.audit = audit;
    }

    @Transactional
    public void register(RegisterRequest r) {
        checkPassword(r.password(), r.confirmPassword());
        String email = normalise(r.email());
        if (users.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already registered",
                    Map.of("email", "An account with this email already exists"));
        }
        User user = new User();
        user.setFullName(r.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(r.password()));
        user.setRole("STUDENT");
        User saved = users.save(user);
        audit.log("users", saved.getId(), "REGISTER", saved.getId(), "Registered " + email);
    }

    /** Always silent about whether the email exists. */
    @Transactional
    public void forgotPassword(String emailText) {
        users.findByEmail(normalise(emailText)).ifPresent(user -> {
            byte[] bytes = new byte[32];
            random.nextBytes(bytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

            LocalDateTime now = LocalDateTime.now(clock);
            resets.invalidateOpenTokens(user.getId(), now);
            PasswordReset reset = new PasswordReset();
            reset.setUser(user);
            reset.setTokenHash(sha256(token));
            reset.setExpiresAt(now.plusMinutes(30));
            resets.save(reset);

            // The token sits after '#', so it is never sent to the server in the page request.
            String link = baseUrl + "/reset-password.html?token=" + token;
            boolean sent = mail.send(user.getEmail(), "Reset your Scholarship Finder password",
                    "Open this link within 30 minutes to set a new password:\n\n" + link
                            + "\n\nIf you did not ask for this, ignore this email.");
            if (!sent && logResetLink) log.info("Password reset link for demo: {}", link);
        });
    }

    @Transactional
    public void resetPassword(ResetRequest r) {
        checkPassword(r.password(), r.confirmPassword());
        LocalDateTime now = LocalDateTime.now(clock);
        PasswordReset reset = resets.findByTokenHash(sha256(r.token()))
                .filter(x -> x.getUsedAt() == null && x.getExpiresAt().isAfter(now))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "This reset link is invalid or has expired"));
        reset.setUsedAt(now);
        reset.getUser().setPasswordHash(encoder.encode(r.password()));
        users.save(reset.getUser());
        audit.log("users", reset.getUser().getId(), "PWD_RESET", reset.getUser().getId(), "Password reset");
    }

    /** Creates or links the account for a verified Google email. */
    @Transactional
    public User googleLogin(String emailText, String name, String subject) {
        String email = normalise(emailText);
        if (!email.endsWith("@gmail.com")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only @gmail.com accounts are allowed");
        }
        User user = users.findByEmail(email).orElseGet(() -> {
            User created = new User();
            created.setEmail(email);
            String display = name == null || name.isBlank() ? email : name;
            created.setFullName(display.length() > 100 ? display.substring(0, 100) : display);
            created.setRole("STUDENT");
            return created;
        });
        if (user.getGoogleSub() == null) {
            // Registration never proved ownership of this email, so drop any old password.
            user.setPasswordHash(null);
            user.setGoogleSub(subject);
        } else if (!user.getGoogleSub().equals(subject)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This email is linked to another Google account");
        }
        return users.save(user);
    }

    public static String normalise(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void checkPassword(String password, String confirm) {
        if (!password.equals(confirm)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Passwords do not match",
                    Map.of("confirmPassword", "Passwords do not match"));
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password is too long",
                    Map.of("password", "Use at most 72 characters"));
        }
    }

    private static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
