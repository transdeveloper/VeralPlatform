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
import com.finnacorp.businessplatform.controllers.requests.NewLocationRequest;
import com.finnacorp.businessplatform.controllers.requests.NewRestarauntRequest;
import com.finnacorp.businessplatform.enums.RestaurantCategory;
import com.finnacorp.businessplatform.model.Restaurant;
import com.finnacorp.businessplatform.model.Users;
import com.finnacorp.businessplatform.validators.MenuValidator;
import com.google.common.hash.Hashing;
import com.google.gson.Gson;
import io.swagger.v3.oas.annotations.Parameter;
import kotlin.text.Charsets;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.*;


@RestController
@RequestMapping("/api/v1/restaurant")

public class RestaurantController {
		private final HashOperations<String, Object, Object> hashOperations;

		public RestaurantController(RedisTemplate<String, String> redisTemplate) {
				this.hashOperations = redisTemplate.opsForHash();
		}


		// location=1,1&limit=10&page=1
		@CrossOrigin(origins = "*")
		@GetMapping(value = "/nearby", produces = MediaType.APPLICATION_JSON_VALUE)
		public ResponseEntity<Map<String, Object>> getNearbyRestaurants(
						@Parameter(description = "Number of items to return") @RequestParam(defaultValue = "10") Integer limit,
						@Parameter(description = "Page number") @RequestParam(defaultValue = "1") Integer page,
						@Parameter(description = "Location in the format 'lat,lng'") @RequestParam(defaultValue = "0,0") String location) {
				if (page < 1 || limit < 1) {
						return new ResponseEntity<>(Map.of("error", "Invalid page number", "i18n", "invalid_page_number", "success", false, "timestamp", new Date().getTime()), HttpStatus.BAD_REQUEST);
				}
				if (limit > 10) {
						return new ResponseEntity<>(Map.of("error", "Limit cannot be more than 10", "i18n", "limit_too_high", "success", false, "timestamp", new Date().getTime()), HttpStatus.BAD_REQUEST);
				}

				// example: /api/v1/restaurant/nearby?location=0,0&limit=10&page=1
				if (!location.matches("^-?\\d+(\\.\\d+)?,-?\\d+(\\.\\d+)?$")) {
						return new ResponseEntity<>(Map.of("error", "Invalid location. Must be in the format 'lat,lng'", "i18n", "invalid_location", "success", false, "timestamp", new Date().getTime()), HttpStatus.BAD_REQUEST);
				}

				String[] latlong = location.split(",");
				double latitude = Double.parseDouble(latlong[0]);
				double longitude = Double.parseDouble(latlong[1]);

				List<HashMap<String, Object>> restaurants = BusinessPlatformApplication.mainDatabase.getNearbyRestaurants(latitude, longitude, 5, page, limit);
				Integer total = BusinessPlatformApplication.mainDatabase.getNearbyRestaurantsCount(latitude, longitude, 5);
				if (restaurants == null) {
						return new ResponseEntity<>(Map.of("restaurants", Collections.emptyList(), "total", 0, "success", true, "timestamp", new Date().getTime()), HttpStatus.OK);
				}

				List<Map<String, Object>> restaurantMap = new ArrayList<>();
				for (HashMap<String, Object> restaurant : restaurants) {
						Map<String, Object> foundRestaurant = new HashMap<>();
						foundRestaurant.put("restaurant", restaurant.get("restaurant"));
						foundRestaurant.put("distance", restaurant.get("distance"));
						foundRestaurant.put("latitude", restaurant.get("latitude"));
						foundRestaurant.put("longitude", restaurant.get("longitude"));
						restaurantMap.add(foundRestaurant);
				}

				return new ResponseEntity<>(Map.of("results", restaurantMap,
								"page", page,
								"total", total,
								"totalPages", (total + limit - 1) / limit,
								"success", true, "timestamp", new Date().getTime()), HttpStatus.OK);
		}


		@CrossOrigin(origins = "*")
		@GetMapping(value = "", produces = MediaType.APPLICATION_JSON_VALUE)
		public ResponseEntity<Map<Object, Object>> getResource(
						@Parameter(description = "Number of items to return") @RequestParam(defaultValue = "10") Integer limit,
						@Parameter(description = "Page number") @RequestParam(defaultValue = "1") Integer page) {
				if (page < 1 || limit < 1) {
						return new ResponseEntity<>(Map.of("error", "Invalid page number", "i18n", "invalid_page_number", "success", false, "timestamp", new Date().getTime()), HttpStatus.BAD_REQUEST);
				}
				if (limit > 25) {
						return new ResponseEntity<>(Map.of("error", "Limit cannot be more than 25", "i18n", "limit_too_high", "success", false, "timestamp", new Date().getTime()), HttpStatus.BAD_REQUEST);
				}
				Map<Object, Object> restaurantMap = BusinessPlatformApplication.mainDatabase.getAllRestaurantDataWithPageAndLimit(page, limit);
				return new ResponseEntity<>(restaurantMap, HttpStatus.OK);
		}

		@CrossOrigin(origins = "*")
		@GetMapping(value = "/{uuid}", produces = MediaType.APPLICATION_JSON_VALUE)
		public ResponseEntity<Map<Object, Object>> getResource(@Parameter(description = "Restaurant's UUID") @PathVariable UUID uuid) {
				ArrayList<Map<String, Object>> restaurantResponse = BusinessPlatformApplication.mainDatabase.getRestaurantByUuid(uuid);
				if (restaurantResponse != null && !restaurantResponse.isEmpty()) {
						return ResponseEntity.ok()
										.body(Map.of("restaurant", restaurantResponse, "success", true, "i18n", "restaurant_found", "message", "Locations retrieved successfully", "timestamp", new Date().getTime()));
				}
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
								.body(Map.of("error", "Restaurant not found", "i18n", "restaurant_not_found", "success", false, "timestamp", new Date().getTime()));
		}

		@CrossOrigin(origins = "*")
		@GetMapping(value = "/{uuid}/menu", produces = MediaType.APPLICATION_JSON_VALUE)
		public ResponseEntity<Map<Object, Object>> getMenu(@Parameter(description = "Restaurant's UUID") @PathVariable UUID uuid) {
//				Users user = null;
//				if (principal != null) {
//						user = (Users) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
//				}
//				Restaurant restaurant = BusinessPlatformApplication.mainDatabase.getRestaurant(uuid);
//				if (restaurant == null) {
//						return new ResponseEntity<>(Map.of("error", "Restaurant not found", "i18n", "restaurant_not_found", "success", false, "timestamp", new Date().getTime()), HttpStatus.NOT_FOUND);
//				}

//				Boolean isOwnedByUser = user != null && restaurant.getOwner().equals(user.getUuid());

				Map<String, Object> menuItems = BusinessPlatformApplication.mainDatabase.getMenus(uuid, false);
				if (menuItems.equals(Map.of())) {
						return new ResponseEntity<>(Map.of("error", "No menu items found", "i18n", "no_menu_items_found", "success", false, "timestamp", new Date().getTime()), HttpStatus.NOT_FOUND);
				}
				return new ResponseEntity<>(Map.of("menus", menuItems, "success", true, "i18n", "menu_items_found", "message", "Menu items retrieved successfully", "timestamp", new Date().getTime()), HttpStatus.OK);
		}

		@PutMapping("/{restaurantUuid}/addlocation")
		public Object addLocation(@RequestBody NewLocationRequest location, Principal principal,
		                          @Parameter(description = "Restaurant's UUID") @PathVariable String restaurantUuid) {
				if (principal == null) {
						return new ResponseEntity<>(Map.of("error", "Unauthorized", "i18n", "unauthorized", "success", false, "timestamp", new Date().getTime()), HttpStatus.UNAUTHORIZED);
				}

				// check if location is not empty
				if (location.getLocation() == null || location.getLocation().getLatitude() < 0 || location.getLocation().getLongitude() < 0 || location.getPhone() == null || location.getPhone().isEmpty()) {
						return new ResponseEntity<>(Map.of("error", "You have not provided all required fields", "i18n", "missing_fields", "success", false, "timestamp", new Date().getTime()), HttpStatus.BAD_REQUEST);
				}

				Users user = (Users) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
				UUID uuid = user.getUuid();

				// does user own restaurant
				Restaurant restaurant = BusinessPlatformApplication.mainDatabase.getRestaurant(UUID.fromString(restaurantUuid));
				if (restaurant == null) {
						return new ResponseEntity<>(Map.of("error", "Restaurant not found", "i18n", "restaurant_not_found", "success", false, "timestamp", new Date().getTime()), HttpStatus.NOT_FOUND);
				}
				if (!restaurant.getOwner().equals(uuid)) {
						return new ResponseEntity<>(Map.of("error", "You do not own this restaurant", "i18n", "not_owner", "success", false, "timestamp", new Date().getTime()), HttpStatus.UNAUTHORIZED);
				}

				String locationId = BusinessPlatformApplication.mainDatabase.addLocation(user, location, restaurant);
				if (locationId == null) {
						return new ResponseEntity<>(Map.of("error", "Error adding location", "i18n", "error_adding_location", "success", false, "timestamp", new Date().getTime()), HttpStatus.INTERNAL_SERVER_ERROR);
				}
				// return a success message, saying "Location added successfully" do not return the location id
				return new ResponseEntity<>(Map.of("success", true, "message", "Location added successfully", "i18n", "location_added_successfully", "timestamp", new Date().getTime()), HttpStatus.OK);
		}


		@GetMapping("/{uuid}/locations")
		public ResponseEntity<Map<String, Object>> getLocations(@Parameter(description = "Restaurant's UUID") @PathVariable UUID uuid) {
				List<HashMap<String, Object>> locations = BusinessPlatformApplication.mainDatabase.getLocations(uuid, false, false);
				if (locations != null && !locations.isEmpty()) {
						return ResponseEntity.ok()
										.body(Map.of("locations", locations, "success", true, "i18n", "locations_found", "message", "Locations retrieved successfully", "timestamp", new Date().getTime()));
				}
				return ResponseEntity.status(HttpStatus.NOT_FOUND)
								.body(Map.of("error", "No locations found", "i18n", "no_locations_found", "success", false, "timestamp", new Date().getTime()));
		}


		@CrossOrigin(origins = "*")
		@PutMapping(value = "", produces = MediaType.APPLICATION_JSON_VALUE)
		public ResponseEntity<Map<Object, Object>> addRestaurant(@RequestBody NewRestarauntRequest restaurant, Principal principal) {
				if (principal == null) {
						return new ResponseEntity<>(Map.of("error", "You are not authorized to perform this action", "i18n", "unauthorized", "success", false, "timestamp", new Date().getTime()), HttpStatus.UNAUTHORIZED);
				}

				Users user = (Users) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
				if (restaurant.getDisplay_name() == null || restaurant.getDisplay_name().isEmpty() || restaurant.getMain_category() == null) {
						return new ResponseEntity<>(Map.of("error", "You have not provided all required fields", "i18n", "missing_fields", "success", false, "timestamp", new Date().getTime()), HttpStatus.BAD_REQUEST);
				}

				Restaurant newRestaurant = new Restaurant();
				newRestaurant.setUuid(UUID.randomUUID());
				newRestaurant.setOwner(user.getUuid());
				newRestaurant.setDisplayName(restaurant.getDisplay_name());
				newRestaurant.setMainCategory(restaurant.getMain_category());

				boolean success = BusinessPlatformApplication.mainDatabase.addRestaurant(newRestaurant);
				if (!success) {
						return new ResponseEntity<>(Map.of("error", "Error adding restaurant", "i18n", "error_adding_restaurant", "success", false, "timestamp", new Date().getTime()), HttpStatus.INTERNAL_SERVER_ERROR);
				}
				return new ResponseEntity<>(Map.of("success", true, "message", "Restaurant added successfully", "i18n", "restaurant_added_successfully", "uuid", newRestaurant.getUuid(), "timestamp", new Date().getTime()), HttpStatus.OK);
		}


		// DELETE /api/v1/restaurant/{uuid}/location/{locationId}
		@DeleteMapping("/{uuid}/location/{locationId}")
		public ResponseEntity<Map<String, Object>> deleteLocation(@PathVariable UUID uuid, @PathVariable String locationId, Principal principal) {
				if (principal == null) {
						return new ResponseEntity<>(Map.of("error", "You are not authorized to perform this action", "i18n", "unauthorized", "success", false, "timestamp", new Date().getTime()), HttpStatus.UNAUTHORIZED);
				}

				Users user = (Users) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
				if (user == null) {
						return new ResponseEntity<>(Map.of("error", "User not found", "i18n", "user_not_found", "success", false, "timestamp", new Date().getTime()), HttpStatus.NOT_FOUND);
				}

				Restaurant restaurant = BusinessPlatformApplication.mainDatabase.getRestaurant(uuid);
				if (restaurant == null) {
						return new ResponseEntity<>(Map.of("error", "Restaurant not found", "i18n", "restaurant_not_found", "success", false, "timestamp", new Date().getTime()), HttpStatus.NOT_FOUND);
				}

				if (!restaurant.getOwner().equals(user.getUuid())) {
						return new ResponseEntity<>(Map.of("error", "You do not own this restaurant", "i18n", "not_owner", "success", false, "timestamp", new Date().getTime()), HttpStatus.UNAUTHORIZED);
				}

				// does it exist
				boolean locationExists = BusinessPlatformApplication.mainDatabase.doesLocationExist(locationId, restaurant);
				if (!locationExists) {
						return new ResponseEntity<>(Map.of("error", "Location not found", "i18n", "location_not_found", "success", false, "timestamp", new Date().getTime()), HttpStatus.NOT_FOUND);
				}

				boolean success = BusinessPlatformApplication.mainDatabase.removeLocation(locationId, restaurant);
				if (!success) {
						return new ResponseEntity<>(Map.of("error", "Error deleting location", "i18n", "error_deleting_location", "success", false, "timestamp", new Date().getTime()), HttpStatus.INTERNAL_SERVER_ERROR);
				}

				return new ResponseEntity<>(Map.of("success", true, "message", "Location deleted successfully", "i18n", "location_deleted_successfully", "timestamp", new Date().getTime()), HttpStatus.OK);
		}

		@CrossOrigin(origins = "*")
		@GetMapping(value = "/categories", produces = MediaType.APPLICATION_JSON_VALUE)
		public ResponseEntity<Map<Object, Object>> getCategories() {
				return new ResponseEntity<>(Map.of("categories", RestaurantCategory.values(), "success", true, "i18n", "categories_found", "message", "Categories retrieved successfully", "timestamp", new Date().getTime()), HttpStatus.OK);
		}

		// error handling
		@ExceptionHandler(Exception.class)
		public ResponseEntity<Map<Object, Object>> handleException(Exception e) {
				return new ResponseEntity<>(Map.of("error", e.getMessage(), "i18n", "internal_error", "success", false, "timestamp", new Date().getTime()), HttpStatus.INTERNAL_SERVER_ERROR);
		}

		// PUT /api/v1/restaurant/{uuid}/menu
		// json body
		@PatchMapping("/{uuid}/menu/{id}")
		public ResponseEntity<Map<String, Object>> updateMenu(@PathVariable UUID uuid,
		                                                      @PathVariable Integer id,
		                                                      @RequestBody Object menuItems, Principal principal) {
				if (principal == null) {
						return new ResponseEntity<>(Map.of("error", "You are not authorized to perform this action", "i18n", "unauthorized", "success", false, "timestamp", new Date().getTime()), HttpStatus.UNAUTHORIZED);
				}

				Users user = (Users) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
				if (user == null) {
						return new ResponseEntity<>(Map.of("error", "User not found", "i18n", "user_not_found", "success", false, "timestamp", new Date().getTime()), HttpStatus.NOT_FOUND);
				}

				Restaurant restaurant = BusinessPlatformApplication.mainDatabase.getRestaurant(uuid);
				if (restaurant == null) {
						return new ResponseEntity<>(Map.of("error", "Restaurant not found", "i18n", "restaurant_not_found", "success", false, "timestamp", new Date().getTime()), HttpStatus.NOT_FOUND);
				}

				if (!restaurant.getOwner().equals(user.getUuid())) {
						return new ResponseEntity<>(Map.of("error", "You do not own this restaurant", "i18n", "not_owner", "success", false, "timestamp", new Date().getTime()), HttpStatus.UNAUTHORIZED);
				}

				Gson gson = new Gson();
				MenuValidator validator = new MenuValidator(gson.toJson(menuItems));
				if (!validator.test(user.getUuid())) {
						return new ResponseEntity<>(Map.of("error", "Invalid menu items", "i18n", "invalid_menu_items", "success", false, "timestamp", new Date().getTime(), "evaluation_report", validator.evaluate(user.getUuid())), HttpStatus.BAD_REQUEST);
				}

				boolean success = BusinessPlatformApplication.mainDatabase.updateMenu(restaurant.getUuid(), id, gson.fromJson(gson.toJson(menuItems), List.class));
				if (!success) {
						return new ResponseEntity<>(Map.of("error", "Error updating menu", "i18n", "error_updating_menu", "success", false, "timestamp", new Date().getTime()), HttpStatus.INTERNAL_SERVER_ERROR);
				}
				return new ResponseEntity<>(Map.of("success", true, "message", "Menu updated successfully", "i18n", "menu_updated_successfully", "timestamp", new Date().getTime()), HttpStatus.OK);
		}

		@DeleteMapping("/{uuid}/menu/{id}")
		public ResponseEntity<Map<String, Object>> deleteMenu(@PathVariable UUID uuid, @PathVariable Integer id, Principal principal) {
				if (principal == null) {
						return new ResponseEntity<>(Map.of("error", "You are not authorized to perform this action", "i18n", "unauthorized", "success", false, "timestamp", new Date().getTime()), HttpStatus.UNAUTHORIZED);
				}

				Users user = (Users) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
				if (user == null) {
						return new ResponseEntity<>(Map.of("error", "User not found", "i18n", "user_not_found", "success", false, "timestamp", new Date().getTime()), HttpStatus.NOT_FOUND);
				}

				Restaurant restaurant = BusinessPlatformApplication.mainDatabase.getRestaurant(uuid);
				if (restaurant == null) {
						return new ResponseEntity<>(Map.of("error", "Restaurant not found", "i18n", "restaurant_not_found", "success", false, "timestamp", new Date().getTime()), HttpStatus.NOT_FOUND);
				}

				if (!restaurant.getOwner().equals(user.getUuid())) {
						return new ResponseEntity<>(Map.of("error", "You do not own this restaurant", "i18n", "not_owner", "success", false, "timestamp", new Date().getTime()), HttpStatus.UNAUTHORIZED);
				}

				boolean success = BusinessPlatformApplication.mainDatabase.deleteMenu(restaurant.getUuid(), id);
				if (!success) {
						return new ResponseEntity<>(Map.of("error", "Error deleting menu", "i18n", "error_deleting_menu", "success", false, "timestamp", new Date().getTime()), HttpStatus.INTERNAL_SERVER_ERROR);
				}
				return new ResponseEntity<>(Map.of("success", true, "message", "Menu deleted successfully", "i18n", "menu_deleted_successfully", "timestamp", new Date().getTime()), HttpStatus.OK);
		}

		@PutMapping("/{uuid}/menu")
		public ResponseEntity<Map<String, Object>> addMenu(@PathVariable UUID uuid,
		                                                   @RequestBody Object menuItems, Principal principal) {
				if (principal == null) {
						return new ResponseEntity<>(Map.of("error", "You are not authorized to perform this action", "i18n", "unauthorized", "success", false, "timestamp", new Date().getTime()), HttpStatus.UNAUTHORIZED);
				}

				Users user = (Users) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
				if (user == null) {
						return new ResponseEntity<>(Map.of("error", "User not found", "i18n", "user_not_found", "success", false, "timestamp", new Date().getTime()), HttpStatus.NOT_FOUND);
				}

				Restaurant restaurant = BusinessPlatformApplication.mainDatabase.getRestaurant(uuid);
				if (restaurant == null) {
						return new ResponseEntity<>(Map.of("error", "Restaurant not found", "i18n", "restaurant_not_found", "success", false, "timestamp", new Date().getTime()), HttpStatus.NOT_FOUND);
				}

				if (!restaurant.getOwner().equals(user.getUuid())) {
						return new ResponseEntity<>(Map.of("error", "You do not own this restaurant", "i18n", "not_owner", "success", false, "timestamp", new Date().getTime()), HttpStatus.UNAUTHORIZED);
				}

				Gson gson = new Gson();
				MenuValidator validator = new MenuValidator(gson.toJson(menuItems));
				if (!validator.test(user.getUuid())) {
						return new ResponseEntity<>(Map.of("error", "Invalid menu items", "i18n", "invalid_menu_items", "success", false, "timestamp", new Date().getTime(), "evaluation_report", validator.evaluate(user.getUuid())), HttpStatus.BAD_REQUEST);
				}

				boolean success = BusinessPlatformApplication.mainDatabase.addMenu(restaurant.getUuid(), gson.fromJson(gson.toJson(menuItems), List.class));
				if (!success) {
						return new ResponseEntity<>(Map.of("error", "Error adding menu", "i18n", "error_adding_menu", "success", false, "timestamp", new Date().getTime()), HttpStatus.INTERNAL_SERVER_ERROR);
				}
				return new ResponseEntity<>(Map.of("success", true, "message", "Menu added successfully", "i18n", "menu_added_successfully", "timestamp", new Date().getTime()), HttpStatus.OK);
		}

		@DeleteMapping("/{uuid}")
		public ResponseEntity<Map<String, Object>> deleteRestaurant(
						@PathVariable UUID uuid,
						@Parameter(description = "Confirmation challenege") @RequestParam(defaultValue = "") String confirm,
						Principal principal) {
				if (principal == null) {
						return new ResponseEntity<>(Map.of("error", "You are not authorized to perform this action", "i18n", "unauthorized", "success", false, "timestamp", new Date().getTime()), HttpStatus.UNAUTHORIZED);
				}

				Users user = (Users) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
				if (user == null) {
						return new ResponseEntity<>(Map.of("error", "User not found", "i18n", "user_not_found", "success", false, "timestamp", new Date().getTime()), HttpStatus.NOT_FOUND);
				}

				Restaurant restaurant = BusinessPlatformApplication.mainDatabase.getRestaurant(uuid);
				if (restaurant == null) {
						return new ResponseEntity<>(Map.of("error", "Restaurant not found", "i18n", "restaurant_not_found", "success", false, "timestamp", new Date().getTime()), HttpStatus.NOT_FOUND);
				}

				if (!restaurant.getOwner().equals(user.getUuid())) {
						return new ResponseEntity<>(Map.of("error", "You do not own this restaurant", "i18n", "not_owner", "success", false, "timestamp", new Date().getTime()), HttpStatus.UNAUTHORIZED);
				}

				Calendar calendar = Calendar.getInstance();
				String date = calendar.get(Calendar.DAY_OF_MONTH) > 9 ? String.valueOf(calendar.get(Calendar.DAY_OF_MONTH)) : "0" + calendar.get(Calendar.DAY_OF_MONTH) + (calendar.get(Calendar.MONTH) + 1) + calendar.get(Calendar.YEAR);
				String token = Hashing.sha1().hashString(date + restaurant.getUuid(), Charsets.UTF_8).toString();

				if (confirm.isEmpty()) {
						return new ResponseEntity<>(Map.of("error", "Please confirm the deletion by sending sha1(server_date + restaurant_uuid) in ?confirm=", "i18n", "confirm_deletion", "success", false, "timestamp", new Date().getTime(), "serverDate", date), HttpStatus.BAD_REQUEST);
				}
				if (!confirm.equals(token)) {
						return new ResponseEntity<>(Map.of("error", "Invalid confirmation code", "i18n", "invalid_confirmation_code", "success", false, "timestamp", new Date().getTime()), HttpStatus.BAD_REQUEST);
				}

				boolean success = BusinessPlatformApplication.mainDatabase.deleteRestaurant(restaurant.getUuid());
				if (!success) {
						return new ResponseEntity<>(Map.of("error", "Error deleting restaurant", "i18n", "error_deleting_restaurant", "success", false, "timestamp", new Date().getTime()), HttpStatus.INTERNAL_SERVER_ERROR);
				}
				return new ResponseEntity<>(Map.of("success", true, "message", "Restaurant deleted successfully", "i18n", "restaurant_deleted_successfully", "timestamp", new Date().getTime()), HttpStatus.OK);
		}
}