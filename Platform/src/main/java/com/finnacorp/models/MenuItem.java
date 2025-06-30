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

import com.finnacorp.financial.Money;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class MenuItem {
	int id;
	String name;
	String description;
	Money price;
	//	double price;
	int priority;
	List<String> images;

	public MenuItem(int id, String name, String description, Money price, int priority, List<String> images) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.price = price;
		this.priority = priority;
		this.images = images;
	}

	public MenuItem() {
	}
}