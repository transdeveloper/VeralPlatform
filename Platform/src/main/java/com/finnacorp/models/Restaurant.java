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

import com.fasterxml.jackson.annotation.JsonView;
import com.finnacorp.Views;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class Restaurant {

	@JsonView(Views.Public.class)
	public UUID uuid;

	@JsonView(Views.Internal.class)
	public UUID ownerUUID;

	@JsonView(Views.Public.class)
	public String displayName;
	@JsonView(Views.Public.class)
	public String mainCategory;
	@JsonView(Views.Public.class)
	public Boolean isVerified;
	@JsonView(Views.Public.class)
	public String latlong;
	@JsonView(Views.Internal.class)
	public Menu menu;

	public Restaurant(UUID uuid, UUID ownerUUID, String displayName, String mainCategory, Boolean isVerified, String latlong) {
		this.uuid = uuid;
		this.ownerUUID = ownerUUID;
		this.displayName = displayName;
		this.mainCategory = mainCategory;
		this.isVerified = isVerified;
		this.latlong = latlong;
	}

	public interface ExternalView {
	}

	public interface InternalView extends ExternalView {
	}
}