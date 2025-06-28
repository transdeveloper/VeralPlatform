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

package com.finnacorp.businessplatform.controllers;

import com.finnacorp.businessplatform.BusinessPlatformApplication;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("")
public class IndexController {
		@GetMapping(value = "", produces = MediaType.APPLICATION_JSON_VALUE)
		public ResponseEntity<Map<Object, Object>> index() {
				String runtimeMode = BusinessPlatformApplication.isProduction ? "production" : "development";
				String applicationVersion = BusinessPlatformApplication.buildVersion;
				return ResponseEntity.ok(Map.of("status", "ok", "runtime-mode", runtimeMode, "application-author", "TheFinnaCompany Ltd", "application-name", "business-platform", "application-version", applicationVersion));
		}
}