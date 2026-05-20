package com.omnistock.shared.service;

import com.omnistock.shared.domain.AuditActionType;
import com.omnistock.shared.domain.AuditRecord;
import com.omnistock.shared.domain.Role;
import com.omnistock.shared.domain.User;
import com.omnistock.shared.dto.LoginRequest;
import com.omnistock.shared.dto.RefreshTokenRequest;
import com.omnistock.shared.dto.SignupRequest;
import com.omnistock.shared.dto.TokenPair;
import com.omnistock.shared.exception.EmailAlreadyExistsException;
import com.omnistock.shared.exception.TokenRevokedException;
import com.omnistock.shared.mapper.UserMapper;
import com.omnistock.shared.dto.UserResponse;
import com.omnistock.shared.repository.AuditRecordRepository;
import com.omnistock.shared.repository.UserRepository;
import com.omnistock.shared.security.JwtTokenProvider;
import com.omnistock.shared.security.TokenBlacklistService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Set;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistService tokenBlacklistService;
    private final AuditRecordRepository auditRecordRepository;
    private final UserMapper userMapper;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider,
                       TokenBlacklistService tokenBlacklistService,
                       AuditRecordRepository auditRecordRepository,
                       UserMapper userMapper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.tokenBlacklistService = tokenBlacklistService;
        this.auditRecordRepository = auditRecordRepository;
        this.userMapper = userMapper;
    }

    @Transactional
    public UserResponse signup(SignupRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException(request.email());
        }

        User user = new User(request.email(), passwordEncoder.encode(request.password()), request.fullName());
        user.setRoles(Set.of(Role.STAFF));
        userRepository.save(user);

        AuditRecord audit = AuditRecord.create(user, AuditActionType.CREATE, "User", user.getId());
        auditRecordRepository.save(audit);

        return userMapper.toResponse(user);
    }

    @Transactional(readOnly = true)
    public TokenPair login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new org.springframework.security.authentication.BadCredentialsException("Invalid email or password"));

        if (!user.isActive()) {
            throw new org.springframework.security.authentication.DisabledException("Account is deactivated");
        }

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new org.springframework.security.authentication.BadCredentialsException("Invalid email or password");
        }

        Integer currentVersion = tokenBlacklistService.getTokenVersion(user.getEmail());
        if (currentVersion != null && currentVersion > user.getTokenVersion()) {
            throw new TokenRevokedException();
        }

        String accessToken = jwtTokenProvider.generateAccessToken(user);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user);

        return new TokenPair(accessToken, refreshToken);
    }

    @Transactional
    public TokenPair refresh(RefreshTokenRequest request) {
        String refreshToken = request.refreshToken();

        if (!jwtTokenProvider.validateToken(refreshToken)) {
            throw new org.springframework.security.authentication.BadCredentialsException("Invalid refresh token");
        }

        String email = jwtTokenProvider.getEmailFromToken(refreshToken);
        int tokenVersion = jwtTokenProvider.getTokenVersionFromToken(refreshToken);
        String jti = jwtTokenProvider.getJtiFromToken(refreshToken);

        Integer currentVersion = tokenBlacklistService.getTokenVersion(email);
        if (currentVersion != null && currentVersion > tokenVersion) {
            throw new TokenRevokedException();
        }

        if (tokenBlacklistService.isTokenBlacklisted(jti)) {
            throw new TokenRevokedException();
        }

        User user = userRepository.findByEmailAndIsActiveTrue(email)
                .orElseThrow(() -> new org.springframework.security.authentication.BadCredentialsException("User not found"));

        String newAccessToken = jwtTokenProvider.generateAccessToken(user);
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(user);

        tokenBlacklistService.blacklistRefreshToken(jti, Duration.ofMillis(jwtTokenProvider.getExpirationFromToken(refreshToken)));

        return new TokenPair(newAccessToken, newRefreshToken);
    }

    @Transactional
    public void logout(String refreshToken) {
        String token = refreshToken.startsWith("Bearer ") ? refreshToken.substring(7) : refreshToken;

        if (!jwtTokenProvider.validateToken(token)) {
            return;
        }

        String email = jwtTokenProvider.getEmailFromToken(token);
        String jti = jwtTokenProvider.getJtiFromToken(token);
        long remainingTtl = jwtTokenProvider.getExpirationFromToken(token);

        tokenBlacklistService.blacklistRefreshToken(jti, Duration.ofMillis(remainingTtl));
        tokenBlacklistService.incrementTokenVersion(email);

        userRepository.findByEmail(email).ifPresent(user -> {
            user.incrementTokenVersion();
            userRepository.save(user);
        });
    }
}
