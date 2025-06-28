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

// src/main/java/com/finnacorp/businessplatform/controllers/auth/RegisterController.java

package com.finnacorp.businessplatform.controllers.auth;

import com.finnacorp.businessplatform.BusinessPlatformApplication;
import com.finnacorp.businessplatform.security.TokenGenerator;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.HashMap;
import java.util.UUID;


@RestController
@RequestMapping("/api/v1/auth")
public class RegisterController {
		@Autowired
		private RedisTemplate<String, Object> redisTemplate;

		@Operation(summary = "Register a new user")
		@PostMapping("/register")
		public ResponseEntity<Object> registerUser(@RequestBody RegisterRequest registerRequest, Principal principal) {
				if (principal != null) {
						return new ResponseEntity<>(new HashMap<>() {{
								put("success", false);
								put("error", "You are already logged in.");
								put("i18n", "already_logged_in");
								put("timestamp", System.currentTimeMillis());
						}}, HttpStatus.BAD_REQUEST);
				}
				if (!registerRequest.getPassword().matches("^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[!@£$%^&*()_])(?=\\S+$).{8,}$")) {
						return new ResponseEntity<>(new HashMap<>() {{
								put("success", false);
								put("error", "Password must contain at least one digit, one lowercase letter, one uppercase letter, one special character, and be at least 8 characters long");
								put("i18n", "password_requirements");
								put("timestamp", System.currentTimeMillis());
						}}, HttpStatus.BAD_REQUEST);
				}
				// email must be valid and not contain a plus sign
				if (!registerRequest.getEmail().matches("^[^+@]+@[^+@]+\\.[^+@]+$")) {
						return new ResponseEntity<>(new HashMap<>() {{
								put("success", false);
								put("error", "Invalid email");
								put("i18n", "invalid_email");
								put("timestamp", System.currentTimeMillis());
						}}, HttpStatus.BAD_REQUEST);
				}

				// does email already exist
				if (BusinessPlatformApplication.mainDatabase.getUserByEmail(registerRequest.getEmail()) != null) {
						return new ResponseEntity<>(new HashMap<>() {{
								put("success", false);
								put("error", "Email already exists");
								put("i18n", "email_exists");
								put("timestamp", System.currentTimeMillis());
						}}, HttpStatus.BAD_REQUEST);
				}

				UUID uuid;
				try {
						String verificationCode = TokenGenerator.generateToken().substring(0, 8); // 8 characters
						BusinessPlatformApplication.email.sendEmail(registerRequest.getEmail(), "Verification code", "Your verification code is: " + verificationCode);
						uuid = BusinessPlatformApplication.mainDatabase.createNewUser(
										registerRequest.getUsername(),
										registerRequest.getEmail(),
										registerRequest.getPassword(),
										verificationCode
						);
				} catch (Exception e) {
						return new ResponseEntity<>(new HashMap<>() {{
								put("success", false);
								put("error", e.getMessage());
								put("i18n", "internal_error");
								put("timestamp", System.currentTimeMillis());
						}}, HttpStatus.INTERNAL_SERVER_ERROR);
				}

				if (uuid != null) {
						redisTemplate.opsForHash().put("totp:" + uuid, "timestamp", String.valueOf(System.currentTimeMillis()));
						return new ResponseEntity<>(new HashMap<>() {{
								put("success", true);
								put("uuid", uuid.toString());
								put("i18n", "user_created");
								put("timestamp", System.currentTimeMillis());
						}}, HttpStatus.OK);
				}
				return new ResponseEntity<>(new HashMap<>() {{
						put("success", false);
						put("error", "Error creating user");
						put("i18n", "internal_error");
						put("timestamp", System.currentTimeMillis());
				}}, HttpStatus.INTERNAL_SERVER_ERROR);
		}
}