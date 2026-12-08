package com.example.kindergarten.auth;

import com.example.kindergarten.domain.AppUser;
import com.example.kindergarten.domain.RefreshToken;
import com.example.kindergarten.repository.AppUserRepository;
import com.example.kindergarten.repository.RefreshTokenRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

@Service
public class AuthService {
    private static final java.time.Duration REFRESH_TOKEN_TTL = java.time.Duration.ofDays(30);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AppUserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthService(
            AppUserRepository users,
            RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    @Transactional
    public TokenPair login(String email, String password) {
        AppUser user = users.findByEmailIgnoreCase(email.trim())
                .filter(candidate -> candidate.getStatus() == AppUser.Status.ACTIVE)
                .filter(candidate -> candidate.getPasswordHash() != null
                        && passwordEncoder.matches(password, candidate.getPasswordHash()))
                .orElseThrow(this::invalidCredentials);
        return issueTokens(user);
    }

    @Transactional
    public TokenPair refresh(String rawRefreshToken) {
        RefreshToken oldToken = refreshTokens.findByTokenHashForUpdate(hash(rawRefreshToken))
                .orElseThrow(this::invalidCredentials);
        Instant now = Instant.now();
        if (oldToken.getRevokedAt() != null || !oldToken.getExpiresAt().isAfter(now)
                || oldToken.getUser().getStatus() != AppUser.Status.ACTIVE) {
            throw invalidCredentials();
        }

        oldToken.setRevokedAt(now);
        return issueTokens(oldToken.getUser());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokens.findByTokenHash(hash(rawRefreshToken))
                .filter(token -> token.getRevokedAt() == null)
                .ifPresent(token -> token.setRevokedAt(Instant.now()));
    }

    private TokenPair issueTokens(AppUser user) {
        byte[] random = new byte[32];
        SECURE_RANDOM.nextBytes(random);
        String rawRefreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        refreshTokens.save(new RefreshToken(user, hash(rawRefreshToken), Instant.now().plus(REFRESH_TOKEN_TTL)));
        return new TokenPair(jwtTokenService.createAccessToken(user), rawRefreshToken,
                jwtTokenService.getAccessTokenTtl().toSeconds());
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials or refresh token");
    }

    public record TokenPair(String accessToken, String refreshToken, long expiresIn) {
    }
}
