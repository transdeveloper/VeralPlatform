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

package com.finnacorp;

import com.finnacorp.security.JwtRequestFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.ArrayList;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
	@Autowired
	private JwtRequestFilter jwtRequestFilter;

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		List<String> accessibleUrls = new ArrayList<>();
		accessibleUrls.add("/health");
		accessibleUrls.add("/v1/auth/**");
		accessibleUrls.add("/v1/restaurant");
		accessibleUrls.add("/v1/restaurant/*");
		accessibleUrls.add("/v1/restaurant*");
		accessibleUrls.add("/v1/restaurant/*/menu");
//		accessibleUrls.add("/v1/**");
		accessibleUrls.add("/error");
		accessibleUrls.add("/");
		if (!MainPlatform.isProduction) {
			accessibleUrls.add("/swagger-ui/*");
			accessibleUrls.add("/api-docs");
			accessibleUrls.add("/api-docs/*");
		}

		http.csrf(csrf -> csrf.disable())
						.authorizeHttpRequests(authorize -> authorize
										.requestMatchers(accessibleUrls.toArray(new String[0])).permitAll()
										.anyRequest().authenticated())
						.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

		http.addFilterBefore(jwtRequestFilter, UsernamePasswordAuthenticationFilter.class);

		return http.build();
	}
}