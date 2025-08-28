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

package com.finnacorp.controllers.v2;

import com.finnacorp.MainPlatform;
import com.finnacorp.controllers.common.SimpleApiResponse;
import com.finnacorp.models.Restaurant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.Pattern;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/v2/restaurants")
public class RestaurantControllerV2 {

	@GetMapping("/list")
	public ResponseEntity<SimpleApiResponse<RestaurantListResponse>> getAllRestaurants(
					@RequestParam(name = "page", defaultValue = "1")
					@Min(value = 1, message = "Page must be at least 1") Integer page,

					@RequestParam(name = "limit", defaultValue = "10")
					@Min(value = 1, message = "Limit must be at least 1")
					@Max(value = 50, message = "Limit cannot exceed 50") Integer limit,

					@RequestParam(name = "search", required = false) String search) {

		try {
			log.info("Getting all restaurants - page: {}, limit: {}, search: {}", page, limit, search);

			LinkedList<Restaurant> restaurants;
			int total;

			if (search != null && !search.trim().isEmpty()) {
				// Search restaurants by keyword
				restaurants = MainPlatform.mainDatabase.getAllRestaurantDataWithPageAndLimitSearchByKeyword(page, limit, search.trim());
				total = MainPlatform.mainDatabase.getAllRestaurantCount(); // Note: This is approximate for search
			} else {
				// Get all restaurants with pagination
				restaurants = MainPlatform.mainDatabase.getAllRestaurantDataWithPageAndLimit(page, limit);
				total = MainPlatform.mainDatabase.getAllRestaurantCount();
			}

			// Create pagination info
			SimpleApiResponse.PaginationInfo pagination = new SimpleApiResponse.PaginationInfo(
							page, limit, total,
							(int) Math.ceil((double) total / limit),
							page < Math.ceil((double) total / limit),
							page > 1
			);

			RestaurantListResponse response = new RestaurantListResponse(restaurants, pagination);
			return ResponseEntity.ok(SimpleApiResponse.success(response, "Restaurants retrieved successfully"));

		} catch (Exception e) {
			log.error("Error getting all restaurants", e);
			return ResponseEntity.internalServerError()
							.body(SimpleApiResponse.error("Failed to get restaurants", "restaurants_list_error", 500));
		}
	}

	@GetMapping("/count")
	public ResponseEntity<SimpleApiResponse<RestaurantCountResponse>> getRestaurantCount() {
		try {
			int total = MainPlatform.mainDatabase.getAllRestaurantCount();
			RestaurantCountResponse response = new RestaurantCountResponse(total);
			return ResponseEntity.ok(SimpleApiResponse.success(response, "Restaurant count retrieved successfully"));
		} catch (Exception e) {
			log.error("Error getting restaurant count", e);
			return ResponseEntity.internalServerError()
							.body(SimpleApiResponse.error("Failed to get restaurant count", "restaurant_count_error", 500));
		}
	}

	@GetMapping("/nearby")
	public ResponseEntity<SimpleApiResponse<NearbyRestaurantsResponse>> getNearbyRestaurants(
					@RequestParam(name = "location")
					@Pattern(regexp = "^-?\\d+(\\.\\d+)?,-?\\d+(\\.\\d+)?$",
									message = "Location must be in format 'latitude,longitude'") String location,

					@RequestParam(name = "limit", defaultValue = "10")
					@Min(value = 1, message = "Limit must be at least 1")
					@Max(value = 50, message = "Limit cannot exceed 50") Integer limit,

					@RequestParam(name = "page", defaultValue = "1")
					@Min(value = 1, message = "Page must be at least 1") Integer page,

					@RequestParam(name = "maxDistance", defaultValue = "5")
					@Min(value = 1, message = "Max distance must be at least 1km")
					@Max(value = 50, message = "Max distance cannot exceed 50km") Integer maxDistance) {

		try {
			log.info("Finding nearby restaurants at location: {}, limit: {}, page: {}, maxDistance: {}",
							location, limit, page, maxDistance);

			// Parse location
			String[] coords = location.split(",");
			double searchLat = Double.parseDouble(coords[0]);
			double searchLng = Double.parseDouble(coords[1]);

			// Get all restaurants first (we need to filter by distance)
			LinkedList<Restaurant> allRestaurants = MainPlatform.mainDatabase.getAllRestaurantDataWithPageAndLimit(1, 1000); // Get a large number to filter from
			
			// Filter restaurants by distance
			List<Restaurant> nearbyRestaurants = new ArrayList<>();
			for (Restaurant restaurant : allRestaurants) {
				if (restaurant.getLatlong() != null && !restaurant.getLatlong().isEmpty()) {
					try {
						String[] restaurantCoords = restaurant.getLatlong().split(",");
						double restaurantLat = Double.parseDouble(restaurantCoords[0]);
						double restaurantLng = Double.parseDouble(restaurantCoords[1]);
						
						// Calculate distance in kilometers using Haversine formula
						double distance = calculateDistance(searchLat, searchLng, restaurantLat, restaurantLng);
						
						if (distance <= maxDistance) {
							nearbyRestaurants.add(restaurant);
						}
					} catch (NumberFormatException e) {
						log.warn("Invalid coordinates for restaurant {}: {}", restaurant.getUuid(), restaurant.getLatlong());
					}
				}
			}
			
			// Apply pagination to filtered results
			int total = nearbyRestaurants.size();
			int startIndex = (page - 1) * limit;
			int endIndex = Math.min(startIndex + limit, total);
			
			List<Restaurant> paginatedRestaurants;
			if (startIndex < total) {
				paginatedRestaurants = nearbyRestaurants.subList(startIndex, endIndex);
			} else {
				paginatedRestaurants = new ArrayList<>();
			}

			// Create pagination info
			SimpleApiResponse.PaginationInfo pagination = new SimpleApiResponse.PaginationInfo(
							page, limit, total,
							(int) Math.ceil((double) total / limit),
							page < Math.ceil((double) total / limit),
							page > 1
			);

			NearbyRestaurantsResponse response = new NearbyRestaurantsResponse(paginatedRestaurants, pagination);
			return ResponseEntity.ok(SimpleApiResponse.success(response, "Nearby restaurants retrieved successfully"));

		} catch (Exception e) {
			log.error("Error finding nearby restaurants", e);
			return ResponseEntity.internalServerError()
							.body(SimpleApiResponse.error("Failed to find nearby restaurants", "nearby_restaurants_error", 500));
		}
	}
	
	/**
	 * Calculate distance between two points using Haversine formula
	 * @param lat1 Latitude of first point
	 * @param lng1 Longitude of first point
	 * @param lat2 Latitude of second point
	 * @param lng2 Longitude of second point
	 * @return Distance in kilometers
	 */
	private double calculateDistance(double lat1, double lng1, double lat2, double lng2) {
		final int R = 6371; // Earth's radius in kilometers
		
		double latDistance = Math.toRadians(lat2 - lat1);
		double lngDistance = Math.toRadians(lng2 - lng1);
		
		double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
				+ Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
				* Math.sin(lngDistance / 2) * Math.sin(lngDistance / 2);
		
		double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
		
		return R * c;
	}

	@GetMapping("/{restaurantId}")
	public ResponseEntity<SimpleApiResponse<Restaurant>> getRestaurantById(@PathVariable String restaurantId) {

		try {
			log.info("Getting restaurant by ID: {}", restaurantId);

			// Validate UUID format
			UUID uuid;
			try {
				uuid = UUID.fromString(restaurantId);
			} catch (IllegalArgumentException e) {
				return ResponseEntity.badRequest()
								.body(SimpleApiResponse.error("Invalid restaurant ID format", "invalid_restaurant_id", 400));
			}

			Restaurant restaurant = MainPlatform.mainDatabase.getRestaurantByUUID(uuid);
			if (restaurant == null) {
				return ResponseEntity.notFound().build();
			}

			return ResponseEntity.ok(SimpleApiResponse.success(restaurant, "Restaurant details retrieved successfully"));

		} catch (Exception e) {
			log.error("Error getting restaurant by ID: {}", restaurantId, e);
			return ResponseEntity.internalServerError()
							.body(SimpleApiResponse.error("Failed to get restaurant details", "restaurant_details_error", 500));
		}
	}

	// Response classes
	public static class RestaurantCountResponse {
		private int total;

		public RestaurantCountResponse() {
		}

		public RestaurantCountResponse(int total) {
			this.total = total;
		}

		public int getTotal() {
			return total;
		}

		public void setTotal(int total) {
			this.total = total;
		}
	}

	public static class RestaurantListResponse {
		private List<Restaurant> restaurants;
		private SimpleApiResponse.PaginationInfo pagination;

		public RestaurantListResponse() {
		}

		public RestaurantListResponse(List<Restaurant> restaurants, SimpleApiResponse.PaginationInfo pagination) {
			this.restaurants = restaurants;
			this.pagination = pagination;
		}

		public List<Restaurant> getRestaurants() {
			return restaurants;
		}

		public void setRestaurants(List<Restaurant> restaurants) {
			this.restaurants = restaurants;
		}

		public SimpleApiResponse.PaginationInfo getPagination() {
			return pagination;
		}

		public void setPagination(SimpleApiResponse.PaginationInfo pagination) {
			this.pagination = pagination;
		}
	}

	public static class NearbyRestaurantsResponse {
		private List<Restaurant> restaurants;
		private SimpleApiResponse.PaginationInfo pagination;

		public NearbyRestaurantsResponse() {
		}

		public NearbyRestaurantsResponse(List<Restaurant> restaurants, SimpleApiResponse.PaginationInfo pagination) {
			this.restaurants = restaurants;
			this.pagination = pagination;
		}

		public List<Restaurant> getRestaurants() {
			return restaurants;
		}

		public void setRestaurants(List<Restaurant> restaurants) {
			this.restaurants = restaurants;
		}

		public SimpleApiResponse.PaginationInfo getPagination() {
			return pagination;
		}

		public void setPagination(SimpleApiResponse.PaginationInfo pagination) {
			this.pagination = pagination;
		}
	}
}
