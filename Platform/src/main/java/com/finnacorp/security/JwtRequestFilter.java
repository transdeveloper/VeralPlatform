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

package com.finnacorp.security;

import com.finnacorp.MainPlatform;
import com.finnacorp.models.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.UUID;

@Component
public class JwtRequestFilter extends OncePerRequestFilter {
	private final HashOperations<String, Object, Object> hashOperations;

	public JwtRequestFilter(RedisTemplate<String, String> redisTemplate) {
		this.hashOperations = redisTemplate.opsForHash();
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
					throws ServletException, IOException {
		final String authorizationHeader = request.getHeader("Authorization");

		String jwt = null;
		UUID uuid = null;

		if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
			jwt = authorizationHeader.substring(7);
			try {
				uuid = extractUsername(jwt); // Implement this method to extract username from JWT
			} catch (NoSuchAlgorithmException e) {
				throw new RuntimeException(e);
			}
		}

		// add Access-Control-Allow-Origin header
		response.setHeader("Access-Control-Allow-Origin", "*");
//		Access-Control-Allow-Headers: Content-Type
		response.setHeader("Access-Control-Allow-Headers", "Access-Control-Allow-Headers, Origin,Accept, X-Requested-With, Content-Type, Access-Control-Request-Method, Access-Control-Request-Headers");
		//Access-Control-Allow-Credentials
		response.setHeader("Access-Control-Allow-Credentials", "true");
		//Access-Control-Allow-Methods
		response.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");

		if (uuid != null && SecurityContextHolder.getContext().getAuthentication() == null) {
			User user = MainPlatform.mainDatabase.getUserByUUID(uuid);
			if (user == null) {
				response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "User not verified");
				return;
			}
			UsernamePasswordAuthenticationToken usernamePasswordAuthenticationToken =
							new UsernamePasswordAuthenticationToken(user, null, null);
			usernamePasswordAuthenticationToken
							.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
			SecurityContextHolder.getContext().setAuthentication(usernamePasswordAuthenticationToken);
			request.setAttribute("uuid", user.getUuid());
		}
		chain.doFilter(request, response);
	}

	private UUID extractUsername(String jwt) throws NoSuchAlgorithmException {
		String hashedJwt = Hash.Sha256Hash(jwt);
		Map<Object, Object> hash = hashOperations.entries(String.format("token:%s", hashedJwt));
		if (hash.isEmpty()) {
			return null;
		}
		return UUID.fromString((String) hash.get("uuid"));
	}
}