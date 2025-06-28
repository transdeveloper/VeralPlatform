/*
 * Copyright (c) 2024 TheFinnaCompany Ltd. All rights reserved.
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
import com.finnacorp.businessplatform.security.Hash;
import com.finnacorp.businessplatform.model.Users;
import com.finnacorp.businessplatform.security.TokenGenerator;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.web.bind.annotation.*;

import java.security.NoSuchAlgorithmException;
import java.security.Principal;
import java.util.HashMap;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/v1/auth")
public class LoginController {
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Operation(summary = "Login using email and password")
    @PostMapping("/login")
    public Object loginUser(@RequestBody LoginRequest loginRequest, Principal principal) throws NoSuchAlgorithmException {
        if (principal != null) {
//            Users user = (Users) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
//            UUID uuid = user.getUuid();
            return new ResponseEntity<>(new HashMap<>() {{
                put("success", false);
                put("error", "You are already logged in.");
                put("i18n", "already_logged_in");
                put("timestamp", System.currentTimeMillis());
            }}, HttpStatus.BAD_REQUEST);
        }

        Users user = BusinessPlatformApplication.mainDatabase.getUserByEmail(loginRequest.getEmail());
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
            put("timestamp", System.currentTimeMillis());
        }}, HttpStatus.OK);
    }
}