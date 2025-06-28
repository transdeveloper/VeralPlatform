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
import com.finnacorp.businessplatform.model.Restaurant;
import com.finnacorp.businessplatform.model.Users;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/my")
public class MyController {
		private final HashOperations<String, Object, Object> hashOperations;

		public MyController(RedisTemplate<String, String> redisTemplate) {
				this.hashOperations = redisTemplate.opsForHash();
		}

		@CrossOrigin(origins = "*")
		@GetMapping(value = "", produces = MediaType.APPLICATION_JSON_VALUE)
		public ResponseEntity<Map<Object, Object>> getResource(
						@Parameter(description = "Number of items to return")
						@RequestParam(defaultValue = "10") Integer limit,
						@Parameter(description = "Page number")
						@RequestParam(defaultValue = "1") Integer page,
						Principal principal) {
				if (principal == null) {
						return new ResponseEntity<>(Map.of("error", "You are not authorized to perform this action", "i18n", "unauthorized", "success", false), HttpStatus.UNAUTHORIZED);
				}

				Users user = (Users) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();

				if (page < 1 || limit < 1) {
						return new ResponseEntity<>(Map.of("error", "Invalid page number", "i18n", "invalid_page_number", "success", false, "timestamp", new Date().getTime()), HttpStatus.BAD_REQUEST);
				}
				if (limit > 25) {
						return new ResponseEntity<>(Map.of("error", "Limit cannot be more than 25", "i18n", "limit_too_high", "success", false, "timestamp", new Date().getTime()), HttpStatus.BAD_REQUEST);
				}

				HttpHeaders headers = new HttpHeaders();
				headers.setContentType(MediaType.APPLICATION_JSON);
				Map<Object, Object> restaurantMap = BusinessPlatformApplication.mainDatabase.getAllRestaurantDataWithPageAndLimitOwned(user.getUuid(), page, limit);
				return new ResponseEntity<>(restaurantMap, headers, HttpStatus.OK);
		}

		@CrossOrigin(origins = "*")
		@GetMapping(value = "/{uuid}/menu", produces = MediaType.APPLICATION_JSON_VALUE)
		public ResponseEntity<Map<Object, Object>> getMenu(
						@Parameter(description = "Restaurant's UUID") @PathVariable String uuid,
						Principal principal) {

				if (principal == null) {
						return new ResponseEntity<>(Map.of("error", "You are not authorized to perform this action", "i18n", "unauthorized", "success", false), HttpStatus.UNAUTHORIZED);
				}
				Users user = (Users) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();

				HttpHeaders headers = new HttpHeaders();
				headers.setContentType(MediaType.APPLICATION_JSON);

				UUID uuidParsed;
				try {
						uuidParsed = UUID.fromString(uuid);
				} catch (IllegalArgumentException e) {
						return new ResponseEntity<>(Map.of("error", "Invalid UUID", "i18n", "invalid_uuid", "success", false, "timestamp", new Date().getTime()), headers, HttpStatus.BAD_REQUEST);
				}

				Restaurant restaurant = BusinessPlatformApplication.mainDatabase.getRestaurant(uuidParsed);
				if (restaurant == null) {
						return new ResponseEntity<>(Map.of("error", "Restaurant not found", "i18n", "restaurant_not_found", "success", false, "timestamp", new Date().getTime()), headers, HttpStatus.NOT_FOUND);
				}
				if (!restaurant.getOwner().equals(user.getUuid())) {
						return new ResponseEntity<>(Map.of("error", "You do not own this restaurant", "i18n", "not_owner", "success", false, "timestamp", new Date().getTime()), headers, HttpStatus.UNAUTHORIZED);
				}

				Map<String, Object> menuItems = BusinessPlatformApplication.mainDatabase.getMenus(restaurant.getUuid(), true);

				if (menuItems.equals(Map.of())) {
						return new ResponseEntity<>(Map.of("error", "No menu items found", "i18n", "no_menu_items_found", "success", false, "timestamp", new Date().getTime()), headers, HttpStatus.NOT_FOUND);
				}

				return new ResponseEntity<>(Map.of("menus", menuItems, "success", true, "i18n", "menu_items_found", "message", "Menu items retrieved successfully", "timestamp", new Date().getTime()), headers, HttpStatus.OK);
		}

		@CrossOrigin(origins = "*")
		@GetMapping(value = "/{uuid}/menu/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
		public ResponseEntity<Map<Object, Object>> getMenuById(
						@Parameter(description = "Restaurant's UUID") @PathVariable String uuid,
						@Parameter(description = "Menu item ID") @PathVariable Integer id,
						Principal principal) {

				if (principal == null) {
						return new ResponseEntity<>(Map.of("error", "You are not authorized to perform this action", "i18n", "unauthorized", "success", false), HttpStatus.UNAUTHORIZED);
				}
				Users user = (Users) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();

				HttpHeaders headers = new HttpHeaders();
				headers.setContentType(MediaType.APPLICATION_JSON);

				UUID uuidParsed;
				try {
						uuidParsed = UUID.fromString(uuid);
				} catch (IllegalArgumentException e) {
						return new ResponseEntity<>(Map.of("error", "Invalid UUID", "i18n", "invalid_uuid", "success", false, "timestamp", new Date().getTime()), headers, HttpStatus.BAD_REQUEST);
				}

				Restaurant restaurant = BusinessPlatformApplication.mainDatabase.getRestaurant(uuidParsed);
				if (restaurant == null) {
						return new ResponseEntity<>(Map.of("error", "Restaurant not found", "i18n", "restaurant_not_found", "success", false, "timestamp", new Date().getTime()), headers, HttpStatus.NOT_FOUND);
				}
				if (!restaurant.getOwner().equals(user.getUuid())) {
						return new ResponseEntity<>(Map.of("error", "You do not own this restaurant", "i18n", "not_owner", "success", false, "timestamp", new Date().getTime()), headers, HttpStatus.UNAUTHORIZED);
				}

				Map<String, Object> menuItems = BusinessPlatformApplication.mainDatabase.getMenu(restaurant.getUuid(), id);

				if (menuItems.equals(Map.of())) {
						return new ResponseEntity<>(Map.of("error", "No menu items found", "i18n", "no_menu_items_found", "success", false, "timestamp", new Date().getTime()), headers, HttpStatus.NOT_FOUND);
				}

				return new ResponseEntity<>(Map.of("menus", menuItems, "success", true, "i18n", "menu_items_found", "message", "Menu items retrieved successfully", "timestamp", new Date().getTime()), headers, HttpStatus.OK);
		}
}