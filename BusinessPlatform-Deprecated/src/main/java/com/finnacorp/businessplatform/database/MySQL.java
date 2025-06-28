///*
// * Copyright (c) 2024 TheFinnaCompany Ltd. All rights reserved.
// *
// * By accessing, using, or modifying this file, you acknowledge and agree that:
// * 1. All intellectual property rights, including copyright, are owned by TheFinnaCompany Ltd.
// * 2. This file is intended for internal use only within TheFinnaCompany Ltd, and any unauthorized use, distribution, or modification is prohibited.
// * 3. Any contributions made to this file, whether through code, documentation, or other content, are considered the exclusive property of TheFinnaCompany Ltd.
// * 4. Internal agreements, including confidentiality and non-disclosure obligations, apply to all use of this file.
// * 5. Unauthorized disclosure or use of this file outside of TheFinnaCompany Ltd may result in legal consequences.
// *
// * For inquiries or clarifications, please refer to the internal policies or contact corp@finnacloud.net
// */
//
//package com.finnacorp.businessplatform.database;
//
//import com.finnacorp.businessplatform.Logger;
//import com.finnacorp.businessplatform.enums.RestaurantCategory;
//import com.finnacorp.businessplatform.model.Restaurant;
//import com.finnacorp.businessplatform.model.Users;
//import com.finnacorp.businessplatform.security.Hash;
//import com.zaxxer.hikari.HikariConfig;
//import com.zaxxer.hikari.HikariDataSource;
//
//import java.sql.*;
//import java.util.ArrayList;
//import java.util.List;
//import java.util.UUID;
//
//public class MySQL implements Database {
//
//    private HikariDataSource dataSource;
//
//    public boolean setup(String url, String username, String password) {
//        try {
//            HikariConfig config = new HikariConfig();
//            config.setJdbcUrl(url);
//            config.setUsername(username);
//            config.setPassword(password);
//            config.setMaximumPoolSize(100);
//            config.setMinimumIdle(5);
//            config.setIdleTimeout(600000);
//            config.setConnectionTimeout(30000);
//
//            dataSource = new HikariDataSource(config);
//            new Logger(Logger.LogLevel.INFO, "Connection pool created.").log();
//            return true;
//        } catch (Exception e) {
//            new Logger(Logger.LogLevel.ERROR, "Error setting up connection pool: " + e.getMessage()).log();
//            return false;
//        }
//    }
//
//    private Connection getConnection() throws SQLException {
//        return dataSource.getConnection();
//    }
//
//    public boolean disconnect() {
//        if (dataSource != null) {
//            dataSource.close();
//            new Logger(Logger.LogLevel.INFO, "Disconnected from MariaDB.").log();
//            return true;
//        }
//        return false;
//    }
//
//    public UUID createNewUser(String username, String email, String password, String verificationCode) throws Exception {
//        if (username == null || email == null || password == null || verificationCode == null) {
//            throw new IllegalArgumentException("One or more input parameters are null");
//        }
//
//        try (Connection connection = getConnection();
//             CallableStatement statement = connection.prepareCall("{CALL InsertNewUser(?, ?, ?, ?, ?, ?)}")) {
//            UUID uuid = UUID.randomUUID();
//            statement.setString(1, username);
//            statement.setString(2, email);
//            statement.setString(3, Hash.BcryptHash(password));
//            statement.setString(4, verificationCode);
//            statement.setString(5, uuid.toString());
//            statement.registerOutParameter(6, java.sql.Types.VARCHAR);
//            statement.execute();
//
//            String errorCode = statement.getString(6);
//            if (errorCode != null) {
//                throw new Exception(errorCode);
//            }
//
//            return uuid;
//        } catch (SQLException e) {
//            new Logger(Logger.LogLevel.ERROR, "Error creating new user: " + e.getMessage()).log();
//            throw new Exception(e.getMessage());
//        }
//    }
//
//    public boolean setIsVerified(UUID uuid, boolean isVerified) throws Exception {
//        try (Connection connection = getConnection();
//             CallableStatement statement = connection.prepareCall("{CALL SetIsVerified(?, ?)}")) {
//            statement.setString(1, uuid.toString());
//            statement.setBoolean(2, isVerified);
//            statement.registerOutParameter(3, java.sql.Types.VARCHAR);
//            statement.execute();
//            if (statement.getString(3) != null) {
//                return true;
//            }
//            switch (statement.getString(3)) {
//                case "user_not_found" -> {
//                    throw new Exception("user_not_found");
//                }
//            }
//            return false;
//        } catch (SQLException e) {
//            new Logger(Logger.LogLevel.ERROR, "Error setting isVerified: " + e.getMessage()).log();
//            if (e.getMessage().contains("user_not_found")) {
//                throw new Exception("user_not_found");
//            }
//        }
//        return false;
//    }
//
//    @Override
//    public List<Restaurant> getRestaurants(Integer page, Integer limit) {
//        List<Restaurant> restaurants = new ArrayList<>();
//        try (Connection connection = getConnection();
//             CallableStatement statement = connection.prepareCall("{CALL GetAllRestaurants(?, ?, ?)}")) {
//            int offset = (page - 1) * limit;
//            statement.setInt(1, limit);
//            statement.setInt(2, offset);
//            statement.registerOutParameter(3, java.sql.Types.VARCHAR);
//            statement.execute();
//
//            if (statement.getString(3) != null) {
//                String errorCode = statement.getString(3);
//                if (errorCode != null) {
//                    new Logger(Logger.LogLevel.ERROR, "Error code from stored procedure: " + errorCode).log();
//                }
//                return null;
//            }
//
//            ResultSet resultSet = statement.executeQuery();
//            while (resultSet.next()) {
//                Restaurant restaurant = new Restaurant();
//                restaurant.setUuid(UUID.fromString(resultSet.getString("uuid")));
//                restaurant.setOwner(UUID.fromString(resultSet.getString("owner")));
//                restaurant.setDisplayName(resultSet.getString("display_name"));
//                restaurant.setLocation(resultSet.getString("location"));
//                restaurant.setKey(resultSet.getLong("key"));
//                restaurant.setMainCategory(RestaurantCategory.valueOf(resultSet.getString("main_category")));
//                restaurants.add(restaurant);
//            }
//            return restaurants;
//        } catch (SQLException e) {
//            new Logger(Logger.LogLevel.ERROR, "Error getting restaurants: " + e.getMessage()).log();
//        }
//        return null;
//    }
//
//    @Override
//    public Restaurant getRestaurant(UUID uuid) {
//        try (Connection connection = getConnection();
//            CallableStatement statement = connection.prepareCall("{CALL GetRestaurant(?, ?)}")) {
//            statement.setString(1, uuid.toString());
//            statement.registerOutParameter(2, java.sql.Types.VARCHAR);
//            statement.execute();
//
//            if (statement.getString(2) != null) {
//                String errorCode = statement.getString(2);
//                if (errorCode != null) {
//                    new Logger(Logger.LogLevel.ERROR, "Error code from stored procedure: " + errorCode).log();
//                }
//                return null;
//            }
//            ResultSet resultSet = statement.getResultSet();
//            if (resultSet.next()) {
//                Restaurant restaurant = new Restaurant();
//                restaurant.setUuid(UUID.fromString(resultSet.getString("uuid")));
//                restaurant.setOwner(UUID.fromString(resultSet.getString("owner")));
//                restaurant.setDisplayName(resultSet.getString("display_name"));
//                restaurant.setLocation(resultSet.getString("location"));
//                restaurant.setKey(resultSet.getLong("key"));
//                restaurant.setMainCategory(RestaurantCategory.valueOf(resultSet.getString("main_category")));
//                return restaurant;
//            }
//        } catch (SQLException e) {
//            new Logger(Logger.LogLevel.ERROR, "Error getting restaurant: " + e.getMessage()).log();
//        }
//        return null;
//    }
//
//    @Override
//    public List<Restaurant> getRestaurantsOwnedByUser(UUID user_uuid) {
////        List<Restaurant> restaurants = new ArrayList<>();
////        try (Connection connection = getConnection();
////             CallableStatement statement = connection.prepareCall("SELECT * FROM restaurants WHERE owner = ?")) {
////            statement.setString(1, user_uuid.toString());
////            statement.registerOutParameter(2, java.sql.Types.VARCHAR);
////            statement.execute();
////
////            if (statement.getString(2) != null) {
////                String errorCode = statement.getString(2);
////                if (errorCode != null) {
////                    new Logger(Logger.LogLevel.ERROR, "Error code from stored procedure: " + errorCode).log();
////                }
////                return null;
////            }
////
////        } catch (SQLException e) {
////            new Logger(Logger.LogLevel.ERROR, "Error getting restaurants owned by user: " + e.getMessage()).log();
////        }
////        return new Restaurant[0];
//        return null;
//    }
//
//    @Override
//    public boolean addRestaurant(Restaurant restaurant) {
//        return false;
//    }
//
//    @Override
//    public boolean updateRestaurant(Restaurant restaurant) {
//        return false;
//    }
//
//    @Override
//    public Users getUserByEmail(String email) {
//        String query = "SELECT * FROM users WHERE email = ?";
//        try (Connection connection = getConnection();
//             PreparedStatement statement = connection.prepareStatement(query)) {
//            statement.setString(1, email);
//            ResultSet resultSet = statement.executeQuery();
//            if (resultSet.next()) {
//                Users user = new Users();
//                user.setUuid(UUID.fromString(resultSet.getString("uuid")));
//                user.setEmail(resultSet.getString("email"));
//                user.setPassword_hash(resultSet.getString("password_hash"));
//                user.setC_date(resultSet.getString("c_date"));
//                user.setIs_verified(resultSet.getBoolean("is_verified"));
//                user.setDisplay_name(resultSet.getString("display_name"));
//                user.setVerification_code(resultSet.getString("verification_code"));
//                return user;
//            }
//        } catch (SQLException e) {
//            new Logger(Logger.LogLevel.ERROR, "Error getting user by email: " + e.getMessage()).log();
//        }
//        return null;
//    }
//
//    @Override
//    public Users getUserByUUID(UUID uuid) {
//        String query = "SELECT * FROM users WHERE uuid = ?";
//        try (Connection connection = getConnection();
//             PreparedStatement statement = connection.prepareStatement(query)) {
//            statement.setString(1, uuid.toString());
//            ResultSet resultSet = statement.executeQuery();
//            if (resultSet.next()) {
//                Users user = new Users();
//                user.setUuid(UUID.fromString(resultSet.getString("uuid")));
//                user.setEmail(resultSet.getString("email"));
//                user.setPassword_hash(resultSet.getString("password_hash"));
//                user.setC_date(resultSet.getString("c_date"));
//                user.setIs_verified(resultSet.getBoolean("is_verified"));
//                user.setDisplay_name(resultSet.getString("display_name"));
//                user.setVerification_code(resultSet.getString("verification_code"));
//                return user;
//            }
//        } catch (SQLException e) {
//            new Logger(Logger.LogLevel.ERROR, "Error getting user by UUID: " + e.getMessage()).log();
//        }
//        return null;
//    }
//}