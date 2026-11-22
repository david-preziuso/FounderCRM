package com.foundercrm.auth;

import com.foundercrm.security.AuthUser;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public AuthDtos.MeResponse register(@Valid @RequestBody AuthDtos.RegisterRequest request, HttpServletResponse response) {
        return authService.register(request, response);
    }

    @PostMapping("/login")
    public AuthDtos.MeResponse login(@Valid @RequestBody AuthDtos.LoginRequest request, HttpServletResponse response) {
        return authService.login(request, response);
    }

    @PostMapping("/demo")
    public AuthDtos.MeResponse demo(HttpServletResponse response) {
        return authService.demo(response);
    }

    @PostMapping("/logout")
    public void logout(HttpServletResponse response) {
        authService.logout(response);
    }

    @GetMapping("/me")
    public AuthDtos.MeResponse me(@AuthenticationPrincipal AuthUser user) {
        return authService.me(user);
    }

    @PutMapping("/profile")
    public AuthDtos.MeResponse updateProfile(@AuthenticationPrincipal AuthUser user,
                                             @Valid @RequestBody AuthDtos.UpdateProfileRequest request) {
        return authService.updateProfile(user, request);
    }
}
