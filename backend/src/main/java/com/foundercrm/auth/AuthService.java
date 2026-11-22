package com.foundercrm.auth;

import com.foundercrm.common.ApiException;
import com.foundercrm.common.Text;
import com.foundercrm.security.AuthUser;
import com.foundercrm.security.CookieService;
import com.foundercrm.security.JwtService;
import com.foundercrm.workspace.WorkspaceService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    public static final String DEMO_EMAIL = "alex@lumenpath.dev";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CookieService cookies;
    private final WorkspaceService workspaces;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService,
                       CookieService cookies, WorkspaceService workspaces) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.cookies = cookies;
        this.workspaces = workspaces;
    }

    @Transactional
    public AuthDtos.MeResponse register(AuthDtos.RegisterRequest request, HttpServletResponse response) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account with that email already exists.");
        }
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        users.save(user);
        workspaces.createForOwner(user, request.workspaceName());
        startSession(user, response);
        return me(new AuthUser(user.getId(), user.getEmail(), user.getFullName()));
    }

    @Transactional(readOnly = true)
    public AuthDtos.MeResponse login(AuthDtos.LoginRequest request, HttpServletResponse response) {
        UserEntity user = users.findByEmailIgnoreCase(request.email().trim())
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(() -> ApiException.unauthorized("Email or password is incorrect."));
        startSession(user, response);
        return me(new AuthUser(user.getId(), user.getEmail(), user.getFullName()));
    }

    @Transactional(readOnly = true)
    public AuthDtos.MeResponse demo(HttpServletResponse response) {
        UserEntity user = users.findByEmailIgnoreCase(DEMO_EMAIL)
                .orElseThrow(() -> ApiException.unavailable("The demo workspace is not ready yet. Restart the API with DEMO_SEED=true."));
        startSession(user, response);
        return me(new AuthUser(user.getId(), user.getEmail(), user.getFullName()));
    }

    public void logout(HttpServletResponse response) {
        cookies.clearSession(response);
    }

    @Transactional(readOnly = true)
    public AuthDtos.MeResponse me(AuthUser principal) {
        if (principal == null) {
            throw ApiException.unauthorized("Sign in required.");
        }
        UserEntity user = users.findById(principal.id()).orElseThrow(() -> ApiException.unauthorized("Sign in required."));
        return new AuthDtos.MeResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                workspaces.listFor(new AuthUser(user.getId(), user.getEmail(), user.getFullName())));
    }

    @Transactional
    public AuthDtos.MeResponse updateProfile(AuthUser principal, AuthDtos.UpdateProfileRequest request) {
        if (principal == null) {
            throw ApiException.unauthorized("Sign in required.");
        }
        UserEntity user = users.findById(principal.id()).orElseThrow(() -> ApiException.unauthorized("Sign in required."));
        user.setFullName(request.fullName().trim());
        String password = Text.blankToNull(request.password());
        if (password != null) {
            user.setPasswordHash(passwordEncoder.encode(password));
        }
        return me(new AuthUser(user.getId(), user.getEmail(), user.getFullName()));
    }

    private void startSession(UserEntity user, HttpServletResponse response) {
        cookies.writeSession(response, jwtService.issueSession(user.getId(), user.getEmail()));
    }
}
