package com.featureforge.backend.controller;

import com.featureforge.backend.dto.RefreshTokenResult;
import com.featureforge.backend.entity.RefreshToken;
import com.featureforge.backend.entity.User;
import com.featureforge.backend.enums.RefreshTokenStatus;
import com.featureforge.backend.repository.RefreshTokenRepository;
import com.featureforge.backend.repository.UserRepository;
import com.featureforge.backend.security.CustomCsrfTokenRepository;
import com.featureforge.backend.service.AuthService;
import com.featureforge.backend.service.CsrfTokenService;
import com.featureforge.backend.service.JwtService;
import com.featureforge.backend.service.RefreshTokenService;
import com.featureforge.backend.util.HashingUtil;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerRefreshTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthService authService;

    private HashingUtil hashingUtil;
    private CsrfTokenService csrfTokenService;
    private CustomCsrfTokenRepository csrfTokenRepository;
    private RefreshTokenService refreshTokenService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        hashingUtil = new HashingUtil();
        csrfTokenService = new CsrfTokenService(hashingUtil);
        ReflectionTestUtils.setField(csrfTokenService, "CSRF_SECRET_KEY", "test-csrf-secret-key-32-chars-min");
        ReflectionTestUtils.setField(csrfTokenService, "tokenExpiry", Duration.ofMinutes(30));

        csrfTokenRepository = new CustomCsrfTokenRepository(csrfTokenService);
        ReflectionTestUtils.setField(csrfTokenRepository, "tokenExpiry", Duration.ofMinutes(30));

        refreshTokenService = new RefreshTokenService(
                refreshTokenRepository,
                hashingUtil,
                jwtService,
                csrfTokenService,
                userRepository
        );
        ReflectionTestUtils.setField(refreshTokenService, "refreshTokenExpiry", Duration.ofDays(7));

        AuthController authController = new AuthController(authService, csrfTokenRepository, refreshTokenService);
        ReflectionTestUtils.setField(authController, "accessTokenExpiry", Duration.ofMinutes(15));
        ReflectionTestUtils.setField(authController, "refreshTokenExpiry", Duration.ofDays(7));

        mockMvc = MockMvcBuilders.standaloneSetup(authController).build();
    }

    @Test
    void refreshTokenGeneratesUserBoundCsrfToken() {
        String rawRefreshToken = "raw-refresh-token";
        String tokenHash = hashingUtil.hash(rawRefreshToken);
        User user = User.builder()
                .id(42)
                .email("alice@example.com")
                .fullname("Alice")
                .password("encoded")
                .build();
        RefreshToken storedToken = RefreshToken.builder()
                .id(1L)
                .userId(42)
                .tokenHash(tokenHash)
                .status(RefreshTokenStatus.ACTIVE)
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        when(refreshTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(storedToken));
        when(userRepository.findById(42)).thenReturn(Optional.of(user));
        when(jwtService.generateJWTToken("alice@example.com")).thenReturn("new-jwt-access-token");
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        RefreshTokenResult result = refreshTokenService.refreshToken(rawRefreshToken);

        assertEquals(RefreshTokenStatus.REVOKED, storedToken.getStatus());
        assertEquals("new-jwt-access-token", result.getAccessToken());
        assertNotNull(result.getRefreshToken());
        assertNotNull(result.getCsrfToken());
        assertTrue(csrfTokenService.validateCsrfToken(result.getCsrfToken(), "alice@example.com"));
        assertFalse(csrfTokenService.validateCsrfToken(result.getCsrfToken(), "anonymous"));
    }

    @Test
    void refreshEndpointSetsCsrfCookieAndReturnsCsrfTokenInBody() throws Exception {
        String rawRefreshToken = "raw-refresh-token";
        String tokenHash = hashingUtil.hash(rawRefreshToken);
        User user = User.builder()
                .id(42)
                .email("alice@example.com")
                .fullname("Alice")
                .password("encoded")
                .build();
        RefreshToken storedToken = RefreshToken.builder()
                .id(1L)
                .userId(42)
                .tokenHash(tokenHash)
                .status(RefreshTokenStatus.ACTIVE)
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        when(refreshTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(storedToken));
        when(userRepository.findById(42)).thenReturn(Optional.of(user));
        when(jwtService.generateJWTToken("alice@example.com")).thenReturn("new-jwt-access-token");
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));

        MvcResult mvcResult = mockMvc.perform(
                        post("/auth/refresh")
                                .cookie(new Cookie("__Secure-REFRESH-TOKEN", rawRefreshToken))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.csrfToken").isNotEmpty())
                .andReturn();

        List<String> setCookies = mvcResult.getResponse().getHeaders(HttpHeaders.SET_COOKIE);
        assertEquals(3, setCookies.size());

        String csrfCookieHeader = setCookies.stream()
                .filter(header -> header.startsWith("__Host-XSRF-TOKEN="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing __Host-XSRF-TOKEN Set-Cookie header"));

        assertTrue(csrfCookieHeader.contains("HttpOnly"));
        assertTrue(csrfCookieHeader.contains("Secure"));
        assertTrue(csrfCookieHeader.contains("Path=/"));
        assertTrue(csrfCookieHeader.contains("SameSite=None"));
        assertTrue(csrfCookieHeader.contains("Partitioned"));

        String cookieTokenValue = csrfCookieHeader.substring("__Host-XSRF-TOKEN=".length()).split(";", 2)[0];
        assertTrue(csrfTokenService.validateCsrfToken(cookieTokenValue, "alice@example.com"));
        assertTrue(mvcResult.getResponse().getContentAsString().contains(cookieTokenValue));
    }
}
