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

import com.finnacorp.financial.Currency;
import com.finnacorp.financial.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Cart {
	private final UUID cartId;
	private final List<CartItem> items = new ArrayList<>();

	public Cart() {
		this.cartId = UUID.randomUUID();
	}

	public void addItem(CartItem item) {
		// Add logic to merge quantities if item already exists
		for (CartItem ci : items) {
			if (ci.getMenuItemId() == item.getMenuItemId()) {
				ci.setQuantity(ci.getQuantity() + item.getQuantity());
				return;
			}
		}
		items.add(item);
	}

	public void removeItem(int menuItemId) {
		items.removeIf(ci -> ci.getMenuItemId() == menuItemId);
	}

	public void updateQuantity(int menuItemId, int quantity) {
		for (CartItem ci : items) {
			if (ci.getMenuItemId() == menuItemId) {
				ci.setQuantity(quantity);
				return;
			}
		}
	}

	public Money getTotal() {
		if (items.isEmpty()) {
			return new Money(Currency.TRY, BigDecimal.ZERO);
		}
		Money total = new Money(items.getFirst().getPrice().getCurrency(), BigDecimal.ZERO);
		for (CartItem ci : items) {
			total = total.add(ci.getPrice().multiply(ci.getQuantity()));
		}
		return total;
	}
	// getters and setters
}