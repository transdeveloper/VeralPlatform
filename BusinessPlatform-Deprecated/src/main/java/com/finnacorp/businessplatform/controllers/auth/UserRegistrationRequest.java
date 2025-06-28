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

package com.finnacorp.businessplatform.controllers.auth;

public class UserRegistrationRequest {
    private String uuid;
    private String base64Username;
    private String email;
    private String bcryptPasswordHash;
    private String base64JsonTokens;

    // Getters and setters
    public String getUuid() {
        return uuid;
    }

    public void setUuid(String uuid) {
        this.uuid = uuid;
    }

    public String getBase64Username() {
        return base64Username;
    }

    public void setBase64Username(String base64Username) {
        this.base64Username = base64Username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getBcryptPasswordHash() {
        return bcryptPasswordHash;
    }

    public void setBcryptPasswordHash(String bcryptPasswordHash) {
        this.bcryptPasswordHash = bcryptPasswordHash;
    }

    public String getBase64JsonTokens() {
        return base64JsonTokens;
    }

    public void setBase64JsonTokens(String base64JsonTokens) {
        this.base64JsonTokens = base64JsonTokens;
    }
}