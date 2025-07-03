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

package com.finnacorp.controllers.v1.restaurant;

import com.finnacorp.MainPlatform;
import com.finnacorp.models.User;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/v1/restaurant/")
public class RestaurantMain {
	@GetMapping(value = "/{uuid}", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<getRestaurantResponse> getRestaurant(@PathVariable("uuid") UUID uuid) {
		getRestaurantResponse response;
		response = MainPlatform.mainDatabase.getRestaurant(uuid);
		if (response == null) {
			return new ResponseEntity<>(new getRestaurantResponse(null, null, null, null), org.springframework.http.HttpStatus.NOT_FOUND);
		}
		return new ResponseEntity<>(response, HttpStatus.OK);
	}

	@PutMapping(value = "/{uuid}", produces = MediaType.APPLICATION_JSON_VALUE)
	public void addRestaurant(@PathVariable String uuid, @RequestBody getRestaurantResponse restaurant) {
		// This method is not implemented in the original code.
		// You can implement it based on your requirements.
		log.warn("PUT request to add restaurant with UUID {} is not implemented.", uuid);
	}

	@DeleteMapping(value = "/{uuid}", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Object> deleteRestaurant(@PathVariable("uuid") UUID uuid, Principal principal) {
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
							"message", "You are not authenticated.",
							"success", false
			));
		}

		Object principalObj = ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
		if (!(principalObj instanceof User user)) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
							"message", "You are not authenticated.",
							"success", false
			));
		}

		if (!MainPlatform.mainDatabase.doesRestaurantExist(uuid)) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new deleteResponse(uuid, false));
		}

		if (!MainPlatform.mainDatabase.canManageRestaurant(uuid, user)) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
							"message", "You are not authorized to delete this restaurant.",
							"success", false
			));
		}

		boolean deleted = MainPlatform.mainDatabase.deleteRestaurant(uuid, user);
		return ResponseEntity.status(deleted ? HttpStatus.OK : HttpStatus.NOT_FOUND).body(new deleteResponse(uuid, deleted));
	}

	@Getter
	public static class getRestaurantResponse {
		public String message;
		public HashMap<String, Object> data;

		public getRestaurantResponse(UUID uuid, String displayName, String category, String location) {
//			this.uuid = uuid;
//			this.displayName = displayName;
//			this.category = category;
//			this.location = location;

			this.data = new HashMap<>() {{
				put("uuid", uuid);
				put("displayName", displayName);
				put("category", category);
				put("location", location);
			}};
			this.message = uuid == null ? "Restaurant not found" : "Restaurant details retrieved successfully";
		}
	}

	@Getter
	public static class addRestaurantRequest {
		public String message;
		public HashMap<String, Object> data;

//		public UUID uuid;
//		public String displayName;
//		public String category;
//		public String location;
//		public boolean success;
//		public String message;

		public addRestaurantRequest(UUID uuid, String displayName, String category, String location) {
//			this.uuid = uuid;
//			this.displayName = displayName;
//			this.category = category;
//			this.location = location;
			this.data = new HashMap<>() {{
				put("uuid", uuid);
				put("displayName", displayName);
				put("category", category);
				put("location", location);
			}};
			this.message = "Restaurant added successfully";
		}
	}

	@Getter
	public static class addResponse {
		//		public long timestamp;
		public UUID uuid;

		public addResponse(UUID uuid) {
//			this.timestamp = System.currentTimeMillis();
			this.uuid = uuid;
		}
	}

	@Getter
	public static class deleteResponse {
		//		public long timestamp;
		public UUID uuid;
		public boolean success;
		public String message;

		public deleteResponse(UUID uuid, boolean exists) {
//			this.timestamp = System.currentTimeMillis();
			this.uuid = uuid;
			this.success = true;
			this.message = (!exists) ? "Restaurant does not exist" : "Restaurant deleted successfully";
		}
	}
}
