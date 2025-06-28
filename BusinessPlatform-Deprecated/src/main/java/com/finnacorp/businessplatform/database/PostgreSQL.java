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

import com.finnacorp.businessplatform.Logger;
import com.finnacorp.businessplatform.controllers.requests.NewLocationRequest;
import com.finnacorp.businessplatform.enums.RestaurantCategory;
import com.finnacorp.businessplatform.model.Location;
import com.finnacorp.businessplatform.model.MenuItem;
import com.finnacorp.businessplatform.model.Restaurant;
import com.finnacorp.businessplatform.model.Users;
import com.finnacorp.businessplatform.security.Hash;
import com.google.gson.Gson;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.*;
import java.util.*;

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
								     "INSERT INTO database.users (email, password_hash, verification_code, uuid, display_name) VALUES (?, ?, ?, ?, ?)")) {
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

		public boolean setIsVerified(UUID uuid, boolean isVerified) throws Exception {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "UPDATE database.users SET isverified = ? WHERE uuid = ?")) {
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

//		@Override
//		public List<Restaurant> getRestaurants(Integer page, Integer limit) {
//				List<Restaurant> restaurants = new ArrayList<>();
//				try (Connection connection = getConnection();
//				     PreparedStatement statement = connection.prepareStatement(
//								     // isverified
//								     "SELECT * FROM database.restaurants WHERE isverified = true LIMIT ? OFFSET ?")) {
//						int offset = (page - 1) * limit;
//						statement.setInt(1, limit);
//						statement.setInt(2, offset);
//						ResultSet resultSet = statement.executeQuery();
//
//						while (resultSet.next()) {
//								Restaurant restaurant = new Restaurant();
//								restaurant.setUuid(UUID.fromString(resultSet.getString("uuid")));
//								restaurant.setOwner(UUID.fromString(resultSet.getString("owner")));
//								restaurant.setDisplayName(resultSet.getString("display_name"));

		/// /                restaurant.setLocation(resultSet.getString("location"));
//								restaurant.setKey(resultSet.getLong("key"));
//								restaurant.setMainCategory(RestaurantCategory.valueOf(resultSet.getString("main_category")));
//								restaurants.add(restaurant);
//						}
//						return restaurants;
//				} catch (SQLException e) {
//						new Logger(Logger.LogLevel.ERROR, "Error getting restaurants: " + e.getMessage()).log();
//				}
//				return null;
//		}
		@Override
		public List<HashMap<String, Object>> getNearbyRestaurants(double clientLat, double clientLon, double radius, Integer page, Integer limit) {
				List<HashMap<String, Object>> restaurants = new ArrayList<>();
				String sql = """
								    SELECT 
								        restaurant AS restaurantUUID,
								        split_part(latlong, ',', 1)::DOUBLE PRECISION AS latitude,
								        split_part(latlong, ',', 2)::DOUBLE PRECISION AS longitude,
								        (6371 * ACOS(
								            COS(RADIANS(?)) * COS(RADIANS(split_part(latlong, ',', 1)::DOUBLE PRECISION)) *
								            COS(RADIANS(split_part(latlong, ',', 2)::DOUBLE PRECISION) - RADIANS(?)) +
								            SIN(RADIANS(?)) * SIN(RADIANS(split_part(latlong, ',', 1)::DOUBLE PRECISION))
								        )) AS distance
								    FROM database.locations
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
								HashMap<String, Object> restaurant = new HashMap<>();
//                restaurant.put("restaurantUUID", resultSet.getString("restaurantUUID"));
								restaurant.put("restaurant", getRestaurantByUuid(UUID.fromString(resultSet.getString("restaurantUUID"))).get(0));
								restaurant.put("latitude", resultSet.getDouble("latitude"));
								restaurant.put("longitude", resultSet.getDouble("longitude"));
								restaurant.put("distance", resultSet.getDouble("distance"));
								restaurants.add(restaurant);
						}
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error getting nearby restaurants: " + e.getMessage()).log();
				}
				return restaurants;
		}

		public int getNearbyRestaurantsCount(double clientLat, double clientLon, double radius) {
				String countSql = """
								SELECT COUNT(*) AS total
								FROM database.locations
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

		@Override
		public Restaurant getRestaurant(UUID uuid) {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "SELECT * FROM database.restaurants WHERE uuid = ? AND isverified = true")) {
						statement.setObject(1, uuid, Types.OTHER);
						ResultSet resultSet = statement.executeQuery();

						if (resultSet.next()) {
								Restaurant restaurant = new Restaurant();
								restaurant.setUuid(UUID.fromString(resultSet.getString("uuid")));
								restaurant.setOwner(UUID.fromString(resultSet.getString("owner")));
								restaurant.setDisplayName(resultSet.getString("display_name"));
//                restaurant.setLocation(resultSet.getString("location"));
								restaurant.setKey(resultSet.getLong("key"));
								restaurant.setMainCategory(RestaurantCategory.valueOf(resultSet.getString("main_category")));
								return restaurant;
						}
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error getting restaurant: " + e.getMessage()).log();
				}
				return null;
		}

//		@Override
//		public Restaurant getRestaurant(UUID uuid) {
//				try (Connection connection = getConnection();
//				     PreparedStatement statement = connection.prepareStatement(
//								     "SELECT * FROM database.restaurants WHERE uuid = ? AND isverified = true")) {
//						statement.setObject(1, uuid, Types.OTHER);
//						ResultSet resultSet = statement.executeQuery();
//
//						if (resultSet.next()) {
//								Restaurant restaurant = new Restaurant();
//								restaurant.setUuid(UUID.fromString(resultSet.getString("uuid")));
//								restaurant.setOwner(UUID.fromString(resultSet.getString("owner")));
//								restaurant.setDisplayName(resultSet.getString("display_name"));

		/// /                restaurant.setLocation(resultSet.getString("location"));
//								restaurant.setKey(resultSet.getLong("key"));
//								restaurant.setMainCategory(RestaurantCategory.valueOf(resultSet.getString("main_category")));
//								return restaurant;
//						}
//				} catch (SQLException e) {
//						new Logger(Logger.LogLevel.ERROR, "Error getting restaurant: " + e.getMessage()).log();
//				}
//				return null;
//		}
//		@Override
//		public List<Restaurant> getRestaurantsOwnedByUser(UUID user_uuid) {
//				List<Restaurant> restaurants = new ArrayList<>();
//				try (Connection connection = getConnection();
//				     PreparedStatement statement = connection.prepareStatement(
//								     "SELECT * FROM database.restaurants WHERE owner = ?")) {
//						statement.setObject(1, user_uuid, Types.OTHER);
//						ResultSet resultSet = statement.executeQuery();
//
//						while (resultSet.next()) {
//								Restaurant restaurant = new Restaurant();
//								restaurant.setUuid(UUID.fromString(resultSet.getString("uuid")));
//								restaurant.setOwner(UUID.fromString(resultSet.getString("owner")));
//								restaurant.setDisplayName(resultSet.getString("display_name"));

		/// /                restaurant.setLocation(resultSet.getString("location"));
//								restaurant.setKey(resultSet.getLong("key"));
//								restaurant.setMainCategory(RestaurantCategory.valueOf(resultSet.getString("main_category")));
//								restaurants.add(restaurant);
//						}
//						return restaurants;
//				} catch (SQLException e) {
//						new Logger(Logger.LogLevel.ERROR, "Error getting restaurants owned by user: " + e.getMessage()).log();
//				}
//				return null;
//		}
		@Override
		public Map<String, Object> getMenus(UUID restaurantUuid, Boolean unfiltered) {
				Map<String, Object> menus = new HashMap<>();

				// SQL query to fetch menus
				String query = "SELECT key, menuName, menu FROM database.menu WHERE restaurant = ?";

				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(query)) {

						statement.setObject(1, restaurantUuid, Types.OTHER);

						try (ResultSet resultSet = statement.executeQuery()) {
								Gson gson = new Gson(); // Instantiate Gson once
								int index = 0; // For numbered keys if unfiltered is false

								while (resultSet.next()) {
										String key = unfiltered ? resultSet.getString("key") : String.valueOf(index++);
										String menuName = resultSet.getString("menuName");
										Object menu = gson.fromJson(resultSet.getString("menu"), Object.class);

										// Populate menu details
										Map<String, Object> menuDetails = new HashMap<>();
										menuDetails.put("menuName", menuName);
										menuDetails.put("menu", menu);

										menus.put(key, menuDetails);
								}
						}

				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error getting menus: " + e.getMessage()).log();
				}

				return menus;
		}


		@Override
		public Map<String, Object> getMenu(UUID restaurant_uuid, Integer menu_id) {
				Map<String, Object> menus = new HashMap<>();
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "SELECT * FROM database.menu WHERE restaurant = ? AND key = ?")) {
						statement.setObject(1, restaurant_uuid, Types.OTHER);
						statement.setInt(2, menu_id);
						ResultSet resultSet = statement.executeQuery();
						Gson gson = new Gson();
						while (resultSet.next()) {
								String menuName = resultSet.getString("menuName");
								Object menu = gson.fromJson(resultSet.getString("menu"), Object.class);

								Map<String, Object> menuDetails = new HashMap<>();
								menuDetails.put("menuName", menuName);
								menuDetails.put("menu", menu);

								menus.put(menu_id.toString(), menuDetails);
						}
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error getting menus: " + e.getMessage()).log();
				}
				return menus;
		}

//		@Override
//		public Integer getTotalPagesRestaurants(Integer limit) {
//				try (Connection connection = getConnection();
//				     PreparedStatement statement = connection.prepareStatement(
//								     "SELECT COUNT(*) FROM database.restaurants WHERE isverified = true")) {
//						ResultSet resultSet = statement.executeQuery();
//						if (resultSet.next()) {
//								return (int) Math.ceil(resultSet.getInt(1) / (double) limit);
//						}
//				} catch (SQLException e) {
//						new Logger(Logger.LogLevel.ERROR, "Error getting total pages: " + e.getMessage()).log();
//				}
//				return null;
//		}

//    @Override
//    public boolean updateMenu(UUID restaurant_uuid, String key) {
//        // check if menu is valid json
//        try {
//            Gson gson = new Gson();
//            gson.fromJson(menu, Object.class);
//        } catch (Exception e) {
//            new Logger(Logger.LogLevel.ERROR, "Error updating menu: " + e.getMessage()).log();
//            return false;
//        }
//
//        // dont insert, just update by restaurant uuid
//        try (Connection connection = getConnection();
//             PreparedStatement statement = connection.prepareStatement(
//                     "UPDATE database.menu SET menu = ? WHERE restaurant = ?")) {
//            statement.setString(1, menu);
//            statement.setObject(2, restaurant_uuid, Types.OTHER);
//            statement.executeUpdate();
//            return true;
//        } catch (SQLException e) {
//            new Logger(Logger.LogLevel.ERROR, "Error updating menu: " + e.getMessage()).log();
//            return false;
//        }
//    }

		@Override
		public String addLocation(Users user, NewLocationRequest location, Restaurant restaurant) {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "INSERT INTO database.locations (restaurant, phone, latlong) VALUES (?, ?, ?) RETURNING key")) {

						statement.setObject(1, restaurant.getUuid(), Types.OTHER);
						statement.setString(2, location.getPhone());
						statement.setString(3, location.getLocation().toString());

						ResultSet resultSet = statement.executeQuery(); // Use executeQuery instead of executeUpdate
						if (resultSet.next()) {
								return resultSet.getString("key");
						}
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error adding location: " + e.getMessage()).log();
				}
				return null;
		}

//		@Override
//		public boolean doesUserOwnRestaurant(UUID user_uuid, UUID restaurant_uuid) {
//				try (Connection connection = getConnection();
//				     PreparedStatement statement = connection.prepareStatement(
//								     "SELECT * FROM database.restaurants WHERE owner = ? AND uuid = ?")) {
//						statement.setObject(1, user_uuid, Types.OTHER);
//						statement.setObject(2, restaurant_uuid, Types.OTHER);
//						ResultSet resultSet = statement.executeQuery();
//						return resultSet.next();
//				} catch (SQLException e) {
//						new Logger(Logger.LogLevel.ERROR, "Error checking if user owns restaurant: " + e.getMessage()).log();
//				}
//				return false;
//		}

//		@Override
//		public RestaurantResponse getRestaurantWithLocations(UUID uuid, Boolean showUnverified) {
//				String query = """
//								    SELECT DISTINCT
//								        r.uuid,
//								        r.display_name AS displayName,
//								        r.isverified,
//								        r.main_category AS category,
//								        r.is_menu_available AS isMenuAvailable,
//								        l.phone,
//								        l.latlong,
//								        l.isverified AS location_verified,
//								        l.key AS location_key,
//								        m.restaurant AS menu
//								    FROM
//								        restaurants r
//								    LEFT JOIN
//								        locations l ON r.uuid = l.restaurant
//								    LEFT JOIN
//								        menu m ON r.uuid = m.restaurant
//								    WHERE
//								        r.isverified = TRUE
//								        AND r.uuid = ?
//								        AND (l.isverified = TRUE OR ?)
//								""";
//
//				try (Connection connection = getConnection();
//				     PreparedStatement statement = connection.prepareStatement(query)) {
//
//						// Set query parameters
//						statement.setObject(1, uuid, Types.OTHER);
//						statement.setBoolean(2, showUnverified);
//
//						try (ResultSet resultSet = statement.executeQuery()) {
//								RestaurantResponse restaurant = null;
//								List<LocationResponse> locations = new ArrayList<>();
//
//								while (resultSet.next()) {
//										if (restaurant == null) {
//												// Map restaurant-level data
//												restaurant = new RestaurantResponse();
//												restaurant.setUuid(resultSet.getObject("uuid", UUID.class));
//												restaurant.setDisplayName(resultSet.getString("displayName"));
//												restaurant.setCategory(resultSet.getString("category"));
//												restaurant.setMenuAvailable(resultSet.getBoolean("isMenuAvailable"));
//										}
//
//										// Map location-level data
//										if (resultSet.getString("phone") != null) {
//												LocationResponse location = new LocationResponse();
//												location.setPhone(resultSet.getString("phone"));
//
//												// Parse latlong into latitude and longitude
//												String latlong = resultSet.getString("latlong");
//												if (latlong != null) {
//														String[] latlongParts = latlong.replace("(", "").replace(")", "").split(",");
//														location.setLatitude(Double.parseDouble(latlongParts[0].trim()));
//														location.setLongitude(Double.parseDouble(latlongParts[1].trim()));
//												}
//
//												locations.add(location);
//										}
//								}
//
//								if (restaurant != null) {
//										restaurant.setLocations(locations);
//								}
//
//								return restaurant;
//						}
//				} catch (SQLException e) {
//						new Logger(Logger.LogLevel.ERROR, "Error fetching restaurant with locations: " + e.getMessage()).log();
//						throw new RuntimeException("Failed to fetch restaurant and locations", e);
//				}
//		}

		@Override
		public List<HashMap<String, Object>> getLocations(UUID restaurant, Boolean showUnverified, Boolean isOwner) {
				List<HashMap<String, Object>> locations = new ArrayList<>();

				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     String.format("SELECT phone, latlong, key, isverified FROM database.locations WHERE restaurant = ? %s",
												     showUnverified ? "" : "AND isverified = true"))) {

						statement.setObject(1, restaurant, Types.OTHER);

						try (ResultSet resultSet = statement.executeQuery()) {
								while (resultSet.next()) {
										HashMap<String, Object> location = new HashMap<>();
										Location l = new Location(resultSet.getString("latlong"));
										location.put("phone", resultSet.getString("phone"));
										location.put("latitude", l.getLatitude());
										location.put("longitude", l.getLongitude());
										if (isOwner) {
												location.put("key", resultSet.getString("key"));
												location.put("isverified", resultSet.getBoolean("isverified"));
										}
										locations.add(location);
								}
						}
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error getting locations: " + e.getMessage()).log();
						// Optionally rethrow or handle based on business requirements
						throw new RuntimeException("Failed to fetch locations", e);
				}

				return locations;
		}

		@Override
		public boolean removeLocation(String key, Restaurant restaurant) {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "DELETE FROM database.locations WHERE key = ? AND restaurant = ?")) {
						statement.setInt(1, Integer.parseInt(key));
						statement.setObject(2, restaurant.getUuid(), Types.OTHER);
						statement.executeUpdate();
						return true;
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error removing location: " + e.getMessage()).log();
						return false;
				}
		}

		@Override
		public boolean doesLocationExist(String key, Restaurant restaurant) {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "SELECT * FROM database.locations WHERE key = ? AND restaurant = ?")) {
						statement.setInt(1, Integer.parseInt(key));
						statement.setObject(2, restaurant.getUuid(), Types.OTHER);
						ResultSet resultSet = statement.executeQuery();
						return resultSet.next();
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error checking if location exists: " + e.getMessage()).log();
				}
				return false;
		}

		@Override
		public boolean addRestaurant(Restaurant restaurant) {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "INSERT INTO database.restaurants (uuid, owner, display_name, main_category) VALUES (?, ?, ?, ?)")) {
						statement.setObject(1, restaurant.getUuid(), Types.OTHER);
						statement.setObject(2, restaurant.getOwner(), Types.OTHER);
						statement.setString(3, restaurant.getDisplayName());
						statement.setString(4, restaurant.getMainCategory().name());
						statement.executeUpdate();
						return true;
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error adding restaurant: " + e.getMessage()).log();
						return false;
				}
		}

		@Override
		public boolean updateRestaurant(Restaurant restaurant) {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "UPDATE `database`.restaurants SET owner = ?, display_name = ?, location = ?, key = ?, main_category = ? WHERE uuid = ?")) {
						statement.setString(1, restaurant.getOwner().toString());
						statement.setString(2, restaurant.getDisplayName());
//            statement.setString(3, restaurant.getLocation());
						statement.setLong(4, restaurant.getKey());
						statement.setString(5, restaurant.getMainCategory().name());
						statement.setString(6, restaurant.getUuid().toString());
						statement.executeUpdate();
						return true;
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error updating restaurant: " + e.getMessage()).log();
						return false;
				}
		}

		@Override
		public boolean deleteRestaurant(UUID uuid) {
				String deleteQuery = """
								    WITH deleted_locations AS (
								        DELETE FROM database.locations
								        WHERE restaurant = ?
								        RETURNING restaurant
								    ),
								    deleted_menus AS (
								        DELETE FROM database.menu
								        WHERE restaurant = ?
								        RETURNING restaurant
								    )
								    DELETE FROM database.restaurants
								    WHERE uuid = ?;
								""";

				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(deleteQuery)) {

						// Set the UUID for all placeholders
						statement.setObject(1, uuid, Types.OTHER);
						statement.setObject(2, uuid, Types.OTHER);
						statement.setObject(3, uuid, Types.OTHER);

						// Execute the query
						statement.executeUpdate();
						return true;

				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error removing restaurant: " + e.getMessage()).log();
						return false;
				}
		}

		@Override
		public List<HashMap<String, String>> getUploadsByOwner(UUID owner) {
				List<HashMap<String, String>> uploads = new ArrayList<>();
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "SELECT * FROM database.s3uploads WHERE owner = ?")) {
						statement.setObject(1, owner, Types.OTHER);
						ResultSet resultSet = statement.executeQuery();
						while (resultSet.next()) {
								HashMap<String, String> upload = new HashMap<>();
								upload.put("path", resultSet.getString("path"));
								upload.put("description", resultSet.getString("uploadname"));
								upload.put("alt", resultSet.getString("alt"));
								upload.put("publicaccess", resultSet.getString("publicaccess"));
								uploads.add(upload);
						}
						return uploads;
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error getting uploads by owner: " + e.getMessage()).log();
				}
				return null;
		}

		@Override
		public List<HashMap<String, String>> getUploadsByOwnerPage(UUID owner, Integer page, Integer limit) {
				List<HashMap<String, String>> uploads = new ArrayList<>();
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "SELECT * FROM database.s3uploads WHERE owner = ? LIMIT ? OFFSET ?")) {
						int offset = (page - 1) * limit;
						if (offset < 0) {
								offset = 0;
						}
						statement.setObject(1, owner, Types.OTHER);
						statement.setInt(2, limit);
						statement.setInt(3, offset);
						ResultSet resultSet = statement.executeQuery();
						while (resultSet.next()) {
								HashMap<String, String> upload = new HashMap<>();
								upload.put("path", resultSet.getString("path"));
								upload.put("description", resultSet.getString("uploadname"));
								upload.put("alt", resultSet.getString("alt"));
								upload.put("publicaccess", resultSet.getString("publicaccess"));
								uploads.add(upload);
						}
						return uploads;
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error getting uploads by owner: " + e.getMessage()).log();
				}
				return null;
		}

		@Override
		public HashMap<String, String> getUploadByOwnerAndPath(UUID owner, String path) {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "SELECT * FROM database.s3uploads WHERE owner = ? AND path = ?")) {
						statement.setObject(1, owner, Types.OTHER);
						statement.setString(2, path);
						ResultSet resultSet = statement.executeQuery();
						if (resultSet.next()) {
								HashMap<String, String> upload = new HashMap<>();
								upload.put("path", resultSet.getString("path"));
								upload.put("description", resultSet.getString("uploadname"));
								upload.put("alt", resultSet.getString("alt"));
								upload.put("publicaccess", resultSet.getString("publicaccess"));
								return upload;
						}
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error getting upload by owner and path: " + e.getMessage()).log();
				}
				return null;
		}

		@Override
		public HashMap<String, String> getUploadByPath(String path) {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "SELECT * FROM database.s3uploads WHERE path = ?")) {
						statement.setString(1, path);
						ResultSet resultSet = statement.executeQuery();
						if (resultSet.next()) {
								HashMap<String, String> upload = new HashMap<>();
								upload.put("path", resultSet.getString("path"));
								upload.put("description", resultSet.getString("uploadname"));
								upload.put("alt", resultSet.getString("alt"));
								upload.put("publicaccess", resultSet.getBoolean("publicaccess") ? "true" : "false");
								return upload;
						}
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error getting upload by path: " + e.getMessage()).log();
				}
				return null;
		}

		@Override
		public HashMap<String, String> getUploadByUUIDKey(String key) {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "SELECT * FROM database.s3uploads WHERE uuid = ?")) {
						statement.setObject(1, UUID.fromString(key), Types.OTHER);
						ResultSet resultSet = statement.executeQuery();
						if (resultSet.next()) {
								HashMap<String, String> upload = new HashMap<>();
								upload.put("path", resultSet.getString("path"));
								upload.put("description", resultSet.getString("uploadname"));
								upload.put("alt", resultSet.getString("alt"));
								upload.put("publicaccess", resultSet.getBoolean("publicaccess") ? "true" : "false");
								return upload;
						}
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error getting upload by UUID key: " + e.getMessage()).log();
				}
				return null;
		}

		@Override
		public boolean addUpload(UUID owner, String path, HashMap<String, String> metadata) {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "INSERT INTO database.s3uploads (owner, path, alt, uploadname) VALUES (?, ?, ?, ?)")) {
						statement.setObject(1, owner, Types.OTHER);
						statement.setString(2, path);
						statement.setString(3, metadata.getOrDefault("alt", null));
						statement.setString(4, metadata.getOrDefault("uploadname", null));
						statement.executeUpdate();
						return true;
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error adding upload: " + e.getMessage()).log();
						return false;
				}
		}

		@Override
		public boolean removeUpload(UUID owner, String path) {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "DELETE FROM database.s3uploads WHERE owner = ? AND path = ?")) {
						statement.setObject(1, owner, Types.OTHER);
						statement.setString(2, path);
						statement.executeUpdate();
						return true;
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error removing upload: " + e.getMessage()).log();
						return false;
				}
		}

//		@Override
//		public boolean isUserVerified(UUID uuid) {
//				try (Connection connection = getConnection();
//				     PreparedStatement statement = connection.prepareStatement(
//								     "SELECT isverified FROM database.users WHERE uuid = ?")) {
//						statement.setObject(1, uuid, Types.OTHER);
//						ResultSet resultSet = statement.executeQuery();
//						if (resultSet.next()) {
//								return resultSet.getBoolean("isverified");
//						}
//				} catch (SQLException e) {
//						new Logger(Logger.LogLevel.ERROR, "Error checking if user is verified: " + e.getMessage()).log();
//				}
//				return false;
//		}

		@Override
		public boolean setVerificationCode(UUID uuid, String verificationCode) {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "UPDATE database.users SET verification_code = ? WHERE uuid = ?")) {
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
		public Users getUserByEmail(String email) {
				String query = "SELECT * FROM database.users WHERE email = ?";
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(query)) {
						statement.setString(1, email);
						ResultSet resultSet = statement.executeQuery();
						if (resultSet.next()) {
								Users user = new Users();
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
		public Users getUserByUUID(UUID uuid) {
				String query = "SELECT * FROM database.users WHERE uuid = ?";
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(query)) {
						statement.setObject(1, uuid, Types.OTHER);
						ResultSet resultSet = statement.executeQuery();
						if (resultSet.next()) {
								Users user = new Users();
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
						new Logger(Logger.LogLevel.ERROR, "Error getting user by UUID: " + e.getMessage()).log();
				}
				return null;
		}

		/*
		I know this is a warcrime, but I'm not sure how to do it better.
		pls don't look at it too much :3
		 */
		@Override
		public Map<Object, Object> getAllRestaurantDataWithPageAndLimit(Integer page, Integer limit) {
				Map<Object, Object> result = new HashMap<>();

				// Combined query for data retrieval and count
				String query = """
								WITH paginated_restaurants AS (
								    SELECT DISTINCT
								        r.uuid,
								        r.display_name,
								        r.isverified,
								        r.main_category,
								        l.phone,
								        l.latlong,
								        l.isverified AS location_verified,
								        l.key AS location_key,
								        m.restaurant AS menu,
								        COUNT(*) OVER () AS total_count -- Window function for total count
								    FROM
								        database.restaurants r
								    LEFT JOIN
								        database.locations l ON r.uuid = l.restaurant
								    LEFT JOIN
								        database.menu m ON r.uuid = m.restaurant
								    WHERE
								        r.isverified = true
								    LIMIT ? OFFSET ?
								)
								SELECT * FROM paginated_restaurants;
								""";

				List<Map<String, Object>> restaurants = new ArrayList<>();
				int totalRecords = 0; // Initialize totalRecords to store count from query

				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(query)) {

						statement.setInt(1, limit);
						statement.setInt(2, (page - 1) * limit); // Correct offset calculation
						ResultSet resultSet = statement.executeQuery();

						// Use a Map to aggregate unique restaurant data by UUID
						Map<String, Map<String, Object>> restaurantMap = new HashMap<>();

						while (resultSet.next()) {
								String restaurantUuid = resultSet.getString("uuid");

								// Retrieve the total count once
								if (totalRecords == 0) {
										totalRecords = resultSet.getInt("total_count");
								}

								// Process new restaurant
								if (!restaurantMap.containsKey(restaurantUuid)) {
										Map<String, Object> restaurantData = new HashMap<>();
										restaurantData.put("uuid", restaurantUuid);
										restaurantData.put("displayName", resultSet.getString("display_name"));
										restaurantData.put("isMenuAvailable", resultSet.getObject("menu") != null); // Check if menu exists
										restaurantData.put("category", resultSet.getString("main_category"));
										restaurantData.put("locations", new ArrayList<Map<String, Object>>()); // Initialize locations as empty list

										restaurantMap.put(restaurantUuid, restaurantData);
								}

								// Add location data if available
								Map<String, Object> restaurantData = restaurantMap.get(restaurantUuid);
								List<Map<String, Object>> locations = (List<Map<String, Object>>) restaurantData.get("locations");

								String phone = resultSet.getString("phone");
								String latlong = resultSet.getString("latlong");
								String locationKey = resultSet.getString("location_key");

								if (latlong != null || phone != null) {
										Map<String, Object> location = new HashMap<>();
										if (latlong != null) {
												String[] latlongParts = latlong.split(",");
												location.put("latitude", latlongParts[0].trim());
												location.put("longitude", latlongParts[1].trim());
										}
										if (phone != null && !phone.isEmpty()) {
												location.put("phone", phone);
										}

										if (!location.isEmpty() && !locations.contains(location)) {
												locations.add(location);
										}
								}
						}

						restaurants.addAll(restaurantMap.values());

				} catch (SQLException e) {
						e.printStackTrace();
				}

				int totalPages = (totalRecords + limit - 1) / limit; // Calculate total pages

				result.put("limit", limit);
				result.put("restaurants", restaurants);
				result.put("page", page);
				result.put("total", totalRecords); // Total count of restaurants
				result.put("totalPages", totalPages); // Total number of pages
				result.put("success", true);

				return result;
		}


		@Override
		public ArrayList<Map<String, Object>> getRestaurantByUuid(UUID uuid) {
				ArrayList<Map<String, Object>> result = new ArrayList<>();
				// Optimized query to fetch restaurant and location details by UUID
				String query = """
								SELECT
								    r.uuid,
								    r.display_name,
								    r.isverified,
								    r.main_category,
								    l.phone,
								    l.latlong,
								    m.restaurant IS NOT NULL AS is_menu_available
								FROM
								    database.restaurants r
								LEFT JOIN
								    database.locations l ON r.uuid = l.restaurant
								LEFT JOIN
								    database.menu m ON r.uuid = m.restaurant
								WHERE
								    r.uuid = ? AND r.isverified = true;
								""";

				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(query)) {

						statement.setObject(1, uuid, Types.OTHER);
						ResultSet resultSet = statement.executeQuery();

						Map<String, Object> restaurantData = null;
						List<Map<String, Object>> locations = new ArrayList<>();

						while (resultSet.next()) {
								if (restaurantData == null) {
										restaurantData = new HashMap<>();
										restaurantData.put("uuid", resultSet.getString("uuid"));
										restaurantData.put("displayName", resultSet.getString("display_name"));
										restaurantData.put("isMenuAvailable", resultSet.getBoolean("is_menu_available"));
										restaurantData.put("category", resultSet.getString("main_category"));
										restaurantData.put("locations", locations); // Initialize locations list
								}

								// Add location data
								String latlong = resultSet.getString("latlong");
								String phone = resultSet.getString("phone");

								if (latlong != null || phone != null) {
										Map<String, Object> location = new HashMap<>();
										if (latlong != null) {
												String[] latlongParts = latlong.split(",");
												location.put("latitude", latlongParts[0].trim());
												location.put("longitude", latlongParts[1].trim());
										}
										if (phone != null && !phone.isEmpty()) {
												location.put("phone", phone);
										}

										locations.add(location);
								}
						}

						if (restaurantData != null) {
								result.add(restaurantData);
						}
				} catch (SQLException e) {
						e.printStackTrace();
				}

				return result;
		}


		@Override
		public boolean updateMenu(UUID restaurant_uuid, Integer menu_id, List<MenuItem> menu) {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "UPDATE database.menu SET menu = ? WHERE restaurant = ? AND key = ?")) {
						Gson gson = new Gson();
//            statement.setString(1, gson.toJson(menu));
						statement.setObject(1, gson.toJson(menu), Types.OTHER);
						statement.setObject(2, restaurant_uuid, Types.OTHER);
						statement.setInt(3, menu_id);
						statement.executeUpdate();
						return true;
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error updating menu: " + e.getMessage()).log();
						return false;
				}
		}

		@Override
		public boolean addMenu(UUID restaurant_uuid, List<MenuItem> menu) {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "INSERT INTO database.menu (restaurant, menu) VALUES (?, ?)")) {
						Gson gson = new Gson();
						statement.setObject(1, restaurant_uuid, Types.OTHER);
						statement.setObject(2, gson.toJson(menu), Types.OTHER);
						statement.executeUpdate();
						return true;
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error adding menu: " + e.getMessage()).log();
						return false;
				}
		}

		@Override
		public boolean deleteMenu(UUID restaurant_uuid, Integer menu_id) {
				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(
								     "DELETE FROM database.menu WHERE restaurant = ? AND key = ?")) {
						statement.setObject(1, restaurant_uuid, Types.OTHER);
						statement.setInt(2, menu_id);
						statement.executeUpdate();
						return true;
				} catch (SQLException e) {
						new Logger(Logger.LogLevel.ERROR, "Error deleting menu: " + e.getMessage()).log();
						return false;
				}
		}

		@Override
		public Map<Object, Object> getAllRestaurantDataWithPageAndLimitOwned(UUID user_uuid, Integer page, Integer limit) {
				Map<Object, Object> result = new HashMap<>();

				// Combined query for data retrieval and count
				String query = """
								WITH paginated_restaurants AS (
								    SELECT DISTINCT
								        r.uuid,
								        r.display_name,
								        r.isverified,
								        r.main_category,
								        l.phone,
								        r.key AS restaurant_key,
								        l.latlong,
								        l.isverified AS location_verified,
								        l.key AS location_key,
								        m.restaurant AS menu,
								        COUNT(*) OVER () AS total_count -- Window function for total count
								    FROM
								        database.restaurants r
								    LEFT JOIN
								        database.locations l ON r.uuid = l.restaurant
								    LEFT JOIN
								        database.menu m ON r.uuid = m.restaurant
								    WHERE
								        r.owner = ?
								    LIMIT ? OFFSET ?
								)
								SELECT * FROM paginated_restaurants;
								""";

				List<Map<String, Object>> restaurants = new ArrayList<>();
				int totalRecords = 0; // Initialize totalRecords to store count from query

				try (Connection connection = getConnection();
				     PreparedStatement statement = connection.prepareStatement(query)) {

						statement.setObject(1, user_uuid, Types.OTHER);
						statement.setInt(2, limit);
						statement.setInt(3, (page - 1) * limit); // Correct offset calculation
						ResultSet resultSet = statement.executeQuery();

						// Use a Map to aggregate unique restaurant data by UUID
						Map<String, Map<String, Object>> restaurantMap = new HashMap<>();

						while (resultSet.next()) {
								String restaurantUuid = resultSet.getString("uuid");

								// Retrieve the total count once
								if (totalRecords == 0) {
										totalRecords = resultSet.getInt("total_count");
								}

								// Process new restaurant
								if (!restaurantMap.containsKey(restaurantUuid)) {
										Map<String, Object> restaurantData = new HashMap<>();
										restaurantData.put("key", resultSet.getInt("restaurant_key"));
										restaurantData.put("isverified", resultSet.getBoolean("isverified"));
										restaurantData.put("uuid", restaurantUuid);
										restaurantData.put("displayName", resultSet.getString("display_name"));
										restaurantData.put("isMenuAvailable", resultSet.getObject("menu") != null); // Check if menu exists
										restaurantData.put("category", resultSet.getString("main_category"));
										restaurantData.put("locations", new ArrayList<Map<String, Object>>()); // Initialize locations as empty list

										restaurantMap.put(restaurantUuid, restaurantData);
								}

								// Add location data if available
								Map<String, Object> restaurantData = restaurantMap.get(restaurantUuid);
								List<Map<String, Object>> locations = (List<Map<String, Object>>) restaurantData.get("locations");

								String phone = resultSet.getString("phone");
								String latlong = resultSet.getString("latlong");
								String locationKey = resultSet.getString("location_key");

								if (latlong != null || phone != null) {
										Map<String, Object> location = new HashMap<>();
										if (latlong != null) {
												String[] latlongParts = latlong.split(",");
												location.put("latitude", latlongParts[0].trim());
												location.put("longitude", latlongParts[1].trim());
										}
										if (phone != null && !phone.isEmpty()) {
												location.put("phone", phone);
										}

										if (!location.isEmpty() && !locations.contains(location)) {
												locations.add(location);
										}
								}
						}

						restaurants.addAll(restaurantMap.values());

				} catch (SQLException e) {
						e.printStackTrace();
				}

				int totalPages = (totalRecords + limit - 1) / limit; // Calculate total pages

				result.put("limit", limit);
				result.put("restaurants", restaurants);
				result.put("page", page);
				result.put("total", totalRecords); // Total count of restaurants
				result.put("totalPages", totalPages); // Total number of pages
				result.put("success", true);

				return result;
		}
}