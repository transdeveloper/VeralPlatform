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

// src/main/java/com/finnacorp/businessplatform/controllers/auth/RegisterController.java

package com.finnacorp.controllers.v1.auth.register;

import com.finnacorp.MainPlatform;
import com.finnacorp.security.TokenGenerator;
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
@RequestMapping("/v1/auth")
public class RegisterController {
	@Autowired
	private RedisTemplate<String, Object> redisTemplate;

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
		if (MainPlatform.mainDatabase.getUserByEmail(registerRequest.getEmail()) != null) {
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
			System.out.println("Verification code for " + registerRequest.getEmail() + ": " + verificationCode);
//			BusinessPlatformApplication.email.sendEmail(registerRequest.getEmail(), "Verification code", "Your verification code is: " + verificationCode);
			uuid = MainPlatform.mainDatabase.createNewUser(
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