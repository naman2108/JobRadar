package com.jobradar.auth;

import com.jobradar.auth.AuthDtos.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest r) { return auth.register(r); }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest r) { return auth.login(r); }

    @PostMapping("/forgot-password")
    public MessageResponse forgot(@Valid @RequestBody ForgotRequest r) {
        auth.forgotPassword(r);
        return new MessageResponse("If that email is registered, a reset link is on its way.");
    }

    @PostMapping("/reset-password")
    public MessageResponse reset(@Valid @RequestBody ResetRequest r) {
        auth.resetPassword(r);
        return new MessageResponse("Password updated. You can sign in now.");
    }
}
