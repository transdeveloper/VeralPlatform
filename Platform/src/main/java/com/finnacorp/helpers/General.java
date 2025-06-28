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

package com.finnacorp.helpers;

import java.time.LocalDate;

public class General {

	/**
	 * Capitalizes the first letter of each word in a string.
	 *
	 * @param str the input string to capitalize
	 * @return the capitalized string, or the original string if it is null or empty
	 */
	public static String capitalize(String str) {
		if (str == null || str.isEmpty()) return str;
		String[] parts = str.split(" ");
		StringBuilder capitalized = new StringBuilder();
		for (String part : parts) {
			if (capitalized.length() > 0) capitalized.append(" ");
			capitalized.append(part.substring(0, 1).toUpperCase()).append(part.substring(1).toLowerCase());
		}
		return capitalized.toString();
	}

	/**
	 * Checks if a card is expired based on the provided expiration month and year.
	 *
	 * @param expMonth the expiration month in MM format
	 * @param expYear  the expiration year in YYYY format
	 * @return true if the card is expired, false otherwise
	 */
	public static boolean isCardExpired(String expMonth, String expYear) {
		try {
			int expM = Integer.parseInt(expMonth);
			int expY = Integer.parseInt(expYear);

			// Get current year/month
			LocalDate today = LocalDate.now();
			int currentY = today.getYear();
			int currentM = today.getMonthValue();

			// Cards typically expire at the end of the month
			return expY < currentY || (expY == currentY && expM < currentM);

		} catch (NumberFormatException e) {
			// Treat malformed dates as expired for safety
			return true;
		}
	}
}
