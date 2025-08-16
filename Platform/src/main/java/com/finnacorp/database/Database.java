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

package com.finnacorp.database;

import com.finnacorp.controllers.v1.restaurant.RestaurantMain;
import com.finnacorp.models.*;

import java.util.*;

public interface Database {
	boolean setup(String url, String username, String password);

	boolean disconnect();

	UUID createNewUser(String username, String email, String password, String verificationCode) throws Exception;

	boolean setIsVerified(UUID uuid, boolean isVerified) throws Exception;

	User getUserByEmail(String email);

	User getUserByUUID(UUID uuid);

	boolean setVerificationCode(UUID uuid, String verificationCode);

	List<BillingMethod> getBillingMethods(User user) throws Exception;


	BillingMethod getBillingMethodByUserAndCid(User user, int cid) throws Exception;

	boolean addBillingMethod(User user, BillingMethod billingMethod) throws Exception;

	RestaurantMain.getRestaurantResponse getRestaurantByUUID(UUID uuid);

	boolean deleteRestaurant(UUID uuid, User user);

	boolean doesRestaurantExist(UUID uuid);

	boolean canManageRestaurant(UUID uuid, User user);

	Menu getMenuByRestaurantUUID(UUID uuid) throws Exception;

	Menu getMenuByUUID(UUID uuid);


	RestaurantMain.getRestaurantResponse getRestaurantByMenuUUID(UUID uuid) throws Exception;

	boolean addMenu(Menu menu);

	boolean updateMenu(Menu menu);

	boolean updateUserAddress(User user, UserAddress address);

	List<UserAddress> getUserAddresses(User user);

	LinkedList<Restaurant> getNearbyRestaurants(double clientLat, double clientLon, double radius, Integer page, Integer limit);

	boolean deleteUserAddress(User user, int addressId);

	//	boolean addUserAddress(User user, String address1, String address2, String address3, String city, String country, String companyname, String latlong, String phonenumber);
	boolean addUserAddress(User user, UserAddress address);

	UserAddress getUserAddressByCid(User user, int cid);

	int getAllRestaurantCount();

	LinkedList<Restaurant> getAllRestaurantDataWithPageAndLimit(Integer page, Integer limit);

	LinkedList<Restaurant> getAllRestaurantDataWithPageAndLimitSearchByKeyword(Integer page, Integer limit, String keyword);

	int getNearbyRestaurantsCount(double clientLat, double clientLon, double radius);
}