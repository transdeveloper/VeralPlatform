/*
 * Copyright © 2025 TheFinnaCompany Ltd. All rights reserved.
 * This file is proprietary and confidential. By accessing, using, or modifying this file, you agree to the following:
 * 1. All intellectual property rights are owned exclusively by TheFinnaCompany Ltd.
 * 2. This file is intended solely for internal use within TheFinnaCompany Ltd.
 *    Unauthorized distribution, modification, or external use is strictly prohibited.
 * 3. All contributions (code, documentation, etc.) become the sole property of TheFinnaCompany Ltd.
 * 4. Internal confidentiality and non-disclosure agreements fully apply to this file.
 * 5. Any unauthorized use or disclosure may result in legal consequences.
 * For questions or policy clarifications, contact: engineering@finnacloud.com
 */

package com.finnacorp.controllers.common;

import com.finnacorp.Logger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<SimpleApiResponse<Void>> handleValidationExceptions(
            MethodArgumentNotValidException ex, WebRequest request) {
        
        List<SimpleApiResponse.ValidationError> validationErrors = new ArrayList<>();
        
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            validationErrors.add(new SimpleApiResponse.ValidationError(fieldName, errorMessage, "VALIDATION_ERROR"));
        });
        
        log.warn("Validation error: {}", validationErrors);
        return ResponseEntity.badRequest()
                .body(SimpleApiResponse.validationError(validationErrors));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<SimpleApiResponse<Void>> handleConstraintViolation(
            ConstraintViolationException ex, WebRequest request) {
        
        List<SimpleApiResponse.ValidationError> validationErrors = new ArrayList<>();
        Set<ConstraintViolation<?>> violations = ex.getConstraintViolations();
        
        violations.forEach(violation -> {
            validationErrors.add(new SimpleApiResponse.ValidationError(
                    violation.getPropertyPath().toString(),
                    violation.getMessage(),
                    "CONSTRAINT_VIOLATION"));
        });
        
        log.warn("Constraint violation: {}", validationErrors);
        return ResponseEntity.badRequest()
                .body(SimpleApiResponse.validationError(validationErrors));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<SimpleApiResponse<Void>> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex, WebRequest request) {
        
        String error = String.format("Parameter '%s' should be of type %s", 
                ex.getName(), ex.getRequiredType().getSimpleName());
        
        log.warn("Type mismatch error: {}", error);
        return ResponseEntity.badRequest()
                .body(SimpleApiResponse.error(error, "invalid_parameter_type", 400));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<SimpleApiResponse<Void>> handleAuthenticationException(
            AuthenticationException ex, WebRequest request) {
        
        log.warn("Authentication error: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(SimpleApiResponse.error("Authentication failed", "authentication_failed", 401));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<SimpleApiResponse<Void>> handleBadCredentialsException(
            BadCredentialsException ex, WebRequest request) {
        
        log.warn("Bad credentials: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(SimpleApiResponse.error("Invalid credentials", "invalid_credentials", 401));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<SimpleApiResponse<Void>> handleAccessDeniedException(
            AccessDeniedException ex, WebRequest request) {
        
        log.warn("Access denied: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(SimpleApiResponse.error("Access denied", "access_denied", 403));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<SimpleApiResponse<Void>> handleIllegalArgumentException(
            IllegalArgumentException ex, WebRequest request) {
        
        log.warn("Illegal argument: {}", ex.getMessage());
        return ResponseEntity.badRequest()
                .body(SimpleApiResponse.error(ex.getMessage(), "invalid_argument", 400));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<SimpleApiResponse<Void>> handleGenericException(
            Exception ex, WebRequest request) {
        
        log.error("Unexpected error occurred", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(SimpleApiResponse.error("Internal server error", "internal_server_error", 500));
    }
}
