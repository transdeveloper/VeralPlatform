/*
 * Copyright (c) 2025 TheFinnaCompany Ltd. All rights reserved.
 *
 * By accessing, using, or modifying this file, you acknowledge and agree that:
 * 1. All intellectual property rights, including copyright, are owned by TheFinnaCompany Ltd.
 * 2. This file is intended for internal use only within TheFinnaCompany Ltd, and any unauthorized use, distribution, or modification is prohibited.
 * 3. Any contributions made to this file, whether through code, documentation, or other content, are considered the exclusive property of TheFinnaCompany Ltd.
 * 4. Internal agreements, including confidentiality and non-disclosure obligations, apply to all use of this file.
 * 5. Unauthorized disclosure or use of this file outside of TheFinnaCompany Ltd may result in legal consequences.
 *
 * For inquiries or clarifications, please refer to the internal policies or contact corp@finnacloud.net
 */

package com.finnacorp.businessplatform.controllers.auth;

import com.finnacorp.businessplatform.BusinessPlatformApplication;
import com.finnacorp.businessplatform.model.Users;
import com.finnacorp.businessplatform.security.TokenGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.HashMap;

@RestController
@RequestMapping("/api/v1/verify")
public class EmailVerificationController {

		@Autowired
		private RedisTemplate<String, Object> redisTemplate;

		@GetMapping("/{code}")
		public ResponseEntity<?> verifyUser(@PathVariable("code") String code, Principal principal) {
				if (principal == null) {
						return errorResponse("You are not authorized to perform this action", "unauthorized_action", HttpStatus.UNAUTHORIZED);
				}

				Users user = getUserFromPrincipal(principal);
				if (user == null) {
						return errorResponse("User not found", "user_not_found", HttpStatus.NOT_FOUND);
				}

				if (user.getIs_verified()) {
						return errorResponse("Already verified", "user_already_verified", HttpStatus.BAD_REQUEST);
				}

				if (isInvalidCode(code, user.getVerification_code())) {
						return errorResponse("Invalid verification code", "invalid_verification_code", HttpStatus.BAD_REQUEST);
				}

				try {
						BusinessPlatformApplication.mainDatabase.setIsVerified(user.getUuid(), true);
				} catch (Exception e) {
						return handleDatabaseException(e);
				}

				return successResponse("User verified", "user_verified");
		}

		@PostMapping("/resend")
		public ResponseEntity<?> resendVerificationCode(Principal principal) {
				if (principal == null) {
						return errorResponse("You are not authorized to perform this action", "unauthorized_action", HttpStatus.UNAUTHORIZED);
				}

				Users user = getUserFromPrincipal(principal);
				if (user == null) {
						return errorResponse("User not found", "user_not_found", HttpStatus.NOT_FOUND);
				}

				if (user.getIs_verified()) {
						return errorResponse("Already verified", "user_already_verified", HttpStatus.BAD_REQUEST);
				}

				String redisKey = "totp:" + user.getUuid();
				String lastRequest = (String) redisTemplate.opsForHash().get(redisKey, "timestamp");

				if (lastRequest != null && System.currentTimeMillis() - Long.parseLong(lastRequest) < 60 * 1000) {
						long nextRequest = (Long.parseLong(lastRequest) + 60 * 1000 - System.currentTimeMillis()) / 1000;
						return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(new HashMap<>() {{
								put("success", false);
								put("error", "You can only request a verification code every 1 minute");
								put("next_request", nextRequest);
								put("i18n", "verification_code_limit");
						}});
				}

				String verificationCode = TokenGenerator.generateToken().substring(0, 8);
				try {
						BusinessPlatformApplication.email.sendEmail(user.getEmail(), "Verification Code", "Your verification code is: " + verificationCode);
						BusinessPlatformApplication.mainDatabase.setVerificationCode(user.getUuid(), verificationCode);
						redisTemplate.opsForHash().put(redisKey, "timestamp", String.valueOf(System.currentTimeMillis()));
				} catch (Exception e) {
						return errorResponse(e.getMessage(), "internal_error", HttpStatus.INTERNAL_SERVER_ERROR);
				}

				return successResponse("Verification code sent", "verification_code_sent");
		}

		private boolean isInvalidCode(String code, String verificationCode) {
				return code == null || code.isEmpty() || code.length() != 8 || !code.equals(verificationCode);
		}

		private Users getUserFromPrincipal(Principal principal) {
				if (principal instanceof UsernamePasswordAuthenticationToken token) {
						return (Users) token.getPrincipal();
				}
				return null;
		}

		private ResponseEntity<?> errorResponse(String error, String i18n, HttpStatus status) {
				return ResponseEntity.status(status).body(new HashMap<>() {{
						put("success", false);
						put("error", error);
						put("i18n", i18n);
				}});
		}

		private ResponseEntity<?> handleDatabaseException(Exception e) {
				if (e.getMessage().contains("user_not_found")) {
						return errorResponse("User not found", "user_not_found", HttpStatus.NOT_FOUND);
				}
				return errorResponse("Error setting isVerified", "error_setting_is_verified", HttpStatus.INTERNAL_SERVER_ERROR);
		}

		private ResponseEntity<?> successResponse(String message, String i18n) {
				return ResponseEntity.ok(new HashMap<>() {{
						put("success", true);
						put("message", message);
						put("i18n", i18n);
				}});
		}
}
