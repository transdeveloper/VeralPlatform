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

@Getter
@Setter
public class CartItem {
	private int menuItemId;
	private String name;
	private Money price;
	private int quantity;

	public CartItem(int menuItemId, String name, Money price, int quantity) {
		this.menuItemId = menuItemId;
		this.name = name;
		this.price = price;
		this.quantity = quantity;
	}

	public CartItem() {
	}
}