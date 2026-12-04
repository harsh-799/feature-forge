package com.featureforge.backend.controller;

import com.featureforge.backend.dto.RefreshTokenResult;
import com.featureforge.backend.dto.request.*;
import com.featureforge.backend.dto.response.*;
import com.featureforge.backend.service.AuthService;
import com.featureforge.backend.service.CsrfTokenService;
import com.featureforge.backend.service.RefreshTokenService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@AllArgsConstructor
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final CsrfTokenService csrfTokenService;
    private final RefreshTokenService refreshTokenService;

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> registerUser(@Valid @RequestBody RegisterRequest registerRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(registerRequest));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> loginUser(@Valid @RequestBody LoginRequest loginRequest) {

        LoginResponse loginResponse = authService.login(loginRequest);

        ResponseCookie accessCookie = ResponseCookie
                .from("__Host-ACCESS-TOKEN", loginResponse.getAccessToken())
                .httpOnly(true)
                .secure(true)
                .path("/")
                .sameSite("None")
                .partitioned(true)
                .maxAge(Duration.ofMinutes(15))
                .build();

        ResponseCookie refreshCookie = ResponseCookie
                .from("__Secure-REFRESH-TOKEN", loginResponse.getRefreshToken())
                .httpOnly(true)
                .secure(true)
                .path("/auth/refresh")
                .sameSite("None")
                .partitioned(true)
                .maxAge(Duration.ofDays(7))
                .build();

        LoginResponse response = LoginResponse.builder()
                .status(loginResponse.isStatus())
                .message(loginResponse.getMessage())
                .fullName(loginResponse.getFullName())
                .email(loginResponse.getEmail())
                .build();

        return ResponseEntity
                .status(HttpStatus.OK)
                .header(HttpHeaders.SET_COOKIE, accessCookie.toString())
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .body(response);
    }

    @PatchMapping("/change-password")
    public ResponseEntity<ChangePasswordResponse> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        return ResponseEntity.status(HttpStatus.OK).body(authService.changePassword(request));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ResetPasswordResponse> forgotPassword(@RequestParam @NotBlank @Email String email) {
        ResetPasswordResponse resp = authService.generateToken(email);
        return ResponseEntity.status(HttpStatus.OK).body(resp);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ResetPasswordResponse> validateTokenAndResetPassword(
            @RequestBody ResetPasswordRequest resetPasswordRequest,
            @RequestParam(name = "token") String token) {
        ResetPasswordResponse resp = authService.resetPassword(resetPasswordRequest, token);
        return ResponseEntity.status(HttpStatus.OK).body(resp);
    }

    @GetMapping("/csrf")
    public ResponseEntity<CsrfTokenResponse> generateCsrfToken(CsrfToken csrfToken) {
        return ResponseEntity.ok(
                new CsrfTokenResponse(csrfToken.getToken())
        );
    }

    @PostMapping("/refresh")
    public ResponseEntity<RefreshResponse> refresh(
            @CookieValue("__Secure-REFRESH-TOKEN") String refreshToken) {

        RefreshTokenResult tokenResponse =
                refreshTokenService.refreshToken(refreshToken);

        ResponseCookie accessCookie = ResponseCookie
                .from("__Host-ACCESS-TOKEN", tokenResponse.getAccessToken())
                .httpOnly(true)
                .secure(true)
                .path("/")
                .sameSite("None")
                .partitioned(true)
                .maxAge(Duration.ofMinutes(15))
                .build();

        ResponseCookie refreshCookie = ResponseCookie
                .from("__Secure-REFRESH-TOKEN", tokenResponse.getRefreshToken())
                .httpOnly(true)
                .secure(true)
                .path("/auth/refresh")
                .sameSite("None")
                .partitioned(true)
                .maxAge(Duration.ofDays(7))
                .build();

        RefreshResponse response = new RefreshResponse(
                true,
                "Tokens refreshed successfully"
        );

        return ResponseEntity
                .ok()
                .header(HttpHeaders.SET_COOKIE, accessCookie.toString())
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .body(response);
    }


}
