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

package com.finnacorp.controllers.v1.restaurant.Puuid.menu;

import com.finnacorp.models.Menu;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/v1/restaurant/{uuid}/menu")
public class Main {
	@GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
	public getMenuResponse getMenu(@PathVariable String uuid) {
		return new getMenuResponse(UUID.fromString(uuid), new Menu());
	}

	public static class getMenuResponse {
		public UUID restaurant;
		public Menu menu;

		public getMenuResponse(UUID restaurant, Menu menu) {
			this.restaurant = restaurant;
			this.menu = menu;
		}
	}
}