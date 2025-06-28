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

package com.finnacorp.businessplatform;

import com.finnacorp.businessplatform.security.JwtRequestFilter;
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
				accessibleUrls.add("/api/v1/**");
				accessibleUrls.add("/error");
				accessibleUrls.add("/");
				if (!BusinessPlatformApplication.isProduction) {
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