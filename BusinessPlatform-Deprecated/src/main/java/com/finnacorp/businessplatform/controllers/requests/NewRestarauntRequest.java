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

package com.finnacorp.businessplatform.controllers.requests;

import com.finnacorp.businessplatform.enums.RestaurantCategory;

import java.util.UUID;

public class NewRestarauntRequest {
//    private Long key; // auto increment
//    private UUID uuid; // we need generate this*
//    private String base64_displayname; // base64 encoded*
//    private String geoloc; // lat, long*
//
//    private String address; // address*
//    private String phone; // phone*
//    private String email; // email*
//    private RestaurantCategory main_category; // category*
//    private UUID owner_uuid; // owner uuid*

    private String display_name;
//    private String address;
//    private String phone;
//    private String email;
    private RestaurantCategory main_category;

    public String getDisplay_name() {
        return display_name;
    }

    public void setDisplay_name(String display_name) {
        this.display_name = display_name;
    }

//    public UUID getOwner_uuid() {
//        return owner_uuid;
//    }
//
//    public void setOwner_uuid(UUID owner_uuid) {
//        this.owner_uuid = owner_uuid;
//    }

//    public String getGeoloc() {
//        return geoloc;
//    }
//
//    public void setGeoloc(String geoloc) {
//        this.geoloc = geoloc;
//    }

//    public String getAddress() {
//        return address;
//    }
//    public void setAddress(String address) {
//        this.address = address;
//    }
//    public String getPhone() {
//        return phone;
//    }
//    public void setPhone(String phone) {
//        this.phone = phone;
//    }
//    public String getEmail() {
//        return email;
//    }
//    public void setEmail(String email) {
//        this.email = email;
//    }

    public RestaurantCategory getMain_category() {
        return main_category;
    }

    public void setMain_category(String main_category) {
        this.main_category = RestaurantCategory.valueOf(main_category);
    }
}
