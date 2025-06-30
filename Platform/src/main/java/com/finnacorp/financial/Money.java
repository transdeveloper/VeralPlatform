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

package com.finnacorp.financial;

import lombok.Getter;
import lombok.Setter;

import java.util.Map;
import java.util.Objects;

@Getter
@Setter
public class Money {
	public final Currency currency;
	public final double value;

	public Money(Currency currency, double value) {
		this.currency = currency;
		this.value = value;
	}

	public Money() {
		this.currency = Currency.TRY; // Default to TRY if no currency specified
		this.value = 0.0; // Default value
	}

	// Get value in cents (rounded)
	public long getValueInCents() {
		return Math.round(value * 100);
	}

	/**
	 * Convert this Money amount to another currency using provided exchange rates.
	 *
	 * @param targetCurrency The currency to convert to
	 * @param rates          Map of exchange rates keyed by "FROM/TO" e.g. "USD/TRY"
	 * @return new Money instance in targetCurrency, or null if conversion rate not found
	 */
	public Money convert(Currency targetCurrency, Map<String, Double> rates) {
		if (currency == targetCurrency) {
			return this;  // no conversion needed
		}

		String key = currency.name() + "/" + targetCurrency.name();
		Double rate = rates.get(key);

		if (rate == null) {
			// Conversion not directly possible (e.g. neither side is TRY)
			// Could optionally implement TRY as intermediary here
			return null;
		}

		return new Money(targetCurrency, Math.round((getValueInCents() * rate)) / 100.0);
	}

	@Override
	public String toString() {
		return String.format("%.2f %s", value, currency);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof Money money)) return false;
		return Double.compare(money.value, value) == 0 && currency == money.currency;
	}

	@Override
	public int hashCode() {
		return Objects.hash(currency, value);
	}
}