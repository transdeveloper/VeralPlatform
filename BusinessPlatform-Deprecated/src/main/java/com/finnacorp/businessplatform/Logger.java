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

package com.finnacorp.businessplatform;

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
