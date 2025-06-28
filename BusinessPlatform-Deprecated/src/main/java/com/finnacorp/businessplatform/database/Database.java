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

package com.finnacorp.businessplatform.database;

import com.finnacorp.businessplatform.controllers.requests.NewLocationRequest;
import com.finnacorp.businessplatform.model.MenuItem;
import com.finnacorp.businessplatform.model.Restaurant;
import com.finnacorp.businessplatform.model.Users;

import java.util.*;

public interface Database {
		boolean setup(String url, String username, String password);

		boolean disconnect();

		UUID createNewUser(String username, String email, String password, String verificationCode) throws Exception;

		boolean setIsVerified(UUID uuid, boolean isVerified) throws Exception;

		Users getUserByEmail(String email);

		Users getUserByUUID(UUID uuid);

		boolean setVerificationCode(UUID uuid, String verificationCode);

		Restaurant getRestaurant(UUID uuid);

		Map<String, Object> getMenus(UUID restaurant_uuid, Boolean unfiltered);

		Map<String, Object> getMenu(UUID restaurant_uuid, Integer menu_id);

		List<HashMap<String, Object>> getNearbyRestaurants(double clientLat, double clientLon, double radius, Integer page, Integer limit);

		int getNearbyRestaurantsCount(double clientLat, double clientLon, double radius);

		boolean updateMenu(UUID restaurant_uuid, Integer menu_id, List<MenuItem> menu);

		boolean addMenu(UUID restaurant_uuid, List<MenuItem> menu);

		boolean deleteMenu(UUID restaurant_uuid, Integer menu_id);

		String addLocation(Users user, NewLocationRequest location, Restaurant restaurant);

		List<HashMap<String, Object>> getLocations(UUID restaurant, Boolean showUnverified, Boolean isOwner);

		boolean removeLocation(String key, Restaurant restaurant);

		boolean doesLocationExist(String key, Restaurant restaurant);

		boolean addRestaurant(Restaurant restaurant);

		boolean updateRestaurant(Restaurant restaurant);

		boolean deleteRestaurant(UUID uuid);

		List<HashMap<String, String>> getUploadsByOwnerPage(UUID owner, Integer page, Integer limit);

		List<HashMap<String, String>> getUploadsByOwner(UUID owner);

		HashMap<String, String> getUploadByOwnerAndPath(UUID owner, String path);

		HashMap<String, String> getUploadByPath(String path);

		HashMap<String, String> getUploadByUUIDKey(String key);

		boolean addUpload(UUID owner, String path, HashMap<String, String> metadata);

		boolean removeUpload(UUID owner, String path);

		Map<Object, Object> getAllRestaurantDataWithPageAndLimit(Integer page, Integer limit);

		ArrayList<Map<String, Object>> getRestaurantByUuid(UUID uuid);

		Map<Object, Object> getAllRestaurantDataWithPageAndLimitOwned(UUID user_uuid, Integer page, Integer limit);

//		RestaurantResponse getRestaurantWithLocations(UUID uuid, Boolean showUnverified);
//		List<HashMap<String, Object>> getRestaurantAndLocation(UUID restaurant, Boolean showUnverified);
//		boolean doesUserOwnRestaurant(UUID user_uuid, UUID restaurant_uuid);
//		Integer getTotalPagesRestaurants(Integer limit);
//		boolean isUserVerified(UUID uuid);
//		List<Restaurant> getRestaurantsOwnedByUser(UUID user_uuid);
//		List<Restaurant> getRestaurants(Integer page, Integer limit);
}