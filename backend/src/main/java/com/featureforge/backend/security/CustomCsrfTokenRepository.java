package com.featureforge.backend.security;

import com.featureforge.backend.service.CsrfTokenService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.util.Arrays;

@Component
@RequiredArgsConstructor
public class CustomCsrfTokenRepository implements CsrfTokenRepository {

    private static final String COOKIE_NAME = "__Host-XSRF-TOKEN";
    private static final String HEADER_NAME = "X-XSRF-TOKEN";
    private static final String PARAMETER_NAME = "_csrf";

    private final CsrfTokenService csrfTokenService;

    @Value("${csrf.token-expiry:30m}")
    private Duration tokenExpiry;

    private String currentUserIdentifier() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated()) {
            return "anonymous";
        }

        return auth.getName(); // returns the email, via CustomUserDetails.getUsername()
    }
    public CsrfToken createToken(String tokenValue) {
        return new DefaultCsrfToken(
                HEADER_NAME,
                PARAMETER_NAME,
                tokenValue
        );
    }

    @Override
    public CsrfToken generateToken(HttpServletRequest request) {

        String token = csrfTokenService.generateNewCsrfToken(currentUserIdentifier());

        return createToken(token);
    }

    public ResponseCookie buildCookie(@Nullable CsrfToken token) {
        String tokenValue = (token != null) ? token.getToken() : "";

        return ResponseCookie
                .from(COOKIE_NAME, tokenValue)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .sameSite("None")
                .partitioned(true)
                .maxAge(token != null ? tokenExpiry : Duration.ZERO)
                .build();
    }

    @Override
    public void saveToken(@Nullable CsrfToken token, HttpServletRequest request, HttpServletResponse response) {
        response.addHeader(
                HttpHeaders.SET_COOKIE,
                buildCookie(token).toString()
        );
    }

    @Override
    public CsrfToken loadToken(HttpServletRequest request) {

        if (request.getCookies() == null) {
            return null; // No cookie exists
        }

        Cookie csrfCookie = Arrays.stream(request.getCookies())
                .filter(cookie -> COOKIE_NAME.equals(cookie.getName()))
                .findFirst()
                .orElse(null);

        if (csrfCookie == null) {
            return null; // Cookie is missing
        }

        String token = csrfCookie.getValue();

        if (!csrfTokenService.validateCsrfToken(token, currentUserIdentifier())) {
            return null;
        }

        return new DefaultCsrfToken(
                HEADER_NAME,
                PARAMETER_NAME,
                token
        );
    }

}
