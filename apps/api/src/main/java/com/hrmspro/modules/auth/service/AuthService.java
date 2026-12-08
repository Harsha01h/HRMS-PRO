package com.hrmspro.modules.auth.service;

import com.hrmspro.modules.auth.dto.AuthSessionResponse;
import com.hrmspro.modules.auth.dto.ForgotPasswordRequest;
import com.hrmspro.modules.auth.dto.LoginRequest;
import com.hrmspro.modules.auth.dto.ResetPasswordRequest;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.mapper.UserMapper;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.security.AuthUserPrincipal;
import com.hrmspro.shared.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordResetService passwordResetService;
    private final PasswordResetNotifier passwordResetNotifier;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
        AuthenticationManager authenticationManager,
        UserRepository userRepository,
        JwtService jwtService,
        RefreshTokenService refreshTokenService,
        PasswordResetService passwordResetService,
        PasswordResetNotifier passwordResetNotifier,
        UserMapper userMapper,
        PasswordEncoder passwordEncoder
    ) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.passwordResetService = passwordResetService;
        this.passwordResetNotifier = passwordResetNotifier;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AuthSessionResponse login(LoginRequest request) {
        AuthUserPrincipal principal = (AuthUserPrincipal) authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.email().trim(), request.password())
        ).getPrincipal();

        return createSession(principal.getUser());
    }

    @Transactional(noRollbackFor = com.hrmspro.shared.exception.ApiException.class)
    public AuthSessionResponse refresh(String refreshToken) {
        User user = refreshTokenService.consumeForRefresh(refreshToken);
        return createSession(user);
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        userRepository.findByEmailIgnoreCase(request.email().trim()).ifPresent(user -> {
            PasswordResetService.IssuedResetToken issued = passwordResetService.issueToken(user);
            passwordResetNotifier.sendPasswordReset(user, issued.rawToken(), issued.expiresAt());
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        User user = passwordResetService.consume(request.token());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(user);
        refreshTokenService.revokeAll(user);
    }

    private AuthSessionResponse createSession(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        RefreshTokenService.TokenValue refreshToken = refreshTokenService.create(user);

        return new AuthSessionResponse(
            accessToken,
            refreshToken.rawToken(),
            jwtService.extractExpiration(accessToken),
            userMapper.toResponse(user)
        );
    }
}
