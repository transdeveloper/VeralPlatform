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

package com.finnacorp.businessplatform.model;

import java.util.List;
import java.util.UUID;

public class RestaurantResponse {
		private String displayName;
		private String category;
		private boolean isMenuAvailable;
		private UUID uuid;
		private List<LocationResponse> locations;

		// Getters and Setters
		public String getDisplayName() {
				return displayName;
		}

		public void setDisplayName(String displayName) {
				this.displayName = displayName;
		}

		public String getCategory() {
				return category;
		}

		public void setCategory(String category) {
				this.category = category;
		}

		public boolean isMenuAvailable() {
				return isMenuAvailable;
		}

		public void setMenuAvailable(boolean isMenuAvailable) {
				this.isMenuAvailable = isMenuAvailable;
		}

		public UUID getUuid() {
				return uuid;
		}

		public void setUuid(UUID uuid) {
				this.uuid = uuid;
		}

		public List<LocationResponse> getLocations() {
				return locations;
		}

		public void setLocations(List<LocationResponse> locations) {
				this.locations = locations;
		}

}