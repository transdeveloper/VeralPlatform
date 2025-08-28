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

package com.finnacorp.controllers;

import com.finnacorp.MainPlatform;
import com.finnacorp.controllers.common.SimpleApiResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("")
public class IndexController {
	
	@GetMapping(value = "", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<SimpleApiResponse<Map<String, Object>>> index() {
		String runtimeMode = MainPlatform.isProduction ? "production" : "development";
		String applicationVersion = MainPlatform.buildVersion;
		
		Map<String, Object> appInfo = Map.of(
			"status", "ok",
			"runtime-mode", runtimeMode,
			"application-author", "TheFinnaCompany Ltd",
			"application-name", "Veral Platform",
			"application-version", applicationVersion,
			"timestamp", Instant.now()
		);
		
		return ResponseEntity.ok(SimpleApiResponse.success(appInfo, "Application is running"));
	}
}