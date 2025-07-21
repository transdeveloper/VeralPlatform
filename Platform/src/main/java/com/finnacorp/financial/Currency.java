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

public enum Currency {
	TRY,
	USD,
	EUR,
	GBP,
	AUD,
	DKK,
	CHF,
	SEK,
	CAD,
	KWD,
	NOK,
	SAR,
	JPY,
	BGN,
	RON,
	RUB,
	CNY,
	PKR,
	QAR,
	KRW,
	AZN,
	AED,
	XDR;

	public static Currency fromCode(String code) {
		try {
			return Currency.valueOf(code.toUpperCase());
		} catch (IllegalArgumentException e) {
			return null; // or throw custom exception
		}
	}

	public String getCode() {
		return this.name();
	}
}