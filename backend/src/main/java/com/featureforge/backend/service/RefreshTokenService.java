package com.featureforge.backend.service;

import com.featureforge.backend.dto.RefreshTokenResult;
import com.featureforge.backend.entity.RefreshToken;
import com.featureforge.backend.entity.User;
import com.featureforge.backend.enums.RefreshTokenStatus;
import com.featureforge.backend.exception.InvalidRefreshTokenException;
import com.featureforge.backend.exception.RefreshTokenNotFoundException;
import com.featureforge.backend.exception.UserDoesNotExistException;
import com.featureforge.backend.repository.RefreshTokenRepository;
import com.featureforge.backend.repository.UserRepository;
import com.featureforge.backend.util.HashingUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final HashingUtil hashingUtil;
    private final JwtService jwtService;
    private final CsrfTokenService csrfTokenService;
    private final UserRepository userRepository;

    @Value("${jwt.refresh-token-expiry:7d}")
    private Duration refreshTokenExpiry;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private String generateOpaqueToken() {
        byte[] randomBytes = new byte[32];

        SECURE_RANDOM.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    public String generateRefreshToken(Integer userId) {

        String rawToken = generateOpaqueToken();
        String tokenHash = hashingUtil.hash(rawToken);

        RefreshToken refreshToken = RefreshToken.builder()
                .userId(userId)
                .tokenHash(tokenHash)
                .status(RefreshTokenStatus.ACTIVE)
                .expiresAt(Instant.now().plus(refreshTokenExpiry))
                .build();

        refreshTokenRepository.save(refreshToken);

        return rawToken;
    }

    @Transactional
    public RefreshTokenResult refreshToken(String rawRefreshToken) {

        String hashRefreshToken = hashingUtil.hash(rawRefreshToken);

        RefreshToken refreshToken = refreshTokenRepository
                .findByTokenHash(hashRefreshToken)
                .orElseThrow(
                        () -> new RefreshTokenNotFoundException("Invalid refresh token")
                );

        if (refreshToken.getStatus() != RefreshTokenStatus.ACTIVE)
            throw new InvalidRefreshTokenException("Refresh token has been revoked");

        if (!refreshToken.getExpiresAt().isAfter(Instant.now()))
            throw new InvalidRefreshTokenException("Refresh token has expired");

        User currentUser = userRepository.findById(refreshToken.getUserId())
                .orElseThrow(() -> new UserDoesNotExistException(
                        "User not found"));

        refreshToken.setStatus(RefreshTokenStatus.REVOKED);

        String newAccessToken = jwtService.generateJWTToken(currentUser.getEmail());
        String newRefreshToken = generateRefreshToken(currentUser.getId());
        String newCsrfToken = csrfTokenService.generateNewCsrfToken(currentUser.getEmail());

        return new RefreshTokenResult(
                newAccessToken,
                newRefreshToken,
                newCsrfToken
        );

    }
}
