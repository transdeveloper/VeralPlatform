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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Objects;

public final class Money {
	private final Currency currency;
	private final BigDecimal value;

	public Money(Currency currency, BigDecimal value) {
		if (currency == null) throw new IllegalArgumentException("Currency cannot be null");
		this.currency = currency;
//		this.value = roundToTwoDecimals(value);
		this.value = value;
	}

	public Money(Currency currency, Long cents) {
		if (currency == null) throw new IllegalArgumentException("Currency cannot be null");
		if (cents == null) throw new IllegalArgumentException("Value in cents cannot be null");
		this.currency = currency;
		this.value = new BigDecimal(cents);
//		this.value = roundToTwoDecimals(cents / 100.0);
	}

	public Money() {
		this.currency = Currency.TRY;
		this.value = BigDecimal.ZERO;
	}

	private static double roundToTwoDecimals(double value) {
		return BigDecimal.valueOf(value)
						.setScale(2, RoundingMode.HALF_UP)
						.doubleValue();
	}

	public Currency getCurrency() {
		return currency;
	}

	public BigDecimal getValue() {
		return value;
	}

	public long getValueInCents() {
		return value.multiply(BigDecimal.valueOf(100)).longValue();
	}

	public Money convert(Currency targetCurrency, Map<String, Double> rates) {
		if (targetCurrency == null) throw new IllegalArgumentException("Target currency cannot be null");

		if (currency == targetCurrency) return this;

		String key = currency.name() + "/" + targetCurrency.name();
		Double rate = rates.get(key);

		if (rate == null) return null;

		double newValue = roundToTwoDecimals(getValueInCents() * rate / 100.0);
//		return new Money(targetCurrency, newValue);
		return new Money(targetCurrency, BigDecimal.valueOf(newValue));
	}

	public Money add(Money other) {
		requireSameCurrency(other);
		return new Money(currency, value.add(other.value));
//		return new Money(currency, value + other.value);
	}

	public Money add(long cents) {
		double addedValue = cents / 100.0;
		return new Money(currency, value.add(BigDecimal.valueOf(addedValue)));
//		return new Money(currency, value + addedValue);
	}

	public Money multiply(double factor) {
		double resultCents = getValueInCents() * factor;
//		return new Money(currency, roundToTwoDecimals(resultCents / 100.0));
		return new Money(currency, BigDecimal.valueOf(resultCents / 100.0));
	}

	@Override
	public String toString() {
		return String.format("%.2f %s", value, currency);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof Money money)) return false;
		return Objects.equals(currency, money.currency) &&
						Objects.equals(value, money.value);
//		return Double.compare(money.value, value) == 0 && currency == money.currency;
	}

	// Helpers

	@Override
	public int hashCode() {
		return Objects.hash(currency, value);
	}

	private void requireSameCurrency(Money other) {
		if (other == null) throw new IllegalArgumentException("Other Money object cannot be null");
		if (!this.currency.equals(other.currency)) {
			throw new IllegalArgumentException("Cannot operate on Money values with different currencies");
		}
	}
}