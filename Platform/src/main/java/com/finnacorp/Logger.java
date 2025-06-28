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

package com.finnacorp;

public class Logger {
	private final LogLevel level;
	private final String message;

	public Logger(LogLevel level, String message) {
		this.level = level;
		this.message = message;
	}

	public boolean log() {
		String formattedMessage = String.format("[%s] %s - %s", java.time.LocalDateTime.now(), level.toString().toUpperCase(), message);
		switch (level) {
			case INFO:
				System.out.println(formattedMessage);
				return true;
			case ERROR:
				System.err.println(formattedMessage);
				return true;
		}
		return false;
	}

	public enum LogLevel {
		INFO,
		ERROR
	}
}
