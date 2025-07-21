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

package com.finnacorp.controllers.v1.restaurant.Pruuid.menu;

import com.finnacorp.MainPlatform;
import com.finnacorp.models.Menu;
import com.finnacorp.models.User;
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
@RequestMapping("/v1/restaurant/{ruuid}/menu")
public class MenuMain {
	@GetMapping(value = "/{muuid}", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Object> getMenu(@PathVariable("ruuid") String rUUID, @RequestParam(value = "muuid", required = false) UUID mUUID) {
		if (mUUID == null) {
			try {
				Menu menuByRestaurantUUID = MainPlatform.mainDatabase.getMenuByRestaurantUUID(UUID.fromString(rUUID));
				if (menuByRestaurantUUID != null) {
					return new ResponseEntity<>(new HashMap<>() {{
						put("success", true);
						put("data", menuByRestaurantUUID);
						put("i18n", "menu_fetched_successfully");
					}}, HttpStatus.OK);
				}
				return new ResponseEntity<>(new HashMap<String, Object>() {{
					put("success", false);
					put("error", "Menu not found for restaurant UUID");
					put("i18n", "menu_not_found");
				}}, HttpStatus.NOT_FOUND);
			} catch (Exception e) {
				log.error("Error fetching menu for restaurant UUID {}: {}", rUUID, e.getMessage());
				return new ResponseEntity<>(new HashMap<String, Object>() {{
					put("success", false);
					put("error", "Menu not found or invalid UUID");
					put("i18n", "menu_not_found");
				}}, HttpStatus.NOT_FOUND);
			}
		} else {
			try {
				Menu menuByUUID = MainPlatform.mainDatabase.getMenuByUUID(mUUID);
				if (menuByUUID != null) {
					return new ResponseEntity<>(new HashMap<>() {{
						put("success", true);
						put("data", menuByUUID);
						put("i18n", "menu_fetched_successfully");
					}}, HttpStatus.OK);
				}
				return new ResponseEntity<>(new HashMap<String, Object>() {{
					put("success", false);
					put("error", "Menu not found for UUID");
					put("i18n", "menu_not_found");
				}}, HttpStatus.NOT_FOUND);
			} catch (Exception e) {
				log.error("Error fetching menu for restaurant UUID {}: {}", rUUID, e.getMessage());
				return new ResponseEntity<>(new HashMap<String, Object>() {{
					put("success", false);
					put("error", "Menu not found or invalid UUID");
					put("i18n", "menu_not_found");
				}}, HttpStatus.NOT_FOUND);
			}
		}
	}

	@PostMapping()
	public ResponseEntity<Object> addMenu(@PathVariable("ruuid") UUID ruuid, @RequestBody Menu menu, Principal principal) {
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
							"message", "You are not authenticated.",
							"i18n", "unauthenticated",
							"success", false
			));
		}

		Object principalObj = ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
		if (!(principalObj instanceof User user)) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
							"message", "You do not have permission to perform this action.",
							"i18n", "forbidden_access",
							"success", false
			));
		}

		if (!MainPlatform.mainDatabase.doesRestaurantExist(ruuid)) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
							"message", "Restaurant does not exist.",
							"success", false
			));
		}

		if (!MainPlatform.mainDatabase.canManageRestaurant(ruuid, user)) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
							"message", "You do not have permission to perform this action.",
							"i18n", "forbidden_access",
							"success", false
			));
		}

		try {
			menu.setUuid(UUID.randomUUID());
			MainPlatform.mainDatabase.addMenu(menu);
			return new ResponseEntity<>(new HashMap<String, Object>() {{
				put("success", true);
				put("message", "Menu added successfully");
				put("i18n", "menu_added_successfully");
				put("menuUUID", menu.getUuid());
			}}, HttpStatus.OK);
		} catch (Exception e) {
			log.error("Error adding menu for restaurant UUID {}: {}", ruuid, e.getMessage());
			return new ResponseEntity<>(new HashMap<String, Object>() {{
				put("success", false);
				put("error", "Error adding menu");
				put("i18n", "error_adding_menu");
			}}, HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@PutMapping()
	public ResponseEntity<Object> updateMenu(@PathVariable("ruuid") UUID rUUID, @RequestBody Menu menu, Principal principal) {
		if (principal == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
							"message", "You are not authenticated.",
							"i18n", "unauthenticated",
							"success", false
			));
		}

		Object principalObj = ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
		if (!(principalObj instanceof User user)) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
							"message", "You do not have permission to perform this action.",
							"i18n", "forbidden_access",
							"success", false
			));
		}

		if (!MainPlatform.mainDatabase.doesRestaurantExist(rUUID)) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
							"message", "Restaurant does not exist.",
							"success", false
			));
		}

		if (!MainPlatform.mainDatabase.canManageRestaurant(rUUID, user)) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
							"message", "You do not have permission to perform this action.",
							"i18n", "forbidden_access",
							"success", false
			));
		}

		try {
			MainPlatform.mainDatabase.updateMenu(menu);
			return new ResponseEntity<>(new HashMap<String, Object>() {{
				put("success", true);
				put("message", "Menu updated successfully");
				put("i18n", "menu_updated_successfully");
				put("menuUUID", menu.getUuid());
			}}, HttpStatus.OK);
		} catch (Exception e) {
			log.error("Error updating menu for restaurant UUID {}: {}", rUUID, e.getMessage());
			return new ResponseEntity<>(new HashMap<String, Object>() {{
				put("success", false);
				put("error", "Error updating menu");
				put("i18n", "error_updating_menu");
			}}, HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
}