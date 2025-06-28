/*
 * Copyright (c) 2024 TheFinnaCompany Ltd. All rights reserved.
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

package com.finnacorp.businessplatform.model;

import com.finnacorp.businessplatform.enums.RestaurantCategory;
import jakarta.persistence.*;

import java.util.List;
import java.util.UUID;

@Entity
public class Restaurant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long key;
    private UUID uuid;
    private UUID owner;
    private String display_name;
    private RestaurantCategory main_category;
//    private String location;
//    key,uuid,owner,display_name,main_category,location

    // getters
    public Long getKey() {
        return key;
    }

    public UUID getUuid() {
        return uuid;
    }

    public UUID getOwner() {
        return owner;
    }

    public String getDisplayName() {
        return display_name;
    }

    public RestaurantCategory getMainCategory() {
        return main_category;
    }

//    public String getLocation() {
//        return location;
//    }

    // setters

    public void setKey(Long key) {
        this.key = key;
    }

    public void setUuid(UUID uuid) {
        this.uuid = uuid;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    public void setDisplayName(String display_name) {
        this.display_name = display_name;
    }

    public void setMainCategory(RestaurantCategory main_category) {
        this.main_category = main_category;
    }

//    public void setLocation(String location) {
//        this.location = location;
//    }
}