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

package com.finnacorp.controllers.v1.auth.login;

//import com.finnacorp.businessplatform.BusinessPlatformApplication;
//import com.finnacorp.businessplatform.model.Users;
//import com.finnacorp.businessplatform.security.Hash;
//import com.finnacorp.businessplatform.security.TokenGenerator;

import com.finnacorp.MainPlatform;
import com.finnacorp.models.User;
import com.finnacorp.security.Hash;
import com.finnacorp.security.TokenGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.NoSuchAlgorithmException;
import java.security.Principal;
import java.util.HashMap;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/v1/auth")
public class LoginController {
	@Autowired
	private RedisTemplate<String, Object> redisTemplate;

	@PostMapping("/login")
	public Object loginUser(@RequestBody LoginRequest loginRequest, Principal principal) throws NoSuchAlgorithmException {
		if (principal != null) {
			User user = (User) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
			UUID uuid = user.getUuid();

			return new ResponseEntity<>(new HashMap<>() {{
				put("success", false);
				put("error", "You are already logged in.");
				put("i18n", "already_logged_in");
				put("timestamp", System.currentTimeMillis());
			}}, HttpStatus.BAD_REQUEST);
		}

		User user = MainPlatform.mainDatabase.getUserByEmail(loginRequest.getEmail());
		if (user == null || !BCrypt.checkpw(loginRequest.getPassword(), user.getPassword_hash())) {
			return new ResponseEntity<>(new HashMap<>() {{
				put("success", false);
				put("error", "Invalid email or password");
				put("i18n", "invalid_email_or_password");
				put("timestamp", System.currentTimeMillis());
			}}, HttpStatus.UNAUTHORIZED);
		}
//        Boolean isVerified = user.getIs_verified();
//        if (!isVerified) {
//            return new ResponseEntity<>(new HashMap<>() {{
//                put("success", false);
//                put("error", "Account not verified");
//                put("i18n", "account_not_verified");
//                put("timestamp", System.currentTimeMillis());
//            }}, HttpStatus.UNAUTHORIZED);
//        }

		String randomString = TokenGenerator.generateToken();
		String token = Hash.Sha256Hash(randomString);

		// Set the serializer for the RedisTemplate
		redisTemplate.setKeySerializer(new StringRedisSerializer());
		redisTemplate.setHashKeySerializer(new StringRedisSerializer());
		redisTemplate.setHashValueSerializer(new StringRedisSerializer());

		UUID uuid = user.getUuid();
		redisTemplate.opsForHash().put("token:" + token, "uuid", uuid.toString());
		redisTemplate.expire("token:" + token, 1, TimeUnit.HOURS);

		return new ResponseEntity<>(new HashMap<>() {{
			put("success", true);
			put("token", randomString);
			put("i18n", "login_success");
			put("message", "Login successful");
			put("expiresAt", System.currentTimeMillis() + TimeUnit.HOURS.toMillis(1));
			put("timestamp", System.currentTimeMillis());
		}}, HttpStatus.OK);
	}
}