package com.featureforge.backend.exception;

import com.featureforge.backend.dto.response.ErrorDetails;
import com.featureforge.backend.dto.response.ValidationResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestCookieException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import java.util.List;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.DatabindException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ErrorDetails> handleUserAlreadyExistException(UserAlreadyExistsException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorDetails);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDetails> handleMethodArgumentNotValidException(MethodArgumentNotValidException ex) {

        List<ValidationResponse> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(fieldError -> new ValidationResponse(
                        fieldError.getField(),
                        fieldError.getDefaultMessage()
                ))
                .toList();

        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message("Validation failed")
                .errors(errors)
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorDetails);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorDetails> handleBadCredentialsException(BadCredentialsException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message("Invalid credentials")
                .build();

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorDetails);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorDetails> handleAccessDeniedException(AccessDeniedException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(InsufficientPrivilegesException.class)
    public ResponseEntity<ErrorDetails> handleInsufficientPrivilegesException(InsufficientPrivilegesException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(UserAlreadyMemberException.class)
    public ResponseEntity<ErrorDetails> handleUserAlreadyMemberException(UserAlreadyMemberException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(PendingInvitationAlreadyExistsException.class)
    public ResponseEntity<ErrorDetails> handlePendingInvitationAlreadyExistsException(PendingInvitationAlreadyExistsException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(InvalidInviteTokenException.class)
    public ResponseEntity<ErrorDetails> handleInvalidInviteTokenException(InvalidInviteTokenException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(InvalidInvitationStateException.class)
    public ResponseEntity<ErrorDetails> handleInvalidInvitationStateException(InvalidInvitationStateException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(TokenAlreadyExpiredException.class)
    public ResponseEntity<ErrorDetails> handleTokenAlreadyExpiredException(TokenAlreadyExpiredException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(UnauthorizedInvitationAcceptanceException.class)
    public ResponseEntity<ErrorDetails> handleUnauthorizedInvitationAcceptanceException(UnauthorizedInvitationAcceptanceException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorDetails> handleHttpMessageNotReadableException(HttpMessageNotReadableException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        System.out.println(ex.getCause());

        Throwable cause = ex.getCause();

        if (cause instanceof InvalidFormatException invalidFormatException) {

            String name = invalidFormatException.getPath().isEmpty()
                    ? "unknown"
                    : invalidFormatException.getPath().get(0).getPropertyName();

            return ResponseEntity.status(400)
                    .body(
                            ErrorDetails.builder()
                                    .success(false)
                                    .message("Invalid format for field " + name)
                                    .build()
                    );
        }

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorDetails> handleIllegalStateException(IllegalStateException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(FeatureAlreadyExistsException.class)
    public ResponseEntity<ErrorDetails> handleIllegalStateException(FeatureAlreadyExistsException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorDetails> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException ex) {

        if (ex.getRequiredType() != null && ex.getRequiredType().isEnum()) {

            String message = "Invalid value '" + ex.getValue()
                    + "' for parameter '" + ex.getName() + "'.";

            ErrorDetails errorDetails = ErrorDetails.builder()
                    .success(false)
                    .message(message)
                    .build();

            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
        }

        ErrorDetails errorDetailsGeneral = ErrorDetails.builder()
                .success(false)
                .message("Invalid request parameter.")
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetailsGeneral);
    }

    @ExceptionHandler(InvalidFlowTransitionException.class)
    public ResponseEntity<ErrorDetails> handleInvalidFlowTransitionException(InvalidFlowTransitionException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(FeatureAlreadyActiveException.class)
    public ResponseEntity<ErrorDetails> handleFeatureAlreadyActiveException(FeatureAlreadyActiveException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(UnchangedRolloutPercentageException.class)
    public ResponseEntity<ErrorDetails> handleUnchangedRolloutPercentageException(UnchangedRolloutPercentageException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(FeatureNotEnabledException.class)
    public ResponseEntity<ErrorDetails> handleFeatureNotEnabledException(FeatureNotEnabledException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(InvalidFeatureStatusException.class)
    public ResponseEntity<ErrorDetails> handleInvalidFeatureStatusException(InvalidFeatureStatusException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(FeatureNotFoundException.class)
    public ResponseEntity<ErrorDetails> handleFeatureNotFoundException(FeatureNotFoundException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(WorkspaceAlreadyExistsException.class)
    public ResponseEntity<ErrorDetails> handleWorkspaceAlreadyExistsException(WorkspaceAlreadyExistsException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(UserNotInWorkspaceException.class)
    public ResponseEntity<ErrorDetails> handleUserNotInWorkspaceException(UserNotInWorkspaceException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(UserDoesNotExistException.class)
    public ResponseEntity<ErrorDetails> handleUserDoesNotExistException(UserDoesNotExistException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(CannotRemoveLastAdminException.class)
    public ResponseEntity<ErrorDetails> handleCannotRemoveLastAdminException(CannotRemoveLastAdminException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(CannotLeaveWorkspaceException.class)
    public ResponseEntity<ErrorDetails> handleCannotLeaveWorkspaceException(CannotLeaveWorkspaceException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(FeatureInProductionException.class)
    public ResponseEntity<ErrorDetails> handleFeatureInProductionException(FeatureInProductionException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(EmailSendingException.class)
    public ResponseEntity<ErrorDetails> handleEmailSendingException(EmailSendingException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(WorkspaceInvitationNotFoundException.class)
    public ResponseEntity<ErrorDetails> handleWorkspaceInvitationNotFoundException(WorkspaceInvitationNotFoundException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(InvalidApiKeyException.class)
    public ResponseEntity<ErrorDetails> handleInvalidApiKeyException(InvalidApiKeyException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(FeatureAlreadyDisabledException.class)
    public ResponseEntity<ErrorDetails> handleFeatureAlreadyDisabledException(FeatureAlreadyDisabledException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(InvalidCurrentPasswordException.class)
    public ResponseEntity<ErrorDetails> handleInvalidCurrentPasswordException(InvalidCurrentPasswordException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(InvalidScheduleStatusException.class)
    public ResponseEntity<ErrorDetails> handleInvalidScheduleStatusException(InvalidScheduleStatusException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(InvalidPasswordResetTokenException.class)
    public ResponseEntity<ErrorDetails> handleInvalidPasswordResetTokenException(InvalidPasswordResetTokenException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(PasswordResetRequestTooFrequentException.class)
    public ResponseEntity<ErrorDetails> handlePasswordResetRequestTooFrequentException(PasswordResetRequestTooFrequentException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler(PasswordUnchangedException.class)
    public ResponseEntity<ErrorDetails> handlePasswordUnchangedException(PasswordUnchangedException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDetails);
    }

    @ExceptionHandler({RefreshTokenNotFoundException.class, InvalidRefreshTokenException.class})
    public ResponseEntity<ErrorDetails> handleRefreshTokenException(RuntimeException ex) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(ex.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorDetails);
    }

    @ExceptionHandler(MissingRequestCookieException.class)
    public ResponseEntity<ErrorDetails> handleMissingRequestCookieException(MissingRequestCookieException ex) {
        boolean isRefreshCookie = "__Secure-REFRESH-TOKEN".equals(ex.getCookieName());
        HttpStatus status = isRefreshCookie ? HttpStatus.UNAUTHORIZED : HttpStatus.BAD_REQUEST;
        String message = isRefreshCookie
                ? "Refresh token is missing"
                : "Missing required cookie: " + ex.getCookieName();

        ErrorDetails errorDetails = ErrorDetails.builder()
                .success(false)
                .message(message)
                .build();

        return ResponseEntity.status(status).body(errorDetails);
    }


}
