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

import com.finnacorp.Logger;
import com.finnacorp.controllers.v1.restaurant.RestaurantMain;
import com.finnacorp.models.*;
import com.finnacorp.security.Hash;
import com.google.gson.Gson;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;

public class PostgreSQL implements Database {

	private HikariDataSource dataSource;

	public boolean setup(String url, String username, String password) {
		try {
			HikariConfig config = new HikariConfig();
			config.setJdbcUrl(url);
			config.setUsername(username);
			config.setPassword(password);
			config.setMaximumPoolSize(100);
			config.setMinimumIdle(5);
			config.setIdleTimeout(600000);
			config.setConnectionTimeout(30000);

			dataSource = new HikariDataSource(config);
			new Logger(Logger.LogLevel.INFO, "Connection pool created.").log();
			return true;
		} catch (Exception e) {
			new Logger(Logger.LogLevel.ERROR, "Error setting up connection pool: " + e.getMessage()).log();
			return false;
		}
	}

	private Connection getConnection() throws SQLException {
		return dataSource.getConnection();
	}

	public boolean disconnect() {
		if (dataSource != null) {
			dataSource.close();
			new Logger(Logger.LogLevel.INFO, "Disconnected from PostgreSQL.").log();
			return true;
		}
		return false;
	}

	public UUID createNewUser(String username, String email, String password, String verificationCode) throws Exception {
		if (username == null || email == null || password == null || verificationCode == null) {
			throw new IllegalArgumentException("One or more input parameters are null");
		}

		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(
						     "INSERT INTO pub.users (email, password_hash, verification_code, uuid, display_name) VALUES (?, ?, ?, ?, ?)")) {
			UUID uuid = UUID.randomUUID();
			statement.setString(1, email);
			statement.setString(2, Hash.BcryptHash(password));
			statement.setString(3, verificationCode);
			statement.setObject(4, uuid, Types.OTHER);
			statement.setString(5, username);
			statement.executeUpdate();

			return uuid;
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error creating new user: " + e.getMessage()).log();
			throw new Exception(e.getMessage());
		}
	}

	@Override
	public boolean setVerificationCode(UUID uuid, String verificationCode) {
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(
						     "UPDATE pub.users SET verification_code = ? WHERE uuid = ?")) {
			statement.setString(1, verificationCode);
			statement.setObject(2, uuid, Types.OTHER);
			statement.executeUpdate();
			return true;
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error setting verification code: " + e.getMessage()).log();
			return false;
		}
	}

	@Override
	public User getUserByEmail(String email) {
		String query = "SELECT * FROM pub.users WHERE email = ? LIMIT 1";
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, email);
			ResultSet resultSet = statement.executeQuery();
			if (resultSet.next()) {
				User user = new User();
				user.setUuid(UUID.fromString(resultSet.getString("uuid")));
				user.setEmail(resultSet.getString("email"));
				user.setPassword_hash(resultSet.getString("password_hash"));
				user.setC_date(resultSet.getString("c_date"));
				user.setIs_verified(resultSet.getBoolean("isverified"));
				user.setDisplay_name(resultSet.getString("display_name"));
				user.setVerification_code(resultSet.getString("verification_code"));
				return user;
			}
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error getting user by email: " + e.getMessage()).log();
		}
		return null;
	}

	@Override
	public User getUserByUUID(UUID uuid) {
		String query = "SELECT * FROM pub.users WHERE uuid = ? LIMIT 1";
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setObject(1, uuid, Types.OTHER);
			ResultSet resultSet = statement.executeQuery();
			if (resultSet.next()) {
				User user = new User();
				user.setUuid(UUID.fromString(resultSet.getString("uuid")));
				user.setEmail(resultSet.getString("email"));
				user.setPassword_hash(resultSet.getString("password_hash"));
				user.setC_date(resultSet.getString("c_date"));
				user.setIs_verified(resultSet.getBoolean("isverified"));
				user.setDisplay_name(resultSet.getString("display_name"));
				user.setVerification_code(resultSet.getString("verification_code"));
				user.setIsmerchant(resultSet.getBoolean("ismerchant"));
				if (resultSet.getString("merchantuuid") == null) {
					user.setMerchantuuid(null);
				} else {
					user.setMerchantuuid(UUID.fromString(resultSet.getString("merchantuuid")));
				}
				return user;
			}
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error getting user by UUID: " + e.getMessage()).log();
		}
		return null;
	}

	public boolean setIsVerified(UUID uuid, boolean isVerified) throws Exception {
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(
						     "UPDATE pub.users SET isverified = ? WHERE uuid = ?")) {
			statement.setBoolean(1, isVerified);
			statement.setObject(2, uuid, Types.OTHER);
			int rowsUpdated = statement.executeUpdate();
			if (rowsUpdated == 0) {
				throw new Exception("user_not_found");
			}
			return true;
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error setting isVerified: " + e.getMessage()).log();
			if (e.getMessage().contains("user_not_found")) {
				throw new Exception("user_not_found");
			}
			return false;
		}
	}


	@Override
	public List<BillingMethod> getBillingMethods(User user) throws Exception {
		String query = "SELECT * FROM pub.billingmethods WHERE useruuid = ? ORDER BY id";
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setObject(1, user.getUuid(), Types.OTHER);
			ResultSet resultSet = statement.executeQuery();
			List<BillingMethod> billingMethods = new ArrayList<>();
			Integer cId = 0;
			if (resultSet.next()) {
				do {
					cId++;
					BillingMethod billingMethod = new BillingMethod();
					billingMethod.setId(resultSet.getInt("id"));
					billingMethod.setcCardId(cId);
					billingMethod.setUseruuid(user.getUuid());
					billingMethod.setBrand(resultSet.getString("brand"));
					billingMethod.setDisplayname(resultSet.getString("displayname"));
					billingMethod.setExp(resultSet.getString("exp"));
					billingMethod.setLast4(resultSet.getString("last4"));
					billingMethod.setCustomerid(resultSet.getString("customerid"));
					billingMethod.setSource(resultSet.getString("source"));
					billingMethods.add(billingMethod);
				} while (resultSet.next());
				return billingMethods;
			} else {
				new Logger(Logger.LogLevel.INFO, "No billing methods found for user: " + user.getEmail()).log();
			}
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error getting user by UUID: " + e.getMessage()).log();
		}
		return null;
//		return new BillingMethod[0];
	}


	@Override
	public BillingMethod getBillingMethodByUserAndCid(User user, int cid) throws Exception {
		// cid is 1-based index, so we offset by (cid - 1)
		String query = "SELECT * FROM pub.billingmethods WHERE useruuid = ? ORDER BY id LIMIT 1 OFFSET ?";

		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {

			statement.setObject(1, user.getUuid(), Types.OTHER);
			statement.setInt(2, cid - 1);

			try (ResultSet resultSet = statement.executeQuery()) {
				if (resultSet.next()) {
					BillingMethod billingMethod = new BillingMethod();
					billingMethod.setId(resultSet.getInt("id"));
					billingMethod.setcCardId(cid);
					billingMethod.setUseruuid(user.getUuid());
					billingMethod.setBrand(resultSet.getString("brand"));
					billingMethod.setDisplayname(resultSet.getString("displayname"));
					billingMethod.setExp(resultSet.getString("exp"));
					billingMethod.setLast4(resultSet.getString("last4"));
					billingMethod.setCustomerid(resultSet.getString("customerid"));
					billingMethod.setSource(resultSet.getString("source"));
					return billingMethod;
				}
			}
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error getting billing method by cid: " + e.getMessage()).log();
			throw new Exception("Failed to get billing method", e);
		}
		return null;
	}

	@Override
	public boolean addBillingMethod(User user, BillingMethod billingMethod) throws Exception {
		if (user == null || billingMethod == null) {
			throw new IllegalArgumentException("User or BillingMethod is null");
		}

		String query = "INSERT INTO pub.billingmethods (useruuid, customerid, source, brand, exp, last4, displayname) VALUES (?, ?, ?, ?, ?, ?, ?)";
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setObject(1, user.getUuid(), Types.OTHER);
			statement.setString(2, billingMethod.getCustomerid());
			statement.setString(3, billingMethod.getSource());
			statement.setString(4, billingMethod.getBrand());
			statement.setString(5, billingMethod.getExp());
			statement.setString(6, billingMethod.getLast4());
			statement.setString(7, billingMethod.getDisplayname());
			int rowsInserted = statement.executeUpdate();
			return rowsInserted > 0;
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error adding billing method: " + e.getMessage()).log();
			throw new Exception(e.getMessage());
		}
	}

	@Override
	public Restaurant getRestaurantByUUID(UUID uuid) {
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(
						     "SELECT * FROM pub.restaurants WHERE uuid = ? AND isverified = true LIMIT 1")) {
			statement.setObject(1, uuid, Types.OTHER);
			ResultSet resultSet = statement.executeQuery();

			if (resultSet.next()) {
				return new Restaurant(
						resultSet.getObject("uuid", UUID.class),
						resultSet.getObject("owner", UUID.class),
						resultSet.getString("display_name"),
						resultSet.getString("main_category"),
						resultSet.getBoolean("isverified"),
						resultSet.getString("latlong")
				);			}
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error getting restaurant: " + e.getMessage()).log();
		}
		return null;
	}

	// does restaurant exist?


	@Override
	public boolean deleteRestaurant(UUID uuid, User user) {
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(
						     "DELETE FROM pub.restaurants WHERE uuid = ? AND owner = ?")) {
			statement.setObject(1, uuid, Types.OTHER);
			statement.setObject(2, user.getMerchantuuid(), Types.OTHER);
			statement.executeUpdate();
			return true;
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error deleting restaurant: " + e.getMessage()).log();
			return false;
		}
	}

	@Override
	public boolean doesRestaurantExist(UUID uuid) {
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(
						     "SELECT 1 FROM pub.restaurants WHERE uuid = ? LIMIT 1")) {
			statement.setObject(1, uuid, Types.OTHER);
			ResultSet resultSet = statement.executeQuery();
			return resultSet.next();
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error checking if restaurant exists: " + e.getMessage()).log();
			return false;
		}
	}

	@Override
	public boolean canManageRestaurant(UUID uuid, User user) {
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(
						     "SELECT 1 FROM pub.restaurants WHERE uuid = ? AND owner = ? LIMIT 1")) {
			statement.setObject(1, uuid, Types.OTHER);
			statement.setObject(2, user.getMerchantuuid(), Types.OTHER);
			ResultSet resultSet = statement.executeQuery();
			return resultSet.next();
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error checking if user can manage restaurant: " + e.getMessage()).log();
			return false;
		}
	}

	@Override
	public Menu getMenuByRestaurantUUID(UUID uuid) throws Exception {
		String query = "SELECT m.* FROM pub.restaurants r JOIN pub.menu m ON r.menu = m.uuid WHERE r.uuid = ? LIMIT 1";
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setObject(1, uuid, Types.OTHER);
			ResultSet resultSet = statement.executeQuery();
			if (resultSet.next()) {
				String content = resultSet.getString("content");
				Gson gson = new Gson();
				return gson.fromJson(content, Menu.class);
			}
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error getting menu by restaurant UUID: " + e.getMessage()).log();
			throw new Exception(e.getMessage());
		}
		return null;
	}

	@Override
	public Menu getMenuByUUID(UUID uuid) {
//		String query = "SELECT * FROM pub.menu WHERE uuid = ? LIMIT 1";
		String query = "SELECT m.content, r.uuid, r.display_name, r.main_category, r.latlong FROM pub.menu m JOIN pub.restaurants r ON m.uuid = r.menu WHERE m.uuid = ? LIMIT 1";
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setObject(1, uuid, Types.OTHER);
			ResultSet resultSet = statement.executeQuery();
			if (resultSet.next()) {
				String content = resultSet.getString("content");
				Gson gson = new Gson();
				Menu menu = gson.fromJson(content, Menu.class);
				menu.setRestaurant(new Restaurant(
								resultSet.getObject("uuid", UUID.class),
								null, // ownerUUID is not needed here
								resultSet.getString("display_name"),
								resultSet.getString("main_category"),
								null,
								resultSet.getString("latlong")
				));
				return menu;
//				return gson.fromJson(content, Menu.class);
			}
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error getting menu by restaurant UUID: " + e.getMessage()).log();
		}
		return null;
	}

	@Override
	public Restaurant getRestaurantByMenuUUID(UUID uuid) throws Exception {
		String query = "SELECT r.uuid, r.display_name, r.main_category, r.latlong, r.isverified, r.owner FROM pub.restaurants r JOIN pub.menu m ON r.menu = m.uuid WHERE m.uuid = ? LIMIT 1";
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setObject(1, uuid, Types.OTHER);
			ResultSet resultSet = statement.executeQuery();
			if (resultSet.next()) {
				return new Restaurant(
						resultSet.getObject("uuid", UUID.class),
						resultSet.getObject("owner", UUID.class),
						resultSet.getString("display_name"),
						resultSet.getString("main_category"),
						resultSet.getBoolean("isverified"),
						resultSet.getString("latlong")
						);
			}
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error getting restaurant by menu UUID: " + e.getMessage()).log();
			throw new Exception(e.getMessage());
		}
		return null;
	}

	@Override
	public boolean addMenu(Menu menu) {
		if (menu == null) {
			throw new IllegalArgumentException("Menu or Menu UUID is null");
		}

		String query = "INSERT INTO pub.menu (uuid, content, name) VALUES (?, ?::jsonb, '')";
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setObject(1, menu.getUuid(), Types.OTHER);
			statement.setString(2, new Gson().toJson(menu));
			int rowsInserted = statement.executeUpdate();
			return rowsInserted > 0;
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error adding menu: " + e.getMessage()).log();
			return false;
		}
	}

	@Override
	public boolean updateMenu(Menu menu) {
		if (menu == null) {
			throw new IllegalArgumentException("Menu or Menu UUID is null");
		}

		String query = "UPDATE pub.menu SET content = ?::jsonb WHERE uuid = ?";
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, new Gson().toJson(menu));
			statement.setObject(2, menu.getUuid(), Types.OTHER);
			int rowsUpdated = statement.executeUpdate();
			return rowsUpdated > 0;
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error updating menu: " + e.getMessage()).log();
			return false;
		}
	}

//	@Override
//	public boolean addUserAddress(User user, String address1, String address2, String address3, String city, String country, String companyname, String latlong, String phonenumber) {
//		if (user == null || address1 == null || address2 == null || city == null || country == null || latlong == null || phonenumber == null) {
//			throw new IllegalArgumentException("One or more input parameters are null");
//		}
//
//		String query = "INSERT INTO pub.user_address (useruuid, address1, address2, address3, city, country, companyname, latlong, phonenumber) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
//		try (Connection connection = getConnection();
//		     PreparedStatement statement = connection.prepareStatement(query)) {
//			statement.setObject(1, user.getUuid(), Types.OTHER);
//			statement.setString(2, address1);
//			statement.setString(3, address2);
//			statement.setString(4, address3);
//			statement.setString(5, city);
//			statement.setString(6, country);
//			statement.setString(7, companyname);
//			statement.setString(8, latlong);
//			statement.setString(9, phonenumber);
//			int rowsInserted = statement.executeUpdate();
//			return rowsInserted > 0;
//		} catch (SQLException e) {
//			new Logger(Logger.LogLevel.ERROR, "Error adding user address: " + e.getMessage()).log();
//			return false;
//		}
//	}

	@Override
	public boolean addUserAddress(User user, UserAddress address) {
		if (user == null || address == null || address.getAddress1() == null || address.getAddress2() == null || address.getCity() == null || address.getCountry() == null || address.getLatlong() == null || address.getPhonenumber() == null) {
			throw new IllegalArgumentException("User or UserAddress is invalid");
		}

		String query = "INSERT INTO pub.user_address (useruuid, address1, address2, address3, city, country, companyname, latlong, phonenumber) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setObject(1, user.getUuid(), Types.OTHER);
			statement.setString(2, address.getAddress1());
			statement.setString(3, address.getAddress2());
			statement.setString(4, address.getAddress3());
			statement.setString(5, address.getCity());
			statement.setString(6, address.getCountry());
			statement.setString(7, address.getCompanyname());
			statement.setString(8, address.getLatlong());
			statement.setString(9, address.getPhonenumber());
			int rowsInserted = statement.executeUpdate();
			return rowsInserted > 0;
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error adding user address: " + e.getMessage()).log();
			return false;
		}
	}

	@Override
	public boolean deleteUserAddress(User user, int addressId) {
		if (user == null || addressId <= 0) {
			throw new IllegalArgumentException("User or address ID is invalid");
		}

		String query = "DELETE FROM pub.user_address WHERE useruuid = ? AND id = ?";
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setObject(1, user.getUuid(), Types.OTHER);
			statement.setInt(2, addressId);
			int rowsDeleted = statement.executeUpdate();
			return rowsDeleted > 0;
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error deleting user address: " + e.getMessage()).log();
			return false;
		}
	}

	@Override
	public List<UserAddress> getUserAddresses(User user) {
		if (user == null) {
			throw new IllegalArgumentException("User is null");
		}

		String query = "SELECT * FROM pub.user_address WHERE useruuid = ? ORDER BY id";
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setObject(1, user.getUuid(), Types.OTHER);
			ResultSet resultSet = statement.executeQuery();
			List<UserAddress> addresses = new ArrayList<>();
			Integer cid = 0;
			while (resultSet.next()) {
				cid++;
				UserAddress address = new UserAddress();
				address.setId(resultSet.getInt("id"));
				address.setCid(cid);
				address.setUseruuid(user.getUuid());
				address.setAddress1(resultSet.getString("address1"));
				address.setAddress2(resultSet.getString("address2"));
				address.setAddress3(resultSet.getString("address3"));
				address.setCity(resultSet.getString("city"));
				address.setCountry(resultSet.getString("country"));
				address.setCompanyname(resultSet.getString("companyname"));
				address.setLatlong(resultSet.getString("latlong"));
				address.setPhonenumber(resultSet.getString("phonenumber"));
				addresses.add(address);
			}
			return addresses;
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error getting user addresses: " + e.getMessage()).log();
			return null;
		}
	}

	// get address by cid
	@Override
	public UserAddress getUserAddressByCid(User user, int cid) {
		if (user == null || cid <= 0) {
			return null;
//			throw new IllegalArgumentException("User or cid is invalid");
		}
		String query = "SELECT * FROM pub.user_address WHERE useruuid = ? ORDER BY id LIMIT 1 OFFSET ?";
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setObject(1, user.getUuid(), Types.OTHER);
			statement.setInt(2, cid - 1); // cid is 1-based index
			ResultSet resultSet = statement.executeQuery();
			if (resultSet.next()) {
				UserAddress address = new UserAddress();
				address.setId(resultSet.getInt("id"));
				address.setCid(cid);
				address.setUseruuid(user.getUuid());
				address.setAddress1(resultSet.getString("address1"));
				address.setAddress2(resultSet.getString("address2"));
				address.setAddress3(resultSet.getString("address3"));
				address.setCity(resultSet.getString("city"));
				address.setCountry(resultSet.getString("country"));
				address.setCompanyname(resultSet.getString("companyname"));
				address.setLatlong(resultSet.getString("latlong"));
				address.setPhonenumber(resultSet.getString("phonenumber"));
				return address;
			}
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error getting user address by cid: " + e.getMessage()).log();
		}
		return null;
	}

	@Override
	public boolean updateUserAddress(User user, UserAddress address) {
		if (user == null || address == null || address.getId() <= 0) {
			throw new IllegalArgumentException("User or UserAddress is invalid");
		}

		String query = "UPDATE pub.user_address SET address1 = ?, address2 = ?, address3 = ?, city = ?, country = ?, companyname = ?, latlong = ?, phonenumber = ? WHERE useruuid = ? AND id = ?";
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, address.getAddress1());
			statement.setString(2, address.getAddress2());
			statement.setString(3, address.getAddress3());
			statement.setString(4, address.getCity());
			statement.setString(5, address.getCountry());
			statement.setString(6, address.getCompanyname());
			statement.setString(7, address.getLatlong());
			statement.setString(8, address.getPhonenumber());
			statement.setObject(9, user.getUuid(), Types.OTHER);
			statement.setInt(10, address.getId());
			int rowsUpdated = statement.executeUpdate();
			return rowsUpdated > 0;
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error updating user address: " + e.getMessage()).log();
			return false;
		}
	}

	@Override
	public int getAllRestaurantCount() {
		String query = "SELECT COUNT(*) AS total FROM pub.restaurants WHERE isverified = true";
		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			ResultSet resultSet = statement.executeQuery();
			if (resultSet.next()) {
				return resultSet.getInt("total");
			}
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error getting total count of all restaurants: " + e.getMessage()).log();
		}
		return 0;
	}

	@Override
	public LinkedList<Restaurant> getAllRestaurantDataWithPageAndLimit(Integer page, Integer limit) {
		String query = """
						SELECT * FROM pub.restaurants r LIMIT ? OFFSET ?;
						""";

		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setInt(1, limit);
			statement.setInt(2, (page - 1) * limit);
			ResultSet resultSet = statement.executeQuery();

			LinkedList<Restaurant> restaurants = new LinkedList<>();

			while (resultSet.next()) {
				Restaurant restaurant = new Restaurant(
								UUID.fromString(resultSet.getString("uuid")),
								null,
								resultSet.getString("display_name"),
								resultSet.getString("main_category"),
								resultSet.getBoolean("isverified"),
								resultSet.getString("latlong")
				);
				restaurants.add(restaurant);
			}

			return restaurants;
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error getting all restaurants with page and limit: " + e.getMessage()).log();
		}
		return null;
	}

	@Override
	public LinkedList<Restaurant> getAllRestaurantDataWithPageAndLimitSearchByKeyword(Integer page, Integer limit, String keyword) {
		String query = """
						SELECT
							*,
							similarity(
								lower(f_unaccent(display_name)),
								lower(f_unaccent(?))
							) AS score
						FROM
							restaurants
						WHERE
							lower(f_unaccent(display_name)) % lower(f_unaccent(?))
						ORDER BY
							similarity(
								lower(f_unaccent(display_name)),
								lower(f_unaccent(?))
							) DESC
						LIMIT 15;
						""";

		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(query)) {
			statement.setString(1, keyword);
			statement.setString(2, keyword);
			statement.setString(3, keyword);
			ResultSet resultSet = statement.executeQuery();

			LinkedList<Restaurant> restaurants = new LinkedList<>();

			while (resultSet.next()) {
				Restaurant restaurant = new Restaurant(
								UUID.fromString(resultSet.getString("uuid")),
								null,
								resultSet.getString("display_name"),
								resultSet.getString("main_category"),
								resultSet.getBoolean("isverified"),
								resultSet.getString("latlong")
				);
				restaurants.add(restaurant);
			}

			return restaurants;
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error getting all restaurants with page and limit: " + e.getMessage()).log();
		}
		return null;
	}

	@Override
	public LinkedList<Restaurant> getNearbyRestaurants(double clientLat, double clientLon, double radius, Integer page, Integer limit) {
		String sql = """
						SELECT 
						*,
						split_part(latlong, ',', 1)::DOUBLE PRECISION AS latitude,
						split_part(latlong, ',', 2)::DOUBLE PRECISION AS longitude,
						(6371 * ACOS(
						  COS(RADIANS(?)) * COS(RADIANS(split_part(latlong, ',', 1)::DOUBLE PRECISION)) *
						  COS(RADIANS(split_part(latlong, ',', 2)::DOUBLE PRECISION) - RADIANS(?)) +
						  SIN(RADIANS(?)) * SIN(RADIANS(split_part(latlong, ',', 1)::DOUBLE PRECISION))
						)) AS distance
						FROM pub.restaurants
						WHERE isverified = true
						AND (6371 * ACOS(
						  COS(RADIANS(?)) * COS(RADIANS(split_part(latlong, ',', 1)::DOUBLE PRECISION)) *
						  COS(RADIANS(split_part(latlong, ',', 2)::DOUBLE PRECISION) - RADIANS(?)) +
						  SIN(RADIANS(?)) * SIN(RADIANS(split_part(latlong, ',', 1)::DOUBLE PRECISION))
						)) <= ?
						ORDER BY distance
						LIMIT ? OFFSET ?;
						""";

		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(sql)) {

			LinkedList<Restaurant> restaurants = new LinkedList<>();

			// Set query parameters
			statement.setDouble(1, clientLat);
			statement.setDouble(2, clientLon);
			statement.setDouble(3, clientLat);
			statement.setDouble(4, clientLat);
			statement.setDouble(5, clientLon);
			statement.setDouble(6, clientLat);
			statement.setDouble(7, radius);

			int offset = (page - 1) * limit;
			statement.setInt(8, limit);
			statement.setInt(9, offset);

			ResultSet resultSet = statement.executeQuery();

			// Process the result set
			while (resultSet.next()) {
				Restaurant restaurant = new Restaurant(
								UUID.fromString(resultSet.getString("uuid")),
								null,
								resultSet.getString("display_name"),
								resultSet.getString("main_category"),
								resultSet.getBoolean("isverified"),
								resultSet.getString("latlong")
				);
				restaurants.add(restaurant);
			}
			return restaurants;
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error getting nearby restaurants: " + e.getMessage()).log();
		}
		return null;
	}

	public int getNearbyRestaurantsCount(double clientLat, double clientLon, double radius) {
		String countSql = """
						SELECT COUNT(*) AS total
						FROM pub.restaurants
						WHERE isverified = true
						  AND (6371 * ACOS(
						        COS(RADIANS(?)) * COS(RADIANS(split_part(latlong, ',', 1)::DOUBLE PRECISION)) *
						        COS(RADIANS(split_part(latlong, ',', 2)::DOUBLE PRECISION) - RADIANS(?)) +
						        SIN(RADIANS(?)) * SIN(RADIANS(split_part(latlong, ',', 1)::DOUBLE PRECISION))
						      )) <= ?;
						""";

		try (Connection connection = getConnection();
		     PreparedStatement statement = connection.prepareStatement(countSql)) {

			// Set query parameters
			statement.setDouble(1, clientLat);
			statement.setDouble(2, clientLon);
			statement.setDouble(3, clientLat);
			statement.setDouble(4, radius);

			ResultSet resultSet = statement.executeQuery();

			if (resultSet.next()) {
				return resultSet.getInt("total");
			}
		} catch (SQLException e) {
			new Logger(Logger.LogLevel.ERROR, "Error getting total count of nearby restaurants: " + e.getMessage()).log();
		}
		return 0; // Return 0 if there is an error
	}
}