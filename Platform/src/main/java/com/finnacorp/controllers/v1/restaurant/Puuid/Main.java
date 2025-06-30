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

package com.finnacorp.controllers.v1.restaurant.Puuid;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/v1/restaurant/{uuid}")
public class Main {
	@GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<getRestaurantResponse> getRestaurant(@PathVariable("uuid") String uuid) {
		getRestaurantResponse response;
		response = com.finnacorp.Main.mainDatabase.getRestaurant(UUID.fromString(uuid));
		if (response == null) {
			return new ResponseEntity<>(new getRestaurantResponse(null, null, null, null), org.springframework.http.HttpStatus.NOT_FOUND);
		}
		return new ResponseEntity<>(response, HttpStatus.OK);
	}

	@DeleteMapping(produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<deleteResponse> deleteRestaurant(@PathVariable String uuid) {
		if (com.finnacorp.Main.mainDatabase.deleteRestaurant(UUID.fromString(uuid))) {
			return new ResponseEntity<>(new deleteResponse(UUID.fromString(uuid)), org.springframework.http.HttpStatus.OK);
		}
		return new ResponseEntity<>(new deleteResponse(null), org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR);
	}

	@Getter
	public static class getRestaurantResponse {
		public long timestamp = System.currentTimeMillis();
		public UUID uuid;
		public String displayName;
		public String category;
		public String location;

		public getRestaurantResponse(UUID uuid, String displayName, String category, String location) {
			this.uuid = uuid;
			this.displayName = displayName;
			this.category = category;
			this.location = location;
		}
	}

	public static class deleteResponse {
		public long timestamp;
		public UUID uuid;

		public deleteResponse(UUID uuid) {
			this.timestamp = System.currentTimeMillis();
			this.uuid = uuid;
		}
	}
}
