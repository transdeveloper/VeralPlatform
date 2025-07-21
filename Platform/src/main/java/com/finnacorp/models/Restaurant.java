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

package com.finnacorp.models;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class Restaurant {
	public UUID uuid;
	public UUID ownerUUID;
	public String displayName;
	public String main_category;
	public Boolean isVerified;
	public String latlong;
	public Menu menu;

	public Restaurant(UUID uuid, UUID ownerUUID, String displayName, String main_category, Boolean isVerified, String latlong) {
		this.uuid = uuid;
		this.ownerUUID = ownerUUID;
		this.displayName = displayName;
		this.main_category = main_category;
		this.isVerified = isVerified;
		this.latlong = latlong;
	}
}