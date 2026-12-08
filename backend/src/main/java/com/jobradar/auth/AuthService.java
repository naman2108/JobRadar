package com.jobradar.auth;

import com.jobradar.auth.AuthDtos.*;
import com.jobradar.mail.MailService;
import com.jobradar.security.JwtService;
import com.jobradar.user.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class AuthService {
    private final UserRepository users;
    private final ResetTokenRepository resetTokens;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final MailService mail;
    private final String frontendUrl;
    private final long resetMinutes;
    private final SecureRandom random = new SecureRandom();

    public AuthService(UserRepository users, ResetTokenRepository resetTokens, PasswordEncoder encoder,
                       JwtService jwt, MailService mail,
                       @Value("${app.frontend-url}") String frontendUrl,
                       @Value("${app.reset-token-minutes}") long resetMinutes) {
        this.users = users;
        this.resetTokens = resetTokens;
        this.encoder = encoder;
        this.jwt = jwt;
        this.mail = mail;
        this.frontendUrl = frontendUrl;
        this.resetMinutes = resetMinutes;
    }

    public AuthResponse register(RegisterRequest r) {
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        User u = new User();
        u.setName(r.name().trim());
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(r.password()));
        users.save(u);
        return new AuthResponse(jwt.create(email), u.getName(), email);
    }

    public AuthResponse login(LoginRequest r) {
        User u = users.findByEmailIgnoreCase(r.email().trim())
                .filter(x -> encoder.matches(r.password(), x.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Wrong email or password"));
        return new AuthResponse(jwt.create(u.getEmail()), u.getName(), u.getEmail());
    }

    /** Always succeeds from the caller's view, so attackers can't discover which emails exist. */
    @Transactional
    public void forgotPassword(ForgotRequest r) {
        users.findByEmailIgnoreCase(r.email().trim()).ifPresent(user -> {
            resetTokens.deleteByUser(user);
            byte[] bytes = new byte[32];
            random.nextBytes(bytes);
            String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

            PasswordResetToken t = new PasswordResetToken();
            t.setUser(user);
            t.setTokenHash(sha256(raw));
            t.setExpiresAt(Instant.now().plus(Duration.ofMinutes(resetMinutes)));
            resetTokens.save(t);

            mail.sendResetLink(user.getEmail(), frontendUrl + "/reset-password?token=" + raw);
        });
    }

    @Transactional
    public void resetPassword(ResetRequest r) {
        PasswordResetToken t = resetTokens.findByTokenHash(sha256(r.token()))
                .filter(x -> !x.isUsed() && x.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST,
                        "This reset link is invalid or has expired. Request a new one."));
        t.getUser().setPasswordHash(encoder.encode(r.password()));
        t.setUsed(true);
    }

    private static String sha256(String value) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
